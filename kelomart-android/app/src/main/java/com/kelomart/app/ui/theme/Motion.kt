package com.kelomart.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

val LocalReducedMotion = compositionLocalOf { false }

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        } catch (_: Exception) {
            1f
        }
        scale == 0f
    }
}

object KeloMotion {
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    object Dur {
        const val Micro = 150
        const val Standard = 250
        const val Screen = 400
        const val Hero = 600
        const val StaggerStep = 40
        const val StaggerMax = 8
    }

    fun <T> softSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.85f,
        stiffness = 380f
    )

    fun <T> bouncySpring(): SpringSpec<T> = spring(
        dampingRatio = 0.6f,
        stiffness = 500f
    )

    fun <T> screenTween(durationMillis: Int = Dur.Screen): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        easing = EmphasizedEasing
    )
}
