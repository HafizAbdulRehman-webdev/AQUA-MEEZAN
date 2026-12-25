package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.CrystalSky
import com.example.ui.theme.DeepOcean
import com.example.ui.theme.GlacialMint
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class HalaStageState {
    IDLE,
    THINKING,
    SPEAKING
}

@Composable
fun LocalAsyncImage(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

/**
 * Ambient animated underwater caustic gradient & rising 3D glass bubbles background.
 */
@Composable
fun AquaAtmosphereBackground(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "aqua_atmosphere")
    val bubblePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubble_phase"
    )
    val causticShift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "caustic_shift"
    )

    val bubbles = remember {
        listOf(
            Triple(0.12f, 0.0f, 9f),
            Triple(0.28f, 0.25f, 14f),
            Triple(0.47f, 0.62f, 7f),
            Triple(0.68f, 0.12f, 12f),
            Triple(0.84f, 0.48f, 16f),
            Triple(0.91f, 0.80f, 8f),
            Triple(0.22f, 0.72f, 10f),
            Triple(0.58f, 0.88f, 11f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        AbyssNavy,
                        DeepOcean,
                        AbyssNavy
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right soft aqua radial aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AquaCyan.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f + cos(causticShift) * 28f, h * 0.12f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.85f + cos(causticShift) * 28f, h * 0.12f),
                radius = w * 0.72f
            )

            // Mid-left secondary glacial shimmer
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CrystalSky.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.12f, h * 0.56f + sin(causticShift) * 32f),
                    radius = w * 0.6f
                ),
                center = Offset(w * 0.12f, h * 0.56f + sin(causticShift) * 32f),
                radius = w * 0.6f
            )

            // Rising translucent 3D glass bubbles
            bubbles.forEachIndexed { idx, (xFrac, startOffset, r) ->
                val yProg = (bubblePhase + startOffset) % 1f
                val y = h * (1.06f - yProg * 1.16f)
                val drift = sin(yProg * 4f * PI + idx).toFloat() * 14f
                val x = w * xFrac + drift
                val alpha = (1f - yProg).coerceIn(0.05f, 0.35f)

                drawCircle(
                    color = AquaCyan.copy(alpha = alpha * 0.38f),
                    radius = r,
                    center = Offset(x, y),
                    style = Stroke(width = 1.4f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.55f),
                    radius = r * 0.25f,
                    center = Offset(x - r * 0.32f, y - r * 0.32f)
                )
            }
        }
    }
}

/**
 * Interactive 3D animated stage showcasing Hala, Aqua Meezan's AI female character.
 * Supports drag-to-tilt 3D perspective, breathing levitation, orbiting hologram rings,
 * and dynamic soundwave pulse rings when thinking or speaking.
 */
