package com.alfredang.mindfulnesspractice

import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** The animated backgrounds behind the practice screen (mirrors iOS `Backdrop`). */
enum class Backdrop(val id: String, val title: String, val icon: ImageVector) {
    Aurora("aurora", "Aurora", Icons.Filled.Air),
    BreathingOrb("breathingOrb", "Breathing Orb", Icons.Filled.RadioButtonChecked),
    Ripples("ripples", "Ripples", Icons.Filled.WaterDrop),
    StarryNight("starryNight", "Starry Night", Icons.Filled.Brightness3),
    OceanWaves("oceanWaves", "Ocean Waves", Icons.Filled.Waves),
    Fireflies("fireflies", "Fireflies", Icons.Filled.AutoAwesome);

    companion object {
        fun from(id: String) = entries.firstOrNull { it.id == id } ?: Aurora
    }
}

/** Renders a backdrop. Every style scales with its size, so it works full-screen and as a thumbnail. */
@Composable
fun BackdropView(style: Backdrop, modifier: Modifier = Modifier) {
    val clock = rememberClock()
    Canvas(modifier) {
        val t = clock.value
        when (style) {
            Backdrop.Aurora -> drawAurora(t)
            Backdrop.BreathingOrb -> drawBreathingOrb(t)
            Backdrop.Ripples -> drawRipples(t)
            Backdrop.StarryNight -> drawStarryNight(t)
            Backdrop.OceanWaves -> drawOcean(t)
            Backdrop.Fireflies -> drawFireflies(t)
        }
    }
}

/** Wall-clock seconds (mod one day), updated ~30×/s — cheap, smooth and stateless. */
@Composable
private fun rememberClock(): State<Double> {
    val t = remember { mutableDoubleStateOf(now()) }
    LaunchedEffect(Unit) {
        while (true) { t.doubleValue = now(); delay(33) }
    }
    return t
}

private fun now() = (System.currentTimeMillis() % 86_400_000L) / 1000.0

// MARK: - Shared helpers

/** Deterministic pseudo-random value in 0..<1 for (index, salt) — layouts never jump. */
private fun rand(i: Int, salt: Int = 0): Double {
    var z = (i.toLong() * 7_919L + salt.toLong() * 104_729L).toULong() + 0x9E3779B97F4A7C15uL
    z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9uL
    z = (z xor (z shr 27)) * 0x94D049BB133111EBuL
    z = z xor (z shr 31)
    return (z shr 11).toDouble() / (1uL shl 53).toDouble()
}

private fun ease(x: Double) = (1 - cos(PI * x.coerceIn(0.0, 1.0))) / 2

private fun DrawScope.fillGradient(top: Color, bottom: Color) =
    drawRect(Brush.verticalGradient(listOf(top, bottom)))

private fun DrawScope.glow(c: Offset, r: Float, color: Color, alpha: Double) {
    if (r <= 0.5f || alpha <= 0.001) return
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha.toFloat().coerceAtMost(1f)),
        color.copy(alpha = 0f)), c, r), r, c)
}

private fun Color.a(alpha: Double) = copy(alpha = alpha.toFloat().coerceIn(0f, 1f))

// MARK: - Aurora — drifting colour fields with soft motes rising like incense smoke

private class Blob(val color: Color, val size: Float, val from: Offset, val to: Offset, val opacity: Float)

private val blobs = listOf(
    Blob(Theme.glow, 1.15f, Offset(-0.25f, -0.20f), Offset(0.20f, 0.10f), 0.30f),
    Blob(Theme.accent, 0.95f, Offset(0.30f, 0.30f), Offset(-0.15f, -0.10f), 0.24f),
    Blob(Theme.header, 1.30f, Offset(0.10f, 0.40f), Offset(-0.20f, 0.05f), 0.40f),
)

