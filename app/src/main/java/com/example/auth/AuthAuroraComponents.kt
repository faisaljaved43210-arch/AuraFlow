package com.example.auth

import android.graphics.PathMeasure
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraMagenta
import com.example.ui.theme.AuraPink
import com.example.ui.theme.AuraPurple
import com.example.ui.theme.AuraSunsetOrange
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite
import com.example.ui.theme.GreatVibesFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class AuroraParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val speed: Float,
    val phase: Float,
    val color: Color,
)

@Composable
fun AuraAnimatedBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "auroraBg")
    val wavePhaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )
    val driftPhaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "driftPhase",
    )

    val particles = remember {
        val rng = Random(42)
        val palette = listOf(AuraPink, AuraGreen, AuraSunsetOrange, AuraPurple, AuraWhite)
        List(20) { idx ->
            AuroraParticle(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radiusDp = 1.2f + rng.nextFloat() * 2.2f,
                speed = 0.018f + rng.nextFloat() * 0.042f,
                phase = rng.nextFloat() * (2f * PI).toFloat(),
                color = palette[idx % palette.size],
            )
        }
    }

    val wavePathA = remember { Path() }
    val wavePathB = remember { Path() }
    val waveAFill = remember {
        Brush.verticalGradient(
            colors = listOf(
                AuraPurple.copy(alpha = 0.16f),
                AuraMagenta.copy(alpha = 0.14f),
                AuraSunsetOrange.copy(alpha = 0.10f),
                Color.Transparent,
            ),
        )
    }
    val waveBStroke = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                AuraPink.copy(alpha = 0.18f),
                AuraGreen.copy(alpha = 0.14f),
                Color.Transparent,
            ),
        )
    }
    val vignetteBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                AuraBlack.copy(alpha = 0.30f),
                AuraBlack.copy(alpha = 0.22f),
                AuraBlack.copy(alpha = 0.52f),
                AuraBlack.copy(alpha = 0.80f),
            ),
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(AuraBlack),
    ) {
        val wavePhase = wavePhaseState.value
        val driftPhase = driftPhaseState.value
        val w = size.width
        val h = size.height

        // Layered soft translucent aurora orbs (zero per-frame shader allocations)
        val purpleCenter = Offset(
            w * (0.20f + 0.14f * sin(driftPhase)),
            h * (0.16f + 0.06f * cos(wavePhase)),
        )
        drawCircle(color = AuraPurple.copy(alpha = 0.11f), radius = w * 0.82f, center = purpleCenter)
        drawCircle(color = AuraPurple.copy(alpha = 0.14f), radius = w * 0.52f, center = purpleCenter)

        val pinkCenter = Offset(
            w * (0.82f + 0.12f * cos(wavePhase)),
            h * (0.34f + 0.10f * sin(driftPhase)),
        )
        drawCircle(color = AuraPink.copy(alpha = 0.10f), radius = w * 0.78f, center = pinkCenter)
        drawCircle(color = AuraMagenta.copy(alpha = 0.13f), radius = w * 0.46f, center = pinkCenter)

        val orangeCenter = Offset(
            w * (0.24f + 0.16f * cos(driftPhase + 1.4f)),
            h * (0.76f + 0.08f * sin(wavePhase)),
        )
        drawCircle(color = AuraSunsetOrange.copy(alpha = 0.09f), radius = w * 0.74f, center = orangeCenter)
        drawCircle(color = AuraSunsetOrange.copy(alpha = 0.12f), radius = w * 0.42f, center = orangeCenter)

        val greenCenter = Offset(
            w * (0.74f + 0.18f * sin(wavePhase + 2.1f)),
            h * (0.84f + 0.06f * cos(driftPhase)),
        )
        drawCircle(color = AuraGreen.copy(alpha = 0.08f), radius = w * 0.64f, center = greenCenter)
        drawCircle(color = AuraGreen.copy(alpha = 0.10f), radius = w * 0.36f, center = greenCenter)

        // Flowing translucent silk aurora waves
        wavePathA.reset()
        wavePathA.moveTo(0f, h * 0.62f)
        wavePathA.cubicTo(
            w * 0.28f, h * (0.48f + 0.08f * sin(wavePhase)),
            w * 0.68f, h * (0.72f + 0.07f * cos(driftPhase)),
            w, h * (0.56f + 0.05f * sin(wavePhase + 1f)),
        )
        wavePathA.lineTo(w, h)
        wavePathA.lineTo(0f, h)
        wavePathA.close()
        drawPath(path = wavePathA, brush = waveAFill)

        wavePathB.reset()
        wavePathB.moveTo(0f, h * 0.28f)
        wavePathB.cubicTo(
            w * 0.35f, h * (0.38f + 0.06f * cos(wavePhase)),
            w * 0.66f, h * (0.14f + 0.07f * sin(driftPhase)),
            w, h * (0.30f + 0.05f * cos(driftPhase + 0.8f)),
        )
        drawPath(
            path = wavePathB,
            brush = waveBStroke,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
        )

        // Subtle glowing particles gently drifting upward & twinkling (zero shader allocations)
        val normTime = wavePhase / (2f * PI).toFloat()
        val driftPx = 14.dp.toPx()
        particles.forEach { p ->
            val yFrac = (p.yFraction - normTime * p.speed * 10f).let {
                val mod = it % 1f
                if (mod < 0f) mod + 1f else mod
            }
            val x = w * p.xFraction + sin(driftPhase + p.phase) * driftPx
            val y = h * yFrac
            val twinkle = 0.35f + 0.65f * ((sin(wavePhase * 3f + p.phase) + 1f) / 2f)
            val rPx = p.radiusDp.dp.toPx()
            val center = Offset(x, y)
            drawCircle(
                color = p.color.copy(alpha = 0.16f * twinkle),
                radius = rPx * 3.6f,
                center = center,
            )
            drawCircle(
                color = p.color.copy(alpha = 0.34f * twinkle),
                radius = rPx * 1.9f,
                center = center,
            )
            drawCircle(
                color = AuraWhite.copy(alpha = 0.62f * twinkle),
                radius = rPx * 0.7f,
                center = center,
            )
        }

        // Matte-black vignette so text & glass inputs stay crystal-clear
        drawRect(brush = vignetteBrush)
    }
}

