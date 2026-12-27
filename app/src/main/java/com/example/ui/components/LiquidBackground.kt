package com.example.ui.components

import android.content.Context
import android.os.PowerManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalLiquidPalette
import kotlin.math.PI
import kotlin.math.sin

private data class DropletSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radiusFrac: Float,
    val phaseOffset: Float,
)

private val DROPLETS = listOf(
    DropletSpec(0.11f, 0.14f, 0.052f, 0.0f),
    DropletSpec(0.86f, 0.12f, 0.072f, 1.3f),
    DropletSpec(0.75f, 0.44f, 0.036f, 2.2f),
    DropletSpec(0.14f, 0.62f, 0.044f, 3.1f),
    DropletSpec(0.88f, 0.72f, 0.056f, 4.0f),
    DropletSpec(0.46f, 0.08f, 0.032f, 5.1f),
)

private val STROKE_DROPLET = Stroke(width = 1.2f)

/**
 * Adaptive liquid theme background featuring the Sexta Compañía Menque emblem
 * centered smoothly behind translucent cards, pre-allocated wave Paths,
 * and automatic pause in background or Battery Saver mode.
 */
@Composable
fun LiquidBackground(
    animate: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLiquidPalette.current
    val context = LocalContext.current
    val powerSaverActive = remember(context) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isPowerSaveMode == true
    }
    val shouldAnimate = animate && !powerSaverActive

    val wavePhase: Float
    val floatPhase: Float
    if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "liquid_bg")
        val wp by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wave_phase",
        )
        val fp by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "float_phase",
        )
        wavePhase = wp
        floatPhase = fp
    } else {
        wavePhase = 0.6f
        floatPhase = 0.0f
    }

    val cyanWave = remember { Path() }
    val mintWave = remember { Path() }

    Box(modifier = modifier.fillMaxSize()) {
        // Base gradient & radial glows
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to palette.bgTop,
                        0.55f to palette.bgMid,
                        1.0f to palette.bgBottom,
                    ),
                ),
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.glowLeft, Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.04f),
                    radius = w * 0.85f,
                ),
                center = Offset(w * 0.14f, h * 0.04f),
                radius = w * 0.85f,
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.glowRight, Color.Transparent),
                    center = Offset(w * 0.90f, h * 0.10f),
                    radius = w * 0.80f,
                ),
                center = Offset(w * 0.90f, h * 0.10f),
                radius = w * 0.80f,
            )
        }

        // Sexta Compañía Menque emblem watermark centered in the theme background
        Image(
            painter = painterResource(id = R.drawable.logo_sexta_cia),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
                .sizeIn(maxWidth = 380.dp, maxHeight = 420.dp)
                .clip(CircleShape)
                .alpha(palette.emblemAlpha),
        )

        // Liquid ocean waves & floating droplets over the emblem edge
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            cyanWave.reset()
            val cyanBaseY = h * 0.78f
            val cyanAmp = h * 0.045f
            cyanWave.moveTo(0f, h)
            cyanWave.lineTo(0f, cyanBaseY)
            val steps = 24
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                cyanWave.lineTo(t * w, cyanBaseY + sin(t * 2f * PI.toFloat() + wavePhase) * cyanAmp)
            }
            cyanWave.lineTo(w, h)
            cyanWave.close()
            drawPath(path = cyanWave, color = palette.wavePrimary)

            mintWave.reset()
            val mintBaseY = h * 0.84f
            val mintAmp = h * 0.036f
            mintWave.moveTo(0f, h)
            mintWave.lineTo(0f, mintBaseY)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                mintWave.lineTo(t * w, mintBaseY + sin(t * 2.4f * PI.toFloat() - wavePhase * 1.25f) * mintAmp)
            }
            mintWave.lineTo(w, h)
            mintWave.close()
            drawPath(path = mintWave, color = palette.waveSecondary)

            if (!palette.isNightTactical) {
                val minDim = minOf(w, h)
                DROPLETS.forEach { d ->
                    val r = minDim * d.radiusFrac
                    val cy = h * d.yFrac + sin(floatPhase + d.phaseOffset) * (r * 0.45f)
                    val cx = w * d.xFrac
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.42f), Color.White.copy(alpha = 0.03f)),
                            start = Offset(cx - r, cy - r),
                            end = Offset(cx + r, cy + r),
                        ),
                        radius = r,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = if (palette.isDark) 0.20f else 0.55f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = STROKE_DROPLET,
                    )
                    drawCircle(
                        color = palette.dropletHighlight,
                        radius = r * 0.22f,
                        center = Offset(cx - r * 0.34f, cy - r * 0.36f),
                    )
                }
            }
        }
    }
}
