package com.example.kalakshetra.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.kalakshetra.R
import kotlin.random.Random
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape

/**
 * The opening animation: gold musical notes crossing the screen behind the logo.
 *
 * Drawn rather than played. A GIF would need a decoder Compose does not have built in,
 * would be a large file for what is a handful of moving shapes, and would come out soft
 * on a high-density screen. Vector notes stay sharp at any size and cost nothing.
 *
 * This runs AFTER the system splash, which cannot do this: Android's splash screen
 * animates a fixed-size icon in the middle of the screen for under a second, with
 * nothing able to travel across it.
 *
 * Deliberately brief, and tappable to skip. Every millisecond here is one somebody
 * waits before reaching the app, every single time they open it.
 */
@Composable
fun SplashAnimation(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val widthPx = configuration.screenWidthDp.toFloat()
    val heightPx = configuration.screenHeightDp.toFloat()

    // Fixed seed, so the notes take the same path every launch. A different scatter
    // each time reads as a glitch rather than as the app's own animation.
    val notes = remember {
        val random = Random(seed = 7)

        List(NOTE_COUNT) {
            FlyingNote(
                startY = random.nextFloat() * heightPx,
                drift = (random.nextFloat() - 0.5f) * heightPx * 0.35f,
                size = (18 + random.nextInt(22)).dp.value,
                spin = (random.nextFloat() - 0.5f) * 120f,
                delayFraction = random.nextFloat() * 0.45f
            )
        }
    }

    var started by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        started = true
    }

    val transition = updateTransition(targetState = started, label = "splash")

    val progress by transition.animateFloat(
        transitionSpec = { tween(durationMillis = DURATION_MILLIS, easing = LinearEasing) },
        label = "progress"
    ) { running -> if (running) 1f else 0f }

    // Ends on its own even if the animation is cut short by a configuration change,
    // so the app can never be left sitting behind the splash.
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(DURATION_MILLIS.toLong())
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Tapping skips it. Someone who opens the app twenty times a week should
            // not have to watch this twenty times.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        notes.forEach { note ->
            // Each note starts a little later than the last, so they cross as a
            // scatter rather than a rank.
            val local = ((progress - note.delayFraction) / (1f - note.delayFraction))
                .coerceIn(0f, 1f)

            // Off the left edge to off the right, with a bit of vertical drift.
            val x = -note.size + local * (widthPx + note.size * 2f)
            val y = note.startY + local * note.drift

            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(note.size.dp)
                    .graphicsLayer {
                        translationX = (x - widthPx / 2f) * density
                        translationY = (y - heightPx / 2f) * density
                    }
                    .rotate(local * note.spin)
                    // Fades in and back out, so nothing pops into view at the edges.
                    .alpha(fadeAt(local))
            )
        }

        // Grows out of the system splash rather than replacing it.
        //
        // Android 12 and up always shows its own splash first and there is no way to
        // turn that off. Ours is styled to match it -- same black, same logo, same 3dp
        // gold ring -- but the system draws its icon smaller than this, so handing over
        // at full size would be a visible jump. Starting small and growing turns that
        // into deliberate motion, and hides the fact that the two sizes cannot be made
        // to agree exactly.
        val logoScale = LOGO_START_SCALE +
            (1f - LOGO_START_SCALE) * (progress / LOGO_GROW_FRACTION).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .size(184.dp)
                .graphicsLayer {
                    scaleX = logoScale
                    scaleY = logoScale
                }
                // The same 3dp gold circle the login screen puts round the logo, so
                // the app opens on the mark it already uses.
                .border(
                    width = 3.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = stringResource(R.string.logo_content_description),
                modifier = Modifier.size(160.dp)
            )
        }
    }
}

/** One note's path, fixed at composition so it does not change as it animates. */
private data class FlyingNote(
    val startY: Float,
    val drift: Float,
    val size: Float,
    val spin: Float,
    val delayFraction: Float
)

/** Up from nothing over the first fifth, down to nothing over the last fifth. */
private fun fadeAt(progress: Float): Float = when {
    progress < 0.2f -> progress / 0.2f
    progress > 0.8f -> (1f - progress) / 0.2f
    else -> 1f
}

private const val NOTE_COUNT = 14

/**
 * Where the logo starts, as a fraction of its final size.
 *
 * Roughly what the system splash hands over at. It cannot be exact: the system scales
 * the splash drawable into an icon area whose size it decides, so this is matched by
 * eye and the growth covers the difference.
 */
private const val LOGO_START_SCALE = 0.62f

/** The growth is over well before the notes are, so it reads as an entrance. */
private const val LOGO_GROW_FRACTION = 0.35f

/**
 * Short on purpose. Long enough to be seen, short enough that nobody opening the app
 * to check a booking time resents it.
 */
private const val DURATION_MILLIS = 1400
