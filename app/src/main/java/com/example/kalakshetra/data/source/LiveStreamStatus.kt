package com.example.kalakshetra.data.source

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Finds the video currently being live streamed by a YouTube channel, if any.
 *
 * Works off the canonical link on youtube.com/channel/{id}/live:
 *
 *   live    -> <link rel="canonical" href="https://www.youtube.com/watch?v=VIDEO_ID">
 *   offline -> the canonical points back at the /live page itself
 *
 * An earlier attempt read the embed page instead and always reported "not live": that
 * page fills itself in with JavaScript, so the raw HTML never contains a video id.
 *
 * Returning the id rather than a boolean means the player can embed the specific video,
 * which is steadier than the live_stream?channel= form.
 *
 * Heuristic, not a contract. It fails safe: anything unexpected reads as "not live", so
 * the app shows its own card instead of YouTube's "Video unavailable" error.
 */
object LiveStreamStatus {

    private val CANONICAL_WATCH =
        Regex("""<link\s+rel="canonical"\s+href="https://www\.youtube\.com/watch\?v=([\w-]{11})"""")

    private const val CACHE_MILLIS = 2 * 60 * 1000L

    private var cachedChannelId: String? = null
    private var cachedVideoId: String? = null
    private var cachedAt = 0L

    /** The live video's id, or null when the channel is not broadcasting. */
    suspend fun liveVideoId(channelId: String): String? = withContext(Dispatchers.IO) {
        if (channelId.isBlank()) return@withContext null

        val now = System.currentTimeMillis()

        // The check downloads a full page, so it is not repeated on every recomposition
        // or every return to the home screen.
        if (channelId == cachedChannelId && now - cachedAt < CACHE_MILLIS) {
            return@withContext cachedVideoId
        }

        val videoId = try {
            fetchLiveVideoId(channelId)
        } catch (exception: Exception) {
            null
        }

        cachedChannelId = channelId
        cachedVideoId = videoId
        cachedAt = now

        videoId
    }

    private fun fetchLiveVideoId(channelId: String): String? {
        val url = URL("https://www.youtube.com/channel/$channelId/live")

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            // Without a browser agent YouTube serves a different, cut-down page.
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) " +
                    "Chrome/120 Mobile Safari/537.36"
            )
        }

        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return null
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return CANONICAL_WATCH.find(body)?.groupValues?.getOrNull(1)
        } finally {
            connection.disconnect()
        }
    }
}
