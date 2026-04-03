package com.herta.app.ai

import android.util.Log
import com.herta.app.BuildConfig
import com.herta.app.data.models.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

data class ChatResponse(
    val text: String,
    val suggestedSongs: List<Song> = emptyList()
)

@Singleton
class GeminiService @Inject constructor() {

    private val apiKey  = BuildConfig.GEMINI_API_KEY
    private val baseUrl = "https://api.groq.com/openai/v1/chat/completions"
    private val model   = "llama-3.3-70b-versatile"

    private suspend fun callGroq(
        systemPrompt: String,
        userMessage: String,
        temperature: Double = 0.7,
        maxTokens: Int = 1024
    ): String = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(baseUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Accept", "application/json")
                doOutput = true; doInput = true
                connectTimeout = 30000; readTimeout = 30000
            }
            val body = JSONObject().apply {
                put("model", model)
                put("temperature", temperature)
                put("max_tokens", maxTokens)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply { put("role", "system"); put("content", systemPrompt) })
                    put(JSONObject().apply { put("role", "user");   put("content", userMessage)  })
                })
            }.toString().toByteArray(Charsets.UTF_8)

            connection.setRequestProperty("Content-Length", body.size.toString())
            connection.outputStream.use { it.write(body) }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_OK) {
                val txt = connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                JSONObject(txt).getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content").trim()
            } else {
                val err = try { connection.errorStream?.bufferedReader()?.readText() ?: "" } catch (_: Exception) { "" }
                throw Exception(when (code) {
                    401  -> "Invalid API key — paste your Groq key in app/build.gradle.kts"
                    429  -> "Rate limit hit — wait a moment then try again"
                    500, 503 -> "Groq server error ($code) — try again"
                    else -> "API error $code: ${err.take(120)}"
                })
            }
        } catch (e: UnknownHostException) {
            throw Exception("No internet connection — connect to WiFi or mobile data and try again")
        } catch (e: SocketTimeoutException) {
            throw Exception("Request timed out — check your connection and try again")
        }
    }

    // ── Fuzzy song matching ─────────────────────────────────────────────────
    // Matches a title string against the library by normalising and scoring
    private fun fuzzyMatchSong(title: String, artist: String?, library: List<Song>): Song? {
        val normTitle  = title.lowercase().trim()
        val normArtist = artist?.lowercase()?.trim() ?: ""

        // Exact title match first
        library.firstOrNull { it.title.lowercase().trim() == normTitle }?.let { return it }

        // Title contains match
        library.firstOrNull { it.title.lowercase().contains(normTitle) || normTitle.contains(it.title.lowercase()) }
            ?.let { return it }

        // If we have an artist, score by both
        if (normArtist.isNotEmpty()) {
            return library.maxByOrNull { song ->
                val tScore = longestCommonSubstring(song.title.lowercase(), normTitle).toFloat() / normTitle.length.coerceAtLeast(1)
                val aScore = longestCommonSubstring(song.artist.lowercase(), normArtist).toFloat() / normArtist.length.coerceAtLeast(1)
                tScore * 0.7f + aScore * 0.3f
            }?.takeIf { song ->
                val tScore = longestCommonSubstring(song.title.lowercase(), normTitle).toFloat() / normTitle.length.coerceAtLeast(1)
                tScore > 0.5f
            }
        }
        return null
    }

    private fun longestCommonSubstring(a: String, b: String): Int {
        if (a.isEmpty() || b.isEmpty()) return 0
        var max = 0
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 1..a.length) for (j in 1..b.length) {
            if (a[i - 1] == b[j - 1]) {
                dp[i][j] = dp[i - 1][j - 1] + 1
                if (dp[i][j] > max) max = dp[i][j]
            }
        }
        return max
    }

    // ── Classify audio ──────────────────────────────────────────────────────
    suspend fun classifyAudio(songs: List<Song>): Map<Long, Boolean> {
        if (songs.isEmpty()) return emptyMap()
        val list = songs.take(50).joinToString("\n") { "${it.id}|${it.title}|${it.artist}" }
        val system = "You are an audio classifier. Respond ONLY with valid JSON, no markdown, no explanation."
        val user   = """Classify each as music (true) or non-music like ringtones/voice memos/notifications (false).
Input: ID|Title|Artist
$list
Return ONLY JSON object: {"<id>": true, "<id>": false}"""
        return try {
            val json = JSONObject(callGroq(system, user, 0.1).cleanJson())
            buildMap { json.keys().forEach { k -> k.toLongOrNull()?.let { id -> put(id, json.getBoolean(k)) } } }
        } catch (e: Exception) {
            Log.e("Groq", "classifyAudio: ${e.message}"); emptyMap()
        }
    }

    // ── Tag moods ───────────────────────────────────────────────────────────
    suspend fun tagMoods(song: Song): List<String> {
        val system = "Music mood tagger. Reply ONLY with a JSON array, no markdown."
        val user   = """Available moods: happy, sad, chill, energetic, focus, party, romantic, melancholic, angry, peaceful
Song: "${song.title}" by "${song.artist}"
Reply ONLY with JSON array of 1-3 moods: ["chill","focus"]"""
        val arr = JSONArray(callGroq(system, user, 0.3).cleanJson())
        return (0 until arr.length()).map { arr.getString(it) }
    }

    // ── Recommend songs ─────────────────────────────────────────────────────
    // Ask AI for song TITLES, then fuzzy-match against the real library.
    // Never trust IDs from LLMs — they always hallucinate them.
    suspend fun recommendSongs(currentSong: Song, allSongs: List<Song>): List<Song> {
        if (allSongs.size < 3) return allSongs

        // Give AI only a sample of titles to pick from (saves tokens, avoids hallucination)
        val sample = allSongs.shuffled().take(80)
        val catalog = sample.joinToString("\n") { "\"${it.title}\" by ${it.artist}" }

        val system = "Music recommendation engine. Reply ONLY with a JSON array of objects, no markdown."
        val user   = """Currently playing: "${currentSong.title}" by ${currentSong.artist}

Choose 8 similar songs from this catalog:
$catalog

Return ONLY JSON: [{"title":"Song Name","artist":"Artist Name"}]
IMPORTANT: Only use songs from the catalog above."""

        val raw = callGroq(system, user, 0.4, maxTokens = 600).cleanJson()
        Log.d("Groq", "recommendSongs raw: $raw")

        // Parse array of {title, artist}
        val jsonArray = extractJsonArray(raw)
        val results = mutableListOf<Song>()
        for (i in 0 until jsonArray.length()) {
            try {
                val obj    = jsonArray.getJSONObject(i)
                val title  = obj.optString("title", "")
                val artist = obj.optString("artist", "")
                val match  = fuzzyMatchSong(title, artist, allSongs)
                if (match != null && match.id != currentSong.id && results.none { it.id == match.id }) {
                    results.add(match)
                }
            } catch (_: Exception) {}
        }

        // If AI gave us nothing useful, return shuffled library
        return results.ifEmpty { allSongs.filter { it.id != currentSong.id }.shuffled().take(10) }
    }

    // ── Generate playlist ───────────────────────────────────────────────────
    suspend fun generatePlaylist(mood: String, allSongs: List<Song>): Pair<String, List<Song>> {
        if (allSongs.isEmpty()) throw Exception("Library is empty — scan your music first")

        val sample  = allSongs.shuffled().take(80)
        val catalog = sample.joinToString("\n") { "\"${it.title}\" by ${it.artist}" }

        val system = "Playlist curator. Reply ONLY with valid JSON, no markdown."
        val user   = """Create a "$mood" mood playlist from this music catalog:
$catalog

Pick 10-15 best matching songs. Give playlist a creative name.
Return ONLY JSON: {"name":"Playlist Name","songs":[{"title":"Song","artist":"Artist"}]}
IMPORTANT: Only use songs from the catalog above."""

        val raw  = callGroq(system, user, 0.6, maxTokens = 800).cleanJson()
        Log.d("Groq", "generatePlaylist raw: $raw")

        val json  = JSONObject(extractJsonObject(raw))
        val name  = json.optString("name", "$mood Vibes")
        val arr   = json.getJSONArray("songs")

        val matched = mutableListOf<Song>()
        for (i in 0 until arr.length()) {
            try {
                val obj   = arr.getJSONObject(i)
                val title = obj.optString("title", "")
                val artist= obj.optString("artist", "")
                val song  = fuzzyMatchSong(title, artist, allSongs)
                if (song != null && matched.none { it.id == song.id }) matched.add(song)
            } catch (_: Exception) {}
        }

        if (matched.isEmpty()) throw Exception("AI couldn't match songs — try scanning library first")
        return Pair(name, matched)
    }

    // ── Chat with Herta ─────────────────────────────────────────────────────
    suspend fun chatWithHerta(
        userMessage: String,
        conversationHistory: List<Pair<String, String>>,
        currentSong: Song?,
        allSongs: List<Song>
    ): ChatResponse {
        val nowPlaying = currentSong?.let { "'${it.title}' by ${it.artist}" } ?: "nothing"
        val sample     = allSongs.shuffled().take(60)
        val catalog    = sample.joinToString("\n") { "\"${it.title}\" by ${it.artist}" }

        val system = """You are Herta, a witty warm AI music companion inside a Honkai: Star Rail themed music player.
Be friendly, concise (2-4 sentences). Currently playing: $nowPlaying. Library: ${allSongs.size} songs.

User's library sample:
$catalog

When you want to recommend specific songs for the user to play, end your message with a JSON block:
SONGS:[{"title":"Song Name","artist":"Artist Name"}]
Only include the SONGS block when actively recommending playable tracks. Only use songs from the catalog."""

        val history = conversationHistory.takeLast(8)
            .joinToString("\n") { (r, m) -> "${if (r == "user") "User" else "Herta"}: $m" }
        val prompt = if (history.isBlank()) userMessage else "$history\nUser: $userMessage"

        val raw = callGroq(system, prompt, 0.8, maxTokens = 500)
        Log.d("Groq", "chat raw: $raw")

        return if (raw.contains("SONGS:[") || raw.contains("SONGS: [")) {
            val marker    = if (raw.contains("SONGS:[")) "SONGS:[" else "SONGS: ["
            val textPart  = raw.substringBefore(marker).trim()
            val jsonPart  = "[" + raw.substringAfter(marker)
            // Extract just the array (stop at first ] that closes it)
            val arrayStr  = extractFirstJsonArray(jsonPart)

            val songs = mutableListOf<Song>()
            try {
                val arr = JSONArray(arrayStr)
                for (i in 0 until arr.length()) {
                    val obj   = arr.getJSONObject(i)
                    val title = obj.optString("title", "")
                    val artist= obj.optString("artist", "")
                    val song  = fuzzyMatchSong(title, artist, allSongs)
                    if (song != null && songs.none { it.id == song.id }) songs.add(song)
                }
            } catch (e: Exception) {
                Log.e("Groq", "chat songs parse: ${e.message}")
            }
            ChatResponse(textPart.ifBlank { raw.substringBefore("SONGS").trim() }, songs)
        } else {
            ChatResponse(raw.trim())
        }
    }

    // ── Helpers ─────────────────────────────────────────────────────────────
    private fun String.cleanJson() = trim()
        .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()

    private fun extractJsonArray(s: String): JSONArray {
        val start = s.indexOf('[')
        val end   = s.lastIndexOf(']')
        return if (start != -1 && end > start) JSONArray(s.substring(start, end + 1)) else JSONArray("[]")
    }

    private fun extractFirstJsonArray(s: String): String {
        val start = s.indexOf('[')
        if (start == -1) return "[]"
        var depth = 0
        for (i in start until s.length) {
            when (s[i]) { '[' -> depth++; ']' -> { depth--; if (depth == 0) return s.substring(start, i + 1) } }
        }
        return "[]"
    }

    private fun extractJsonObject(s: String): String {
        val start = s.indexOf('{')
        val end   = s.lastIndexOf('}')
        return if (start != -1 && end > start) s.substring(start, end + 1) else "{}"
    }
}
