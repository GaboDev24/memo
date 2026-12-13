package com.memo.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Efecto táctil de rebote suave al presionar un botón o tarjeta,
 * respetando la preferencia de reducir animaciones.
 */
fun Modifier.pressBounce(
    interactionSource: InteractionSource,
    reduceMotion: Boolean,
    pressedScale: Float = 0.95f
): Modifier = composed {
    if (reduceMotion) return@composed this
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressBounce"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
