package com.alfredang.mindfulnesspractice

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun PracticeScreen(settings: PracticeSettings, engine: PlayerEngine) {
    val context = LocalContext.current
    var scrubValue by remember { mutableDoubleStateOf(0.0) }
    var isScrubbing by remember { mutableStateOf(false) }
    if (!isScrubbing) scrubValue = engine.currentTime

    // Keep the engine in step with the settings (only what changed is applied).
    LaunchedEffect(settings.sessionId, settings.voiceId, settings.sessionLength, settings.musicEnabled,
        settings.musicOnly, settings.musicVolume, settings.musicChoiceKey, settings.importedMusic) {
        engine.configure(settings)
    }

    // Android 13+: ask once for notifications so the lock-screen Pause / Stop controls show.
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val prefs = remember { context.getSharedPreferences("practice", 0) }
    val start = {
        if (Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("askedNotif", false)) {
            prefs.edit().putBoolean("askedNotif", true).apply()
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        engine.start()
    }

    Box(Modifier.fillMaxSize()) {
        Crossfade(settings.backdrop, animationSpec = tween(800), label = "backdrop") { b ->
            BackdropView(b, Modifier.fillMaxSize())
        }
        Column(Modifier.fillMaxSize()) {
            TopBar(settings, engine)
            Header(settings)
            Spacer(Modifier.weight(1f))
            Controls(settings, engine, scrubValue, start,
                onScrub = { isScrubbing = true; scrubValue = it },
                onScrubDone = { isScrubbing = false; engine.seek(scrubValue) })
        }
    }
}

// MARK: - Top bar (session • length • backdrop • music only)

@Composable
private fun TopBar(settings: PracticeSettings, engine: PlayerEngine) {
    var sessionMenu by remember { mutableStateOf(false) }
    var lengthMenu by remember { mutableStateOf(false) }
    var backdropMenu by remember { mutableStateOf(false) }
    val session = settings.session

    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            GlassCircle(Icons.Filled.Layers, "Session: ${session.title}") { sessionMenu = true }
            DropdownMenu(sessionMenu, { sessionMenu = false }) {
                Catalog.sessions.forEach { s ->
                    DropdownMenuItem(
                        text = { Text("${s.title} · ${s.subtitle}") },
                        leadingIcon = { if (s.id == settings.sessionId) Icon(Icons.Filled.Check, null) },
                        onClick = { settings.selectSession(s.id); sessionMenu = false })
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clip(CircleShape).background(Theme.surface).border(1.dp, Theme.hairline, CircleShape)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val mode = session.lengthMode
            Box {
                Row(
                    Modifier.clip(CircleShape)
                        .clickable(enabled = mode is LengthMode.Flexible) { lengthMenu = true }
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                        .semantics { contentDescription = "Length ${(engine.sessionLength / 60).roundToInt()} minutes" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Filled.Timer, null, tint = if (mode is LengthMode.Flexible) Theme.ink else Theme.mutedInk,
                        modifier = Modifier.size(22.dp))
                    Text("${(engine.sessionLength / 60).roundToInt()} min", fontSize = 15.sp,
                        color = if (mode is LengthMode.Flexible) Theme.ink else Theme.mutedInk)
                }
                if (mode is LengthMode.Flexible) {
                    DropdownMenu(lengthMenu, { lengthMenu = false }) {
                        mode.options.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text("${(opt / 60).toInt()} min") },
                                leadingIcon = { if (opt == settings.sessionLength) Icon(Icons.Filled.Check, null) },
                                onClick = { settings.selectLength(opt); lengthMenu = false })
                        }
                    }
                }
            }
            Box {
                BarIcon(Icons.Filled.AutoAwesome, "Background animation", Theme.ink) { backdropMenu = true }
                DropdownMenu(backdropMenu, { backdropMenu = false }) {
                    Backdrop.entries.forEach { b ->
                        DropdownMenuItem(
                            text = { Text(b.title) },
                            leadingIcon = { Icon(b.icon, null) },
                            trailingIcon = { if (b == settings.backdrop) Icon(Icons.Filled.Check, null) },
                            onClick = { settings.selectBackdrop(b); backdropMenu = false })
                    }
                }
            }
            // Music only: silences the narration and plays just the soundtrack.
            BarIcon(Icons.Filled.MusicNote, "Music only", if (settings.musicOnly) Theme.accent else Theme.mutedInk,
                state = if (settings.musicOnly) "On, narration off" else "Off") {
                settings.setMusicOnlyMode(!settings.musicOnly)
            }
        }
    }
}

