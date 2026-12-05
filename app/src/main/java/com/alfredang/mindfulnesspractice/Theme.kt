package com.alfredang.mindfulnesspractice

import androidx.compose.ui.graphics.Color

private fun rgb(r: Double, g: Double, b: Double) = Color(r.toFloat(), g.toFloat(), b.toFloat())

/** Zen palette — soft sage, moss & warm stone. Mirrors the iOS app's Theme.swift. */
object Theme {
    // Core surfaces
    val background = rgb(0.07, 0.12, 0.10)
    val header = rgb(0.30, 0.42, 0.34)
    val surface = Color.White.copy(alpha = 0.10f)
    val surfaceStrong = Color.White.copy(alpha = 0.17f)
    val card = Color.White.copy(alpha = 0.06f)
    val hairline = Color.White.copy(alpha = 0.12f)

    // Text
    val ink = Color.White
    val mutedInk = Color.White.copy(alpha = 0.70f)

    // Controls & accents
    val control = Color.White
    val accent = rgb(0.66, 0.78, 0.55)
    val progress = rgb(0.80, 0.84, 0.66)
    val progressTrack = Color.White.copy(alpha = 0.14f)

    // Aurora backdrop
    val auraTop = rgb(0.12, 0.20, 0.16)
    val auraBottom = rgb(0.05, 0.09, 0.08)
    val glow = rgb(0.55, 0.72, 0.50)

    // Background-animation palettes (see Backdrops.kt)
    val orbTop = rgb(0.09, 0.16, 0.17)
    val orbBottom = rgb(0.03, 0.07, 0.08)
    val orbCore = rgb(0.86, 0.93, 0.80)
    val pondTop = rgb(0.05, 0.13, 0.16)
    val pondBottom = rgb(0.02, 0.06, 0.08)
    val ripple = rgb(0.72, 0.88, 0.86)
    val nightTop = rgb(0.02, 0.03, 0.09)
    val nightBottom = rgb(0.08, 0.09, 0.20)
    val horizon = rgb(0.36, 0.30, 0.52)
    val star = rgb(0.96, 0.95, 0.88)
    val duskTop = rgb(0.10, 0.13, 0.24)
    val duskBottom = rgb(0.05, 0.15, 0.20)
    val moonGlow = rgb(0.98, 0.88, 0.72)
    val waves = listOf(                                   // back -> front
        rgb(0.20, 0.33, 0.42), rgb(0.14, 0.29, 0.36), rgb(0.09, 0.24, 0.30),
        rgb(0.06, 0.18, 0.23), rgb(0.03, 0.12, 0.16),
    )
    val forestTop = rgb(0.04, 0.09, 0.07)
    val forestBottom = rgb(0.01, 0.03, 0.03)
    val firefly = rgb(0.88, 0.96, 0.55)
}
