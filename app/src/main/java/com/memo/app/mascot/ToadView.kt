package com.memo.app.mascot

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.memo.app.ui.theme.MemoColors

/**
 * Personaje principal de Memo: el sapo.
 * Dibujado en vector puro (Compose Canvas) con paleta estricta rojo/negro/blanco
 * y 6 expresiones distintas, respetando reducir animaciones.
 */
@Composable
fun ToadView(
    mood: ToadMood,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    val bounceScale = if (!reduceMotion && (mood == ToadMood.CELEBRATING || mood == ToadMood.HAPPY)) {
        val transition = rememberInfiniteTransition(label = "toadBounce")
        transition.animateFloat(
            initialValue = 1.0f,
            targetValue = if (mood == ToadMood.CELEBRATING) 1.07f else 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (mood == ToadMood.CELEBRATING) 420 else 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "toadSquash"
        ).value
    } else {
        1.0f
    }

    val description = when (mood) {
        ToadMood.HAPPY -> "Sapo contento"
        ToadMood.NEUTRAL -> "Sapo atento"
        ToadMood.WORRIED -> "Sapo insistente"
        ToadMood.ANGRY -> "Sapo enojado"
        ToadMood.SLEEPING -> "Sapo dormido"
        ToadMood.CELEBRATING -> "Sapo celebrando hito"
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description }
    ) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = w * 0.055f

        scale(scaleX = bounceScale, scaleY = 2f - bounceScale, pivot = Offset(w * 0.5f, h * 0.9f)) {
            // Cuerpo / cabeza ancha del sapo
            drawRoundRect(
                color = MemoColors.White,
                topLeft = Offset(w * 0.10f, h * 0.30f),
                size = Size(w * 0.80f, h * 0.58f),
                cornerRadius = CornerRadius(w * 0.36f, w * 0.36f)
            )
            drawRoundRect(
                color = MemoColors.Black,
                topLeft = Offset(w * 0.10f, h * 0.30f),
                size = Size(w * 0.80f, h * 0.58f),
                cornerRadius = CornerRadius(w * 0.36f, w * 0.36f),
                style = Stroke(width = strokeW)
            )

            // Mejillas / parche rojo característico
            val cheekColor = if (mood == ToadMood.SLEEPING) MemoColors.CharcoalLight else MemoColors.RedPrimary
            drawCircle(
                color = cheekColor,
                radius = w * 0.08f,
                center = Offset(w * 0.23f, h * 0.62f)
            )
            drawCircle(
                color = cheekColor,
                radius = w * 0.08f,
                center = Offset(w * 0.77f, h * 0.62f)
            )

            // Ojos sobresalientes arriba
            val eyeRadius = w * 0.145f
            val leftEyeCenter = Offset(w * 0.30f, h * 0.28f)
            val rightEyeCenter = Offset(w * 0.70f, h * 0.28f)

            listOf(leftEyeCenter, rightEyeCenter).forEach { center ->
                drawCircle(color = MemoColors.White, radius = eyeRadius, center = center)
                drawCircle(
                    color = MemoColors.Black,
                    radius = eyeRadius,
                    center = center,
                    style = Stroke(width = strokeW)
                )
            }

            // Pupilas / párpados según estado emocional
            when (mood) {
                ToadMood.SLEEPING -> {
                    listOf(leftEyeCenter, rightEyeCenter).forEach { c ->
                        drawLine(
                            color = MemoColors.Black,
                            start = Offset(c.x - eyeRadius * 0.5f, c.y),
                            end = Offset(c.x + eyeRadius * 0.5f, c.y),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }
                }
                ToadMood.ANGRY -> {
                    drawCircle(color = MemoColors.RedPrimary, radius = w * 0.06f, center = leftEyeCenter)
                    drawCircle(color = MemoColors.RedPrimary, radius = w * 0.06f, center = rightEyeCenter)
                    // Cejas fruncidas
                    drawLine(
                        color = MemoColors.Black,
                        start = Offset(w * 0.20f, h * 0.16f),
                        end = Offset(w * 0.38f, h * 0.22f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = MemoColors.Black,
                        start = Offset(w * 0.80f, h * 0.16f),
                        end = Offset(w * 0.62f, h * 0.22f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
                ToadMood.CELEBRATING -> {
                    // Ojos en arco alegre
                    listOf(leftEyeCenter, rightEyeCenter).forEach { c ->
                        val arc = Path().apply {
                            moveTo(c.x - eyeRadius * 0.45f, c.y + eyeRadius * 0.1f)
                            quadraticTo(c.x, c.y - eyeRadius * 0.45f, c.x + eyeRadius * 0.45f, c.y + eyeRadius * 0.1f)
                        }
                        drawPath(arc, color = MemoColors.Black, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                    }
                }
                else -> {
                    val pupilOffsetY = if (mood == ToadMood.WORRIED) -w * 0.02f else 0f
                    drawCircle(
                        color = MemoColors.Black,
                        radius = w * 0.06f,
                        center = Offset(leftEyeCenter.x, leftEyeCenter.y + pupilOffsetY)
                    )
                    drawCircle(
                        color = MemoColors.Black,
                        radius = w * 0.06f,
                        center = Offset(rightEyeCenter.x, rightEyeCenter.y + pupilOffsetY)
                    )
                }
            }

            // Boca según estado
            val mouthPath = Path()
            when (mood) {
                ToadMood.HAPPY, ToadMood.CELEBRATING -> {
                    mouthPath.moveTo(w * 0.34f, h * 0.60f)
                    mouthPath.quadraticTo(w * 0.50f, h * 0.74f, w * 0.66f, h * 0.60f)
                }
                ToadMood.NEUTRAL -> {
                    mouthPath.moveTo(w * 0.36f, h * 0.64f)
                    mouthPath.lineTo(w * 0.64f, h * 0.64f)
                }
                ToadMood.WORRIED -> {
                    mouthPath.moveTo(w * 0.34f, h * 0.66f)
                    mouthPath.quadraticTo(w * 0.43f, h * 0.60f, w * 0.50f, h * 0.66f)
                    mouthPath.quadraticTo(w * 0.57f, h * 0.72f, w * 0.66f, h * 0.66f)
                }
                ToadMood.ANGRY -> {
                    mouthPath.moveTo(w * 0.34f, h * 0.70f)
                    mouthPath.quadraticTo(w * 0.50f, h * 0.56f, w * 0.66f, h * 0.70f)
                }
                ToadMood.SLEEPING -> {
                    drawCircle(
                        color = MemoColors.Black,
                        radius = w * 0.045f,
                        center = Offset(w * 0.50f, h * 0.66f),
                        style = Stroke(width = strokeW * 0.8f)
                    )
                }
            }
            if (mood != ToadMood.SLEEPING) {
                drawPath(
                    path = mouthPath,
                    color = MemoColors.Black,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