private fun DrawScope.drawAurora(t: Double) {
    fillGradient(Theme.auraTop, Theme.auraBottom)
    val m = max(min(size.width, size.height), 1f)
    val cx = size.width / 2; val cy = size.height / 2
    // 14 s ease-in-out, ping-pong — like the iOS repeatForever(autoreverses:) animation.
    val cyc = (t % 28.0) / 14.0
    val p = ease(if (cyc <= 1) cyc else 2 - cyc).toFloat()
    val scale = 0.94f + (1.08f - 0.94f) * p
    for (b in blobs) {
        val pos = Offset(cx + m * (b.from.x + (b.to.x - b.from.x) * p), cy + m * (b.from.y + (b.to.y - b.from.y) * p))
        val r = m * b.size / 2 * scale * 1.35f    // soft radial edge stands in for the iOS blur
        drawCircle(Brush.radialGradient(
            0f to b.color.copy(alpha = b.opacity), 0.45f to b.color.copy(alpha = b.opacity * 0.6f),
            1f to b.color.copy(alpha = 0f), center = pos, radius = r), r, pos)
    }
    // Motes drifting upward and fading.
    for (i in 0 until 14) {
        val r1 = ((i.toLong() * 2654435761L) % 1000) / 1000.0
        val r2 = ((i * 40503) % 997) / 997.0
        val dur = 11.0 + r2 * 9.0
        val local = ((t + r1 * dur) % dur) / dur
        val e = ease(local)
        val y = (size.height + 20) + (-20 - (size.height + 20)) * e
        val x = r1 * size.width
        val d = (3 + (i % 4) * 2) * (m / 390f).coerceAtLeast(0.4f)
        val c = Offset(x.toFloat(), y.toFloat())
        glow(c, d * 1.6f, Theme.glow, 0.5 * 0.6 * (1 - e))
    }
    // Gentle vignette.
    drawRect(Brush.radialGradient(0.4f to Color.Transparent, 1f to Theme.auraBottom.copy(alpha = 0.55f),
        center = Offset(cx, cy), radius = m * 0.75f))
}

// MARK: - Breathing Orb — swells for 4 s, settles for 6 s

private fun DrawScope.drawBreathingOrb(t: Double) {
    fillGradient(Theme.orbTop, Theme.orbBottom)
    val m = min(size.width, size.height)
    val c = Offset(size.width / 2, size.height * 0.46f)
    val p = t % 10
    val breath = if (p < 4) ease(p / 4) else 1 - ease((p - 4) / 6)
    val r = (m * (0.17 + 0.11 * breath)).toFloat()
    glow(c, r * 2.6f, Theme.glow, 0.10 + 0.06 * breath)
    glow(c, r * 1.7f, Theme.glow, 0.20 + 0.10 * breath)
    drawCircle(Brush.radialGradient(listOf(Theme.orbCore.a(0.75), Theme.glow.a(0.30)),
        Offset(c.x - r * 0.25f, c.y - r * 0.3f), r * 1.2f), r, c)
    val ring = (r * (1.12 + 0.05 * breath)).toFloat()
    drawCircle(Color.White.a(0.10 + 0.10 * breath), ring, c, style = Stroke(max(m / 390f, 0.5f)))
}

// MARK: - Ripples — rings spreading across a still pond, seen at a low angle

private fun DrawScope.drawRipples(t: Double) {
    fillGradient(Theme.pondTop, Theme.pondBottom)
    val m = max(size.width, size.height)
    val c = Offset(size.width / 2, size.height * 0.52f)
    glow(c, m * 0.45f, Theme.ripple, 0.08)
    val period = 3.4; val life = 15.0
    val newest = floor(t / period)
    for (j in 0..(life / period).toInt()) {
        val age = t - (newest - j) * period
        val p = age / life
        if (p < 0 || p >= 1) continue
        val r = (m * (0.02 + 0.62 * p)).toFloat()
        val alpha = (1 - p).pow(1.6) * 0.5 * min(1.0, age / 0.8)
        drawOval(Theme.ripple.a(alpha), Offset(c.x - r, c.y - r * 0.38f), Size(2 * r, 2 * r * 0.38f),
            style = Stroke(max(m / 390f, 0.4f) * (0.8f + 1.6f * (1 - p).toFloat())))
    }
    val since = t - newest * period
    glow(c, m * 0.03f, Color.White, max(0.0, 0.5 - since * 0.4))
}

// MARK: - Starry Night — twinkling stars wheeling slowly over a violet horizon

