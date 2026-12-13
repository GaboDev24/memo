package com.memo.app.ui.theme

import androidx.compose.ui.graphics.Color

/** Tokens de color únicos de Memo: paleta estricta rojo, negro y blanco. */
object MemoColors {
    val RedPrimary = Color(0xFFE11D2E)     // Rojo principal de acción, pendiente y llama encendida
    val RedDark = Color(0xFF8C0D18)        // Rojo oscuro para énfasis y estados secundarios
    val RedSoft = Color(0xFF2B0B0E)        // Superficie sutil roja sobre fondo oscuro
    val Black = Color(0xFF000000)          // Negro puro de fondo principal
    val SurfaceDark = Color(0xFF0E0E10)    // Superficie elevada oscura
    val Charcoal = Color(0xFF1A1A1E)       // Gris carbón para tarjetas, bordes y llama apagada
    val CharcoalLight = Color(0xFF2E2E35)  // Gris carbón claro para divisores y contornos
    val MutedText = Color(0xFFB3B3BC)      // Texto secundario accesible sobre negro (contraste > 7:1)
    val White = Color(0xFFFFFFFF)          // Blanco puro para texto principal y núcleo de la llama
    val OffWhite = Color(0xFFF4F4F6)       // Blanco roto para tema claro opcional o superficies claras
}