@Composable
fun AuraFlowSignatureLogo(
    modifier: Modifier = Modifier,
) {
    // Play signature writing animation ONCE; stays permanently visible afterward
    var hasFinished by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (hasFinished) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!hasFinished) {
            repeat(2) { withFrameNanos { } }
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2300, easing = FastOutSlowInEasing),
            )
            hasFinished = true
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "sigPulse")
    val glowPulseState = pulseTransition.animateFloat(
        initialValue = 0.26f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glowPulse",
    )

    val signatureGradient = remember {
        Brush.horizontalGradient(
            colors = listOf(
                AuraPink,
                AuraWhite,
                AuraMagenta,
                AuraPurple,
                AuraGreen,
            ),
        )
    }

    val haloBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                AuraPink,
                AuraPurple,
                AuraGreen,
            ),
        )
    }

    val flourishPath = remember { Path() }
    val flourishSegAndroid = remember { android.graphics.Path() }
    val flourishMeasure = remember { PathMeasure() }
    val flourishPos = remember { FloatArray(2) }
    val cachedSize = remember { floatArrayOf(0f, 0f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .drawBehind {
                    val p = progress.value
                    val glowPulse = glowPulseState.value
                    val alpha = if (hasFinished) glowPulse else (0.18f + 0.30f * p)
                    drawCircle(
                        color = AuraPink.copy(alpha = alpha * 0.24f),
                        radius = size.width * 0.28f,
                        center = Offset(size.width * 0.32f, size.height * 0.50f),
                    )
                    drawCircle(
                        color = AuraPurple.copy(alpha = alpha * 0.26f),
                        radius = size.width * 0.26f,
                        center = Offset(size.width * 0.52f, size.height * 0.46f),
                    )
                    drawCircle(
                        color = AuraGreen.copy(alpha = alpha * 0.20f),
                        radius = size.width * 0.22f,
                        center = Offset(size.width * 0.70f, size.height * 0.52f),
                    )
                },
        ) {
            // Soft outer neon glow pass (clipped progressively left -> right in draw phase only)
            Text(
                text = "AuraFlow",
                style = TextStyle(
                    fontFamily = GreatVibesFontFamily,
                    fontSize = 70.sp,
                    lineHeight = 84.sp,
                    brush = haloBrush,
                ),
                maxLines = 1,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = if (hasFinished) glowPulseState.value else 0.55f
                    }
                    .padding(horizontal = 16.dp)
                    .drawWithContent {
                        val textReveal = ((progress.value - 0.06f) / 0.76f).coerceIn(0f, 1f)
                        clipRect(left = 0f, top = 0f, right = size.width * textReveal, bottom = size.height) {
                            this@drawWithContent.drawContent()
                        }
                    },
            )

            // Crisp luminous handwritten signature stroke pass
            Text(
                text = "AuraFlow",
                style = TextStyle(
                    fontFamily = GreatVibesFontFamily,
                    fontSize = 68.sp,
                    lineHeight = 82.sp,
                    brush = signatureGradient,
                ),
                maxLines = 1,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .drawWithContent {
                        val textReveal = ((progress.value - 0.06f) / 0.76f).coerceIn(0f, 1f)
                        clipRect(left = 0f, top = 0f, right = size.width * textReveal, bottom = size.height) {
                            this@drawWithContent.drawContent()
                        }
                    },
            )

            // Invisible glowing neon pen trail, moving nib spark & calligraphic flourish
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = progress.value
                val textReveal = ((p - 0.06f) / 0.76f).coerceIn(0f, 1f)
                val flourishReveal = ((p - 0.62f) / 0.38f).coerceIn(0f, 1f)
                val penActive = p in 0.02f..0.99f
                val glowPulse = glowPulseState.value

                val w = size.width
                val h = size.height
                val leftEdge = w * 0.14f
                val rightEdge = w * 0.86f
                val span = rightEdge - leftEdge

                if (cachedSize[0] != w || cachedSize[1] != h) {
                    cachedSize[0] = w
                    cachedSize[1] = h
                    flourishPath.reset()
                    flourishPath.moveTo(w * 0.22f, h * 0.80f)
                    flourishPath.cubicTo(
                        w * 0.42f, h * 0.90f,
                        w * 0.62f, h * 0.72f,
                        w * 0.80f, h * 0.82f,
                    )
                    flourishMeasure.setPath(flourishPath.asAndroidPath(), false)
                }

                // Subtle opening light trail gliding along baseline
                if (penActive && textReveal < 1f) {
                    val penX = leftEdge + span * textReveal
                    val penY = h * (0.48f - 0.10f * sin(textReveal * 11f))
                    val startX = (penX - 72.dp.toPx()).coerceAtLeast(leftEdge - 16.dp.toPx())
                    drawLine(
                        color = AuraGreen.copy(alpha = 0.75f),
                        start = Offset(startX, h * 0.50f),
                        end = Offset(penX, penY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawSparkleNib(center = Offset(penX, penY), radius = 16.dp.toPx())
                }

                // Graceful glowing flourish swoosh beneath "AuraFlow"
                if (flourishReveal > 0.01f) {
                    flourishSegAndroid.reset()
                    val endLen = flourishMeasure.length * flourishReveal
                    flourishMeasure.getSegment(0f, endLen, flourishSegAndroid, true)
                    val segPath = flourishSegAndroid.asComposePath()
                    drawPath(
                        path = segPath,
                        brush = haloBrush,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        alpha = if (hasFinished) glowPulse * 0.85f else 0.42f,
                    )
                    drawPath(
                        path = segPath,
                        brush = haloBrush,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    if (penActive && flourishReveal < 0.99f) {
                        flourishMeasure.getPosTan(endLen, flourishPos, null)
                        drawSparkleNib(center = Offset(flourishPos[0], flourishPos[1]), radius = 13.dp.toPx())
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Share Your World.",
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.6.sp,
            ),
            color = AuraWhite.copy(alpha = 0.82f),
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = (progress.value * 1.4f).coerceIn(0f, 1f)
            },
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkleNib(
    center: Offset,
    radius: Float,
) {
    drawCircle(
        color = AuraGreen.copy(alpha = 0.24f),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = AuraPink.copy(alpha = 0.45f),
        radius = radius * 0.56f,
        center = center,
    )
    drawCircle(
        color = AuraWhite.copy(alpha = 0.92f),
        radius = radius * 0.24f,
        center = center,
    )
    val arm = radius * 0.65f
    drawLine(
        color = AuraWhite,
        start = Offset(center.x - arm, center.y),
        end = Offset(center.x + arm, center.y),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = AuraWhite,
        start = Offset(center.x, center.y - arm),
        end = Offset(center.x, center.y + arm),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round,
    )
}

@Composable
fun AuraGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    errorText: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val hasError = !errorText.isNullOrBlank()

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        isError = hasError,
        placeholder = {
            Text(
                text = placeholder,
                color = AuraTextTertiary,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (hasError) com.example.ui.theme.AuraError else AuraPink.copy(alpha = 0.90f),
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        tint = AuraTextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else null,
        supportingText = if (hasError) {
            {
                Text(
                    text = errorText.orEmpty(),
                    color = com.example.ui.theme.AuraError,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        } else null,
        singleLine = true,
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = AuraWhite),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AuraGreen,
            unfocusedBorderColor = AuraPink.copy(alpha = 0.55f),
            errorBorderColor = com.example.ui.theme.AuraError,
            focusedContainerColor = AuraBlack.copy(alpha = 0.52f),
            unfocusedContainerColor = AuraBlack.copy(alpha = 0.36f),
            errorContainerColor = AuraBlack.copy(alpha = 0.44f),
            focusedTextColor = AuraWhite,
            unfocusedTextColor = AuraWhite,
            errorTextColor = AuraWhite,
            cursorColor = AuraGreen,
            errorCursorColor = com.example.ui.theme.AuraError,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun AuraAnimatedGradientButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "btnPressScale",
    )

    val shimmerTransition = rememberInfiniteTransition(label = "btnShimmer")
    val sheenProgressState = shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "btnSheen",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .scale(scale)
            .drawBehind {
                if (enabled) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                AuraPink.copy(alpha = 0.36f),
                                AuraPurple.copy(alpha = 0.32f),
                                AuraGreen.copy(alpha = 0.34f),
                            ),
                        ),
                        topLeft = Offset(-4.dp.toPx(), 2.dp.toPx()),
                        size = Size(size.width + 8.dp.toPx(), size.height + 2.dp.toPx()),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    )
                }
            }
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (enabled) {
                    Brush.horizontalGradient(listOf(AuraPink, AuraMagenta, AuraPurple))
                } else {
                    Brush.horizontalGradient(listOf(AuraPurple.copy(alpha = 0.38f), AuraPink.copy(alpha = 0.32f)))
                },
            )
            .border(
                width = 1.1.dp,
                brush = Brush.horizontalGradient(
                    listOf(AuraGreen.copy(alpha = if (enabled) 0.78f else 0.25f), AuraPink.copy(alpha = 0.55f), AuraGreen.copy(alpha = if (enabled) 0.65f else 0.22f))
                ),
                shape = RoundedCornerShape(18.dp),
            )
            .drawWithContent {
                drawContent()
                if (enabled && !isLoading) {
                    val sx = size.width * sheenProgressState.value
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, AuraWhite.copy(alpha = 0.16f), Color.Transparent),
                            start = Offset(sx - 60.dp.toPx(), 0f),
                            end = Offset(sx + 60.dp.toPx(), size.height),
                        ),
                    )
                }
            }
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        if (isLoading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = AuraWhite,
                    strokeWidth = 2.2.dp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Please wait...",
                    style = MaterialTheme.typography.labelLarge,
                    color = AuraWhite,
                )
            }
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                ),
                color = AuraWhite,
            )
        }
    }
}
