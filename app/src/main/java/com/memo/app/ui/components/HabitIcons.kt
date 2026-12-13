package com.memo.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

/** Catálogo de iconos Material disponibles para las rachas (sin emojis). */
data class HabitIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object HabitIcons {
    val options = listOf(
        HabitIconOption("check", "General", Icons.Rounded.CheckCircle),
        HabitIconOption("fitness", "Gimnasio", Icons.Rounded.FitnessCenter),
        HabitIconOption("run", "Correr", Icons.Rounded.DirectionsRun),
        HabitIconOption("language", "Idiomas", Icons.Rounded.Translate),
        HabitIconOption("book", "Lectura", Icons.Rounded.AutoStories),
        HabitIconOption("water", "Agua", Icons.Rounded.WaterDrop),
        HabitIconOption("code", "Código", Icons.Rounded.Code),
        HabitIconOption("mind", "Calma", Icons.Rounded.SelfImprovement),
        HabitIconOption("sleep", "Descanso", Icons.Rounded.Bedtime),
        HabitIconOption("music", "Música", Icons.Rounded.MusicNote)
    )

    fun resolve(key: String): ImageVector =
        options.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.CheckCircle
}
