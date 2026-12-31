package com.ember.streaks.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

object EmberMotion {
    val TactileSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.68f,
        stiffness = 480f
    )

    val CardTiltSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = 380f
    )

    val FlipSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.74f,
        stiffness = 260f
    )

    val EntranceSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.82f,
        stiffness = 240f
    )

    val GentleSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.86f,
        stiffness = 180f
    )

    val CrispEase: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}
