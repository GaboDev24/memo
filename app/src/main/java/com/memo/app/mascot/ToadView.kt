package com.memo.app.mascot

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.memo.app.R

/**
 * Personaje principal de Memo: el sapo.
 * Muestra la imagen correspondiente a cada uno de los 6 estados emocionales,
 * con animación de rebote en estados felices/celebración (respetando reducir animaciones).
 */
@Composable
fun ToadView(
    mood: ToadMood,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp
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

    val (drawableRes, description) = when (mood) {
        ToadMood.HAPPY -> R.drawable.toad_happy to "Memo contento"
        ToadMood.NEUTRAL -> R.drawable.toad_neutral to "Memo atento"
        ToadMood.WORRIED -> R.drawable.toad_worried to "Memo insistente"
        ToadMood.ANGRY -> R.drawable.toad_angry to "Memo enojado"
        ToadMood.SLEEPING -> R.drawable.toad_sleeping to "Memo dormido"
        ToadMood.CELEBRATING -> R.drawable.toad_celebrating to "Memo celebrando hito"
    }

    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = description,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = 2f - bounceScale
            }
    )
}
