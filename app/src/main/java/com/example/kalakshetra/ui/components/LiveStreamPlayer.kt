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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R
import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.FullscreenListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions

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
    title: String = stringResource(R.string.live_stream)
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
            lineHeight = 28.sp,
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
            // A minimum height rather than a fixed 16:9 box. The card holds text, and
            // text does not have a fixed height: Malayalam runs noticeably longer than
            // English for the same sentence, and a locked aspect ratio simply cut it
            // off. The player below still uses 16:9, because a video really is one.
            .heightIn(min = 180.dp)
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
            text = stringResource(R.string.not_live_now),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.not_live_now_detail),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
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
    val activity = context as? Activity

    // The view YouTube hands back when its fullscreen button is tapped, and the
    // callback that returns the player to the page. Both null while playing inline.
    //
    // The library does not present fullscreen itself. It detaches the player into a
    // plain View and leaves it to the app to decide where that goes, which is the
    // only way it can work: only the app knows whether it is inside a scrolling page,
    // a dialog, or something else.
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var leaveFullscreen by remember { mutableStateOf<(() -> Unit)?>(null) }

    val playerView = remember {
        YouTubePlayerView(context).apply {
            // Manual initialisation so the player is not tied to a lifecycle owner we
            // do not control from a composable.
            enableAutomaticInitialization = false

            // Has to be added before initialize, and only fires when the options
            // below actually ask for the fullscreen button.
            addFullscreenListener(object : FullscreenListener {
                override fun onEnterFullscreen(
                    enteredView: View,
                    exitFullscreen: () -> Unit
                ) {
                    fullscreenView = enteredView
                    leaveFullscreen = exitFullscreen
                }

                override fun onExitFullscreen() {
                    fullscreenView = null
                    leaveFullscreen = null
                }
            })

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
                },
                // controls(1) keeps YouTube's own control bar, which is where the
                // fullscreen button lives; fullscreen(1) is what puts it there.
                // Without the second, the button never appears and the listener
                // above never fires.
                //
                // The Builder takes a Context as of 13.0.0; it was no-arg in 12.x.
                IFramePlayerOptions.Builder(context)
                    .controls(1)
                    .fullscreen(1)
                    .build()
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

    val expanded = fullscreenView

    if (expanded != null) {
        // A dialog rather than swapping the page content, because this composable
        // lives inside the home page's scrolling column and could never cover the
        // screen from there.
        Dialog(
            onDismissRequest = { leaveFullscreen?.invoke() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                // Back leaves fullscreen instead of leaving the screen, which is what
                // every other video app does.
                dismissOnBackPress = true,
                dismissOnClickOutside = false
            )
        ) {
            // The dialog gets its own window, so hiding the activity's system bars
            // would do nothing here. This reaches the dialog's window instead.
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window

            DisposableEffect(dialogWindow) {
                val decor = dialogWindow?.decorView

                if (dialogWindow != null && decor != null) {
                    WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)

                    WindowInsetsControllerCompat(dialogWindow, decor).apply {
                        hide(WindowInsetsCompat.Type.systemBars())
                        systemBarsBehavior = WindowInsetsControllerCompat
                            .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    }
                }

                // Landscape while fullscreen, then back to whatever the phone wants.
                // Orientation belongs to the activity even though the window does not.
                activity?.requestedOrientation =
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

                onDispose {
                    activity?.requestedOrientation =
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            AndroidView(
                factory = { expanded },
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        }
    }
}

private const val TAG = "LiveStreamPlayer"
