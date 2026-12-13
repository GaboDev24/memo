package com.memo.app.mascot

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.memo.app.domain.FlameState
import com.memo.app.ui.theme.MemoColors

/**
 * Llama vectorial de la racha en paleta estricta rojo/negro/blanco.
 * Apagada: gris carbón con contorno tenue.
 * Encendida: rojo vivo con núcleo blanco y parpadeo suave (respetando reducir animaciones).
 */
@Composable
fun FlameView(
    flameState: FlameState,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val scaleTarget = if (flameState.isLit) 1.0f else 0.92f
    val growScale by animateFloatAsState(
        targetValue = scaleTarget,
        animationSpec = if (reduceMotion) tween(0) else tween(320, easing = FastOutSlowInEasing),
        label = "flameGrow"
    )

    val flicker = if (flameState.isLit && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "flameFlicker")
        transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flickerScale"
        ).value
    } else {
        1.0f
    }

    val description = if (flameState.isLit) {
        "Llama encendida: ${flameState.streakDays} días seguidos"
    } else if (flameState.isAtRisk) {
        "Llama apagada con ${flameState.streakDays} días en juego"
    } else {
        "Llama apagada"
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description }
    ) {
        val w = this.size.width
        val h = this.size.height
        val totalScale = growScale * flicker

        scale(scaleX = totalScale, scaleY = totalScale, pivot = Offset(w / 2f, h * 0.85f)) {
            // Silueta exterior de la llama
            val outerPath = Path().apply {
                moveTo(w * 0.50f, h * 0.08f)
                cubicTo(w * 0.72f, h * 0.28f, w * 0.86f, h * 0.48f, w * 0.82f, h * 0.70f)
                cubicTo(w * 0.79f, h * 0.86f, w * 0.65f, h * 0.94f, w * 0.50f, h * 0.94f)
                cubicTo(w * 0.35f, h * 0.94f, w * 0.21f, h * 0.86f, w * 0.18f, h * 0.70f)
                cubicTo(w * 0.14f, h * 0.48f, w * 0.28f, h * 0.28f, w * 0.50f, h * 0.08f)
                close()
            }

            if (flameState.isLit) {
                drawPath(path = outerPath, color = MemoColors.RedPrimary)
                drawPath(
                    path = outerPath,
                    color = MemoColors.Black,
                    style = Stroke(width = w * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Núcleo blanco interior
                val innerPath = Path().apply {
                    moveTo(w * 0.50f, h * 0.36f)
                    cubicTo(w * 0.62f, h * 0.48f, w * 0.68f, h * 0.62f, w * 0.64f, h * 0.76f)
                    cubicTo(w * 0.61f, h * 0.84f, w * 0.56f, h * 0.88f, w * 0.50f, h * 0.88f)
                    cubicTo(w * 0.44f, h * 0.88f, w * 0.39f, h * 0.84f, w * 0.36f, h * 0.76f)
                    cubicTo(w * 0.32f, h * 0.62f, w * 0.38f, h * 0.48f, w * 0.50f, h * 0.36f)
                    close()
                }
                drawPath(path = innerPath, color = MemoColors.White)
            } else {
                drawPath(path = outerPath, color = MemoColors.Charcoal)
                drawPath(
                    path = outerPath,
                    color = MemoColors.CharcoalLight,
                    style = Stroke(width = w * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
