package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LocalBroadcastPalette
import kotlin.math.abs

@OptIn(UnstableApi::class)
@Composable
fun Media3PlayerSurface(
    player: ExoPlayer,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier.background(Color.Black),
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = false
                keepScreenOn = true
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShutterBackgroundColor(AndroidColor.BLACK)
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        },
        update = { playerView ->
            if (playerView.player !== player) {
                playerView.player = player
            }
        },
    )
}

/**
 * High-performance channel logo using Coil's AsyncImage (NO SubcomposeAsyncImage!)
 * with fixed downsampled decode size (160x110) and hardware bitmaps so LazyColumn/LazyGrid
 * scrolling stays 60fps even on low-end Android TV devices.
 */
@Composable
fun ChannelLogo(
    logoUrl: String?,
    channelName: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
) {
    val palette = LocalBroadcastPalette.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val contentDesc = stringResource(R.string.cd_channel_logo, channelName)
    val context = LocalContext.current

    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.surfaceElevated)
            .border(1.dp, palette.outline.copy(alpha = 0.55f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (logoUrl.isNullOrBlank()) {
            ChannelMonogram(channelName = channelName)
        } else {
            var imageLoaded by remember(logoUrl) { mutableStateOf(false) }
            if (!imageLoaded) {
                ChannelMonogram(channelName = channelName)
            }
            val request = remember(logoUrl) {
                ImageRequest.Builder(context)
                    .data(logoUrl)
                    .size(160, 110)
                    .crossfade(false)
                    .allowHardware(true)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDesc,
                contentScale = ContentScale.Fit,
                onSuccess = { imageLoaded = true },
                onError = { imageLoaded = false },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
            )
        }
    }
}

@Composable
private fun ChannelMonogram(channelName: String) {
    val initials = remember(channelName) {
        val parts = channelName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        when {
            parts.isEmpty() -> "TV"
            parts.size == 1 -> parts[0].take(3).uppercase()
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        }
    }

    val accentColor = remember(channelName) {
        val palette = listOf(
            Color(0xFF00D4FF),
            Color(0xFF38BDF8),
            Color(0xFF818CF8),
            Color(0xFF34D399),
            Color(0xFFFBBF24),
            Color(0xFFF472B6),
        )
        palette[abs(channelName.hashCode()) % palette.size]
    }

    BasicText(
        text = initials,
        style = TextStyle(
            color = accentColor,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 0.4.sp,
        ),
        maxLines = 1,
    )
}

@Composable
fun BroadcastLoadingRing(
    modifier: Modifier = Modifier.size(44.dp),
    color: Color = BroadcastCyan,
    strokeWidth: Dp = 3.5.dp,
) {
    val transition = rememberInfiniteTransition(label = "loading_ring")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_angle",
    )

    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        drawArc(
            color = color.copy(alpha = 0.2f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
        rotate(degrees = angle) {
            drawArc(
                color = color,
                startAngle = 0f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun LivePulseDot(
    modifier: Modifier = Modifier.size(8.dp),
    color: Color = LiveCrimson,
    animated: Boolean = true,
) {
    if (!animated) {
        Canvas(modifier = modifier) {
            drawCircle(
                color = color.copy(alpha = 0.3f),
                radius = size.minDimension / 2f,
            )
            drawCircle(
                color = color,
                radius = size.minDimension * 0.35f,
            )
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "live_dot")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "live_alpha",
    )

    Canvas(modifier = modifier) {
        drawCircle(
            color = color.copy(alpha = alpha * 0.35f),
            radius = size.minDimension / 2f,
        )
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = size.minDimension * 0.32f,
        )
    }
}
