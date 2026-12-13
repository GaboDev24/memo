package com.memo.app.ui.components

import android.content.Context
import android.provider.Settings

/** Respeta la preferencia del sistema de reducir animaciones. */
fun isReduceMotionEnabled(context: Context): Boolean {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1.0f
    )
    return scale == 0f
}
