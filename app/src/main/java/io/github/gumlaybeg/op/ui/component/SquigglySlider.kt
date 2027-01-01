package io.github.gumlaybeg.op.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

object SquigglySlider {
    @Immutable
    data class SquigglesSpec(
        val strokeWidth: Dp = 3.dp,
        val wavelength: Dp = 24.dp,
        val amplitude: Dp = 2.dp,
        val animatorDurationMs: Int = 1800,
    )
}

/**
 * Material 3 (1.5.0+) compatible animated squiggly slider.
 * Replaces me.saket.squigglyslider:squigglyslider:1.0.0 which crashes with
 * NoSuchMethodError against Material3 1.5.0's updated Slider overloads.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SquigglySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    squigglesSpec: SquigglySlider.SquigglesSpec = SquigglySlider.SquigglesSpec(),
) {
    val hasValidRange = valueRange.endInclusive > valueRange.start
    val safeRange = if (hasValidRange) valueRange else valueRange.start..(valueRange.start + 1f)
    val safeValue = value.coerceIn(safeRange.start, safeRange.endInclusive)

    val sliderState = remember(safeRange, steps) {
        SliderState(
            value = safeValue,
            steps = steps,
            trackRange = safeRange,
        )
    }

    LaunchedEffect(safeValue, sliderState.isDragging) {
        if (!sliderState.isDragging) {
            sliderState.value = safeValue
        }
    }

    val targetAmplitude = if (squigglesSpec.amplitude > 0.dp) squigglesSpec.amplitude else 0.dp
    val animatedAmplitude by animateDpAsState(
        targetValue = targetAmplitude,
        animationSpec = spring(),
        label = "squiggly_amplitude",
    )

    val phase = if (targetAmplitude > 0.dp) {
        val transition = rememberInfiniteTransition(label = "squiggly_phase")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = squigglesSpec.animatorDurationMs.coerceAtLeast(300),
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "squiggly_phase_value",
        )
        animatedPhase
    } else {
        0f
    }

    val activeTrackColor = if (enabled) colors.activeTrackColor else colors.disabledActiveTrackColor
    val inactiveTrackColor = if (enabled) colors.inactiveTrackColor else colors.disabledInactiveTrackColor

    Slider(
        state = sliderState,
        onValueChange = { newValue ->
            if (hasValidRange) {
                sliderState.value = newValue
                onValueChange(newValue)
            }
        },
        onValueChangeFinished = onValueChangeFinished,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        thumb = {
            SliderDefaults.Thumb(
                interactionSource = interactionSource,
                colors = colors,
                enabled = enabled,
            )
        },
        track = { state ->
            val rangeSpan = (state.trackRange.endInclusive - state.trackRange.start)
            val fraction = if (hasValidRange && rangeSpan > 0f) {
                ((state.value - state.trackRange.start) / rangeSpan).coerceIn(0f, 1f)
            } else {
                0f
            }

            val canvasHeight = (squigglesSpec.strokeWidth + (squigglesSpec.amplitude * 2) + 8.dp)
                .coerceAtLeast(16.dp)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight),
            ) {
                val centerY = size.height / 2f
                val strokePx = squigglesSpec.strokeWidth.toPx().coerceAtLeast(1f)
                val activeEndX = (size.width * fraction).coerceIn(0f, size.width)
                val waveLengthPx = squigglesSpec.wavelength.toPx().coerceAtLeast(8f)
                val amplitudePx = animatedAmplitude.toPx()

                // Inactive straight track
                if (activeEndX < size.width) {
                    drawLine(
                        color = inactiveTrackColor,
                        start = Offset(activeEndX, centerY),
                        end = Offset(size.width, centerY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                }

                // Active squiggly (or straight when paused) track
                if (activeEndX > 0f) {
                    if (amplitudePx <= 0.5f) {
                        drawLine(
                            color = activeTrackColor,
                            start = Offset(0f, centerY),
                            end = Offset(activeEndX, centerY),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round,
                        )
                    } else {
                        val path = Path()
                        val stepPx = 4f
                        val twoPiOverLambda = (2.0 * PI / waveLengthPx).toFloat()
                        val fadeWidth = (waveLengthPx * 0.6f).coerceAtLeast(1f)

                        var x = 0f
                        while (x <= activeEndX) {
                            // Smoothly taper amplitude to 0 at start and thumb edge
                            val startEnvelope = (x / fadeWidth).coerceIn(0f, 1f)
                            val endEnvelope = ((activeEndX - x) / fadeWidth).coerceIn(0f, 1f)
                            val envelope = minOf(startEnvelope, endEnvelope)
                            val y = centerY + sin(x * twoPiOverLambda - phase) * amplitudePx * envelope
                            if (x == 0f) {
                                path.moveTo(x, y)
                            } else {
                                path.lineTo(x, y)
                            }
                            if (x == activeEndX) break
                            x = (x + stepPx).coerceAtMost(activeEndX)
                        }

                        drawPath(
                            path = path,
                            color = activeTrackColor,
                            style = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }
        },
        modifier = modifier,
    )
}
