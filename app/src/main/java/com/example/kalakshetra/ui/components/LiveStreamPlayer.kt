package com.example.kalakshetra.ui.components

import android.content.Intent
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.example.kalakshetra.data.source.LiveStreamStatus
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

/**
 * The live stream section of the home page.
 *
 * Plays the stream inside the app when the channel is broadcasting, and shows a "not
 * live" card when it is not.
 *
 * The check matters: YouTube's embed renders its own "Video unavailable" error when a
 * channel is offline, and since the channel is offline most of the week, that error
 * would otherwise sit permanently on the home page and read as a broken app.
 *
 * Tapping the offline card opens the channel in YouTube, so the stream is still
 * reachable either way.
 */
@Composable
fun LiveStreamCard(
    channelId: String,
    modifier: Modifier = Modifier,
    title: String = "Live Stream"
) {
    if (channelId.isBlank()) {
        return
    }

    // Null until we know there is a broadcast, so the offline card shows while the
    // check runs. That is what keeps YouTube's "Video unavailable" error off the home
    // screen when the channel is not streaming.
    var liveVideoId by remember(channelId) { mutableStateOf<String?>(null) }

    LaunchedEffect(channelId) {
        liveVideoId = LiveStreamStatus.liveVideoId(channelId)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        val videoId = liveVideoId

        if (videoId != null) {
            EmbeddedPlayer(videoId = videoId)
        } else {
            OfflineCard(channelId = channelId)
        }
    }
}

@Composable
private fun OfflineCard(
    channelId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable {
                // Opens the channel's live tab: the stream if one is running, the
                // channel otherwise.
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        "https://www.youtube.com/channel/$channelId/live".toUri()
                    )
                )
            }
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.PlayCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(52.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "We are not live right now",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Aarkum Paadam streams every Sunday. Tap to open our YouTube channel.",
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Plays a YouTube video inside the app.
 *
 * Uses the android-youtube-player library rather than a hand-built WebView. Three
 * attempts at the latter each failed on the embed's origin - a null origin rendered a
 * black box, declaring youtube.com as the parent origin gave "error 152", and loading
 * the embed page directly gave "error 153". The library sets up the IFrame API with a
 * consistent origin, which is exactly the part that kept going wrong.
 */
@Composable
private fun EmbeddedPlayer(
    videoId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val playerView = remember {
        YouTubePlayerView(context).apply {
            // Manual initialisation so the player is not tied to a lifecycle owner we
            // do not control from a composable.
            enableAutomaticInitialization = false

            initialize(
                object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        // loadVideo, not cueVideo. Cueing asks the player to prepare a
                        // specific position, and second 0 of a live broadcast is not a
                        // position that exists: the stream has no beginning to seek to,
                        // only a moving DVR window. YouTube answers that with a player
                        // configuration error, which is what the home screen was
                        // showing whenever the channel actually was live.
                        youTubePlayer.loadVideo(videoId, 0f)
                    }

                    override fun onError(
                        youTubePlayer: YouTubePlayer,
                        error: PlayerConstants.PlayerError
                    ) {
                        // Without this the player's own error box is the only sign
                        // anything went wrong, and it reports a raw code with no
                        // meaning attached. The library names the failure, which is
                        // the difference between "video unavailable" and knowing
                        // whether the video, the parameters, or the embed was refused.
                        Log.w(TAG, "YouTube player error for video $videoId: $error")
                    }
                }
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Without this the player keeps running after the screen is gone.
            playerView.release()
        }
    }

    AndroidView(
        factory = { playerView },
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
    )
}

private const val TAG = "LiveStreamPlayer"