@Composable
private fun GlassCircle(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(Theme.surface).border(1.dp, Theme.hairline, CircleShape)
            .clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Theme.ink, modifier = Modifier.size(24.dp)) }
}

@Composable
private fun BarIcon(icon: ImageVector, label: String, tint: Color, state: String? = null, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp).clip(CircleShape).clickable(onClick = onClick).semantics {
            contentDescription = label
            if (state != null) stateDescription = state
        },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp)) }
}

// MARK: - Header

@Composable
private fun Header(settings: PracticeSettings) {
    val session = settings.session
    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(top = 8.dp, bottom = 12.dp)) {
        Text(session.title, color = Theme.ink, fontSize = 33.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(session.subtitle, color = Theme.mutedInk, fontSize = 15.sp)
        AnimatedVisibility(settings.musicOnly, enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.MusicNote, null, tint = Theme.accent, modifier = Modifier.size(15.dp))
                Text("Music only · narration off", color = Theme.accent, fontSize = 13.sp)
            }
        }
    }
}

// MARK: - Transport

@Composable
private fun Controls(
    settings: PracticeSettings,
    engine: PlayerEngine,
    scrubValue: Double,
    onStart: () -> Unit,
    onScrub: (Double) -> Unit,
    onScrubDone: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Theme.auraBottom.copy(alpha = 0.85f))))
            .padding(horizontal = 22.dp).padding(top = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (engine.audioMissing) Note("This voice isn’t available for this session yet.")
        val err = engine.musicError
        if ((settings.musicEnabled || settings.musicOnly) && err != null) Note(err)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(timeString(engine.currentTime), color = Theme.ink, fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp, modifier = Modifier.width(58.dp))
            Slider(
                value = scrubValue.toFloat(),
                onValueChange = { onScrub(it.toDouble()) },
                onValueChangeFinished = onScrubDone,
                valueRange = 0f..max(engine.sessionLength, 1.0).toFloat(),
                colors = SliderDefaults.colors(thumbColor = Theme.progress, activeTrackColor = Theme.progress,
                    inactiveTrackColor = Theme.progressTrack),
                modifier = Modifier.weight(1f),
            )
            Text("-" + timeString(max(engine.sessionLength - engine.currentTime, 0.0)), color = Theme.ink,
                fontWeight = FontWeight.SemiBold, fontSize = 17.sp, textAlign = TextAlign.End,
                modifier = Modifier.width(68.dp))
        }

        // Start turns into Stop once a session is running; Stop resets it to Start.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(44.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(engine.isSessionActive, label = "startStop",
                transitionSpec = { (scaleIn(initialScale = 0.85f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.85f) + fadeOut()) }) { active ->
                if (active) ControlButton("Stop", Icons.Filled.Stop, prominent = true) { engine.stop() }
                else ControlButton("Start", Icons.Filled.PlayArrow, prominent = true, enabled = !engine.audioMissing) { onStart() }
            }
            val showPause = engine.isPlaying || !engine.isSessionActive
            ControlButton(if (showPause) "Pause" else "Resume", if (showPause) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                enabled = engine.isSessionActive, dimmed = !engine.isSessionActive) { engine.togglePause() }
        }
    }
}

@Composable
private fun Note(text: String) =
    Text(text, color = Theme.mutedInk, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

@Composable
private fun ControlButton(
    title: String, icon: ImageVector, prominent: Boolean = false, enabled: Boolean = true,
    dimmed: Boolean = false, onClick: () -> Unit,
) {
    val d = if (prominent) 72.dp else 62.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.widthIn(min = 76.dp).alpha(if (dimmed) 0.4f else 1f)
            .clip(RoundedCornerShape(16.dp)).clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = title },
    ) {
        Box(
            Modifier.size(d).clip(CircleShape).background(if (prominent) Theme.surfaceStrong else Theme.surface)
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Theme.control, modifier = Modifier.size(if (prominent) 34.dp else 28.dp)) }
        Text(title, color = Theme.mutedInk, fontSize = 15.sp)
    }
}

private fun timeString(seconds: Double): String {
    val total = max(seconds.toInt(), 0)
    return "${total / 60}:" + (total % 60).toString().padStart(2, '0')
}