private fun DrawScope.drawStarryNight(t: Double) {
    fillGradient(Theme.nightTop, Theme.nightBottom)
    val w = size.width.toDouble(); val h = size.height.toDouble()
    val k = max(min(size.width, size.height) / 390f, 0.3f)
    glow(Offset(size.width / 2, size.height * 1.05f), max(size.width, size.height) * 0.6f, Theme.horizon, 0.35)
    // The sky turns about a pole below the screen; stars fill only the ring that can pass over it.
    val poleX = w * 0.5; val poleY = h * 1.4
    val inner = h * 0.35
    val outer = hypot(w * 0.5, h * 1.4) + 8
    val spin = t * 0.004
    for (i in 0 until 1_400) {
        val radius = sqrt(inner * inner + rand(i, 1) * (outer * outer - inner * inner))
        val angle = rand(i, 2) * 2 * PI + spin
        val x = poleX + radius * cos(angle)
        val y = poleY + radius * sin(angle)
        if (x < -4 || x > w + 4 || y < -4 || y > h + 4) continue
        val bright = rand(i, 3) > 0.9
        val twinkle = 0.55 + 0.45 * sin(t * (0.6 + rand(i, 4) * 1.6) + rand(i, 5) * 6.28)
        val d = ((if (bright) 2.4 else 0.8 + rand(i, 6) * 1.2) * k).toFloat()
        val p = Offset(x.toFloat(), y.toFloat())
        if (bright) glow(p, d * 4, Theme.star, 0.25 * twinkle)
        drawCircle(Theme.star.a(0.35 + 0.6 * twinkle), d / 2, p)
    }
    // A rare, faint shooting star (about every 25 s, for 1.4 s).
    val cycle = 25.0; val n = floor(t / cycle); val local = t - n * cycle
    if (local < 1.4) {
        val seed = (n % 10_000).toInt()
        val sx = w * (0.2 + 0.6 * rand(seed, 7)); val sy = h * (0.05 + 0.25 * rand(seed, 8))
        val len = w * 0.35
        val head = Offset((sx - len * local / 1.4).toFloat(), (sy + len * 0.45 * local / 1.4).toFloat())
        val tail = Offset(head.x + 60 * k, head.y - 27 * k)
        val fade = sin(PI * local / 1.4)
        drawLine(Brush.linearGradient(listOf(Theme.star.a(0.0), Theme.star.a(0.7 * fade)), tail, head),
            tail, head, strokeWidth = 1.2f * k)
    }
}

// MARK: - Ocean Waves — layered swells rolling under a low moon

private fun DrawScope.drawOcean(t: Double) {
    fillGradient(Theme.duskTop, Theme.duskBottom)
    val m = min(size.width, size.height)
    val moon = Offset(size.width * 0.5f, size.height * 0.30f)
    glow(moon, m * 0.55f, Theme.moonGlow, 0.16)
    glow(moon, m * 0.07f, Theme.moonGlow, 0.55)
    val swell = sin(t * 2 * PI / 10)
    Theme.waves.forEachIndexed { i, color ->
        val layer = i.toDouble()
        val baseY = size.height * (0.50 + 0.085 * layer) + m * 0.012 * swell
        val amp = m * (0.014 + 0.007 * layer)
        val wavelength = size.width * (1.25 - 0.12 * layer)
        val speed = 0.22 + 0.07 * layer
        val phase = rand(i, 9) * 6.28
        val path = Path().apply {
            moveTo(0f, size.height)
            var x = 0f
            while (x <= size.width + 4) {
                val u = x / wavelength * 2 * PI
                val y = baseY + amp * sin(u + t * speed + phase) + amp * 0.45 * sin(u * 1.9 - t * speed * 0.7 + phase)
                lineTo(x, y.toFloat())
                x += 4f
            }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(path, color.copy(alpha = 0.92f))
    }
}

// MARK: - Fireflies — warm points of light drifting and blinking in a dark wood

private fun DrawScope.drawFireflies(t: Double) {
    fillGradient(Theme.forestTop, Theme.forestBottom)
    val w = size.width; val h = size.height
    val k = max(min(w, h) / 390f, 0.3f)
    glow(Offset(w / 2, h * 0.75f), max(w, h) * 0.5f, Theme.glow, 0.07)
    for (i in 0 until 26) {
        val cx = w * (0.08 + 0.84 * rand(i, 11)); val cy = h * (0.15 + 0.75 * rand(i, 12))
        val f1 = 0.05 + 0.08 * rand(i, 13); val f2 = 0.11 + 0.10 * rand(i, 14)
        val x = cx + w * 0.10 * sin(t * f1 + rand(i, 15) * 6.28) + w * 0.04 * sin(t * f2 * 1.3)
        val y = cy + h * 0.06 * cos(t * f2 + rand(i, 16) * 6.28) + h * 0.03 * sin(t * f1 * 1.7)
        val blink = max(0.0, sin(t * (0.35 + 0.4 * rand(i, 17)) + rand(i, 18) * 6.28)).pow(2)
        val p = Offset(x.toFloat(), y.toFloat())
        glow(p, (16 * k * (0.6 + 0.4 * blink)).toFloat(), Theme.firefly, 0.10 + 0.40 * blink)
        drawCircle(Theme.firefly.a(0.25 + 0.75 * blink), 1.1f * k, p)
    }
}
