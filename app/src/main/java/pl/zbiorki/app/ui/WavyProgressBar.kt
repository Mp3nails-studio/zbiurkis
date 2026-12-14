package pl.zbiorki.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/**
 * Falujący pasek postępu w stylu Material 3 Expressive, narysowany ręcznie,
 * żeby nie zależeć od wersji biblioteki Material 3. Fala powoli „płynie”,
 * a postęp zmienia się sprężynowo.
 */
@Composable
fun WavyProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow),
        label = "postep",
    )
    val transition = rememberInfiniteTransition(label = "fala")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 1600, easing = LinearEasing)),
        label = "faza",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp),
    ) {
        val stroke = 4.dp.toPx()
        val amplitude = 3.dp.toPx()
        val wavelength = 30.dp.toPx()
        val inset = stroke / 2f
        val cy = size.height / 2f
        val endX = size.width * animated

        // tor (niewypełniona część)
        val trackStart = max(endX + stroke, inset)
        if (trackStart < size.width - inset) {
            drawLine(
                color = trackColor,
                start = Offset(trackStart, cy),
                end = Offset(size.width - inset, cy),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }

        // fala (wypełniona część)
        if (animated > 0f) {
            val last = max(endX - inset, inset)
            val path = Path()
            var x = inset
            path.moveTo(x, cy + amplitude * sin(2f * PI.toFloat() * x / wavelength - phase))
            while (x < last) {
                x = minOf(x + 2f, last)
                path.lineTo(x, cy + amplitude * sin(2f * PI.toFloat() * x / wavelength - phase))
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