@Composable
fun Hala3DAnimatedStage(
    state: HalaStageState,
    modifier: Modifier = Modifier,
    height: Dp = 270.dp,
    interactiveTilt: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "hala_3d_stage")
    val floatY by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val swayRotY by transition.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway_rot_y"
    )
    val breathScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (state == HalaStageState.SPEAKING) 1.045f else 1.018f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (state == HalaStageState.SPEAKING) 620 else 2600,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val ringSpin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    HalaStageState.THINKING -> 2400
                    HalaStageState.SPEAKING -> 4200
                    HalaStageState.IDLE -> 11000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_spin"
    )
    val pulseProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )

    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }
    val dragRotX by animateFloatAsState(
        targetValue = targetTiltX,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "drag_rot_x"
    )
    val dragRotY by animateFloatAsState(
        targetValue = targetTiltY,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "drag_rot_y"
    )

    val haloColor = when (state) {
        HalaStageState.IDLE -> AquaCyan
        HalaStageState.THINKING -> CrystalSky
        HalaStageState.SPEAKING -> GlacialMint
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF06233A),
                        Color(0xFF051B2C),
                        Color(0xFF041422)
                    )
                )
            )
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            haloColor.copy(alpha = 0.65f),
                            GlassBorder.copy(alpha = 0.35f),
                            GlacialMint.copy(alpha = 0.45f)
                        )
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .then(
                if (interactiveTilt) {
                    Modifier.pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                targetTiltX = 0f
                                targetTiltY = 0f
                            },
                            onDragCancel = {
                                targetTiltX = 0f
                                targetTiltY = 0f
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            targetTiltY = (targetTiltY + dragAmount.x * 0.08f).coerceIn(-16f, 16f)
                            targetTiltX = (targetTiltX - dragAmount.y * 0.08f).coerceIn(-12f, 12f)
                        }
                    }
                } else Modifier
            )
    ) {
        // Orbiting 3D Hologram & Audio Wave Canvas behind Hala
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    cameraDistance = 14f * density
                    rotationX = dragRotX * 0.65f
                    rotationY = (swayRotY + dragRotY) * 0.65f
                }
        ) {
            val center = Offset(size.width / 2f, size.height * 0.48f)
            val baseRadius = size.minDimension * 0.39f

            // Glowing soft ambient aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        haloColor.copy(alpha = if (state == HalaStageState.SPEAKING) 0.34f else 0.2f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.65f
                ),
                radius = baseRadius * 1.65f,
                center = center
            )

            // Outer rotating orbital arc
            drawArc(
                color = haloColor.copy(alpha = 0.65f),
                startAngle = ringSpin,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(center.x - baseRadius * 1.18f, center.y - baseRadius * 1.18f),
                size = androidx.compose.ui.geometry.Size(baseRadius * 2.36f, baseRadius * 2.36f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = GlacialMint.copy(alpha = 0.45f),
                startAngle = -ringSpin * 1.25f + 160f,
                sweepAngle = 85f,
                useCenter = false,
                topLeft = Offset(center.x - baseRadius * 1.06f, center.y - baseRadius * 1.06f),
                size = androidx.compose.ui.geometry.Size(baseRadius * 2.12f, baseRadius * 2.12f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )

            // Expanding sonar / speaking ripple
            if (state != HalaStageState.IDLE) {
                val r1 = baseRadius * (0.95f + pulseProgress * 0.55f)
                val a1 = (1f - pulseProgress) * 0.55f
                drawCircle(
                    color = haloColor.copy(alpha = a1),
                    radius = r1,
                    center = center,
                    style = Stroke(width = 3f)
                )
            }
        }

        // Floating 3D Character Portrait with perspective camera
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = height * 0.78f, height = height)
                .padding(vertical = 8.dp)
                .graphicsLayer {
                    cameraDistance = 16f * density
                    translationY = floatY * density
                    rotationY = swayRotY + dragRotY
                    rotationX = dragRotX
                    scaleX = breathScale
                    scaleY = breathScale
                }
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = haloColor.copy(alpha = 0.45f),
                    spotColor = haloColor.copy(alpha = 0.55f)
                )
                .clip(RoundedCornerShape(24.dp))
        ) {
            LocalAsyncImage(
                resId = R.drawable.img_ai_meezan_host_1798219941284,
                contentDescription = "Hala, Aqua Meezan 3D AI female concierge",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            // Soft bottom fade so character merges into the holographic stage
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.65f to Color.Transparent,
                            1f to AbyssNavy.copy(alpha = 0.65f)
                        )
                    )
            )
        }

        // Live audio waveform bars at bottom when speaking/thinking
        if (state != HalaStageState.IDLE) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .size(width = 120.dp, height = 22.dp)
            ) {
                val bars = 11
                val barSpacing = size.width / bars
                for (i in 0 until bars) {
                    val wave = sin(ringSpin * PI / 18f + i * 0.9f).toFloat()
                    val hFrac = (0.35f + 0.65f * kotlin.math.abs(wave))
                    val barH = size.height * hFrac
                    val x = barSpacing * i + barSpacing / 2f
                    drawLine(
                        color = haloColor,
                        start = Offset(x, size.height / 2f - barH / 2f),
                        end = Offset(x, size.height / 2f + barH / 2f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

/**
 * Compact floating animated avatar chip for Hala on Home screen banner.
 */
@Composable
fun HalaMiniOrb(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val transition = rememberInfiniteTransition(label = "hala_mini_orb")
    val ringAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_orb_ring"
    )
    val bob by transition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_orb_bob"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .offset(y = bob.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(
                color = AquaCyan,
                startAngle = ringAngle,
                sweepAngle = 140f,
                useCenter = false,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = GlacialMint.copy(alpha = 0.7f),
                startAngle = ringAngle + 190f,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )
        }
        Surface(
            shape = CircleShape,
            color = GlassSurface,
            modifier = Modifier.size(size - 8.dp)
        ) {
            LocalAsyncImage(
                resId = R.drawable.img_ai_meezan_host_1798219941284,
                contentDescription = "Hala AI avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

/**
 * Animated liquid wave progress indicator symbolizing purified water reservoir level.
 */
@Composable
fun AnimatedWaterWaveStrip(
    modifier: Modifier = Modifier,
    color: Color = AquaCyan
) {
    val transition = rememberInfiniteTransition(label = "water_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier) {
        val path = Path()
        val midY = size.height * 0.55f
        val amp = size.height * 0.25f
        path.moveTo(0f, size.height)
        val step = 8f
        var x = 0f
        while (x <= size.width + step) {
            val y = midY + sin((x / size.width) * 2.5f * PI + phase).toFloat() * amp
            path.lineTo(x, y)
            x += step
        }
        path.lineTo(size.width, size.height)
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.5f), color.copy(alpha = 0.08f))
            )
        )
    }
}
