package com.alfredang.mindfulnesspractice

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Settings tab: narration voice, background animation, and background music. */
@Composable
fun SettingsScreen(settings: PracticeSettings) {
    var hint by remember { mutableStateOf<String?>(null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) hint = settings.importMusic(uris)
    }
    LaunchedEffect(Unit) { settings.refreshImportedMusic() }

    Column(
        Modifier.fillMaxSize().background(Theme.background).verticalScroll(rememberScrollState())
            .statusBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Settings", color = Theme.ink, fontSize = 34.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))

        Section("Voice") {
            Catalog.voices.forEachIndexed { i, v ->
                if (i > 0) Divider()
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.RadioButton) { settings.selectVoice(v.id) }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(v.id == settings.voiceId, onClick = { settings.selectVoice(v.id) },
                        colors = RadioButtonDefaults.colors(selectedColor = Theme.accent, unselectedColor = Theme.mutedInk))
                    Text(v.label, color = Theme.ink, fontSize = 16.sp)
                }
            }
        }

        Section("Background animation") {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Backdrop.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { b ->
                            val selected = b == settings.backdrop
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .clickable { settings.selectBackdrop(b) }.semantics { this.selected = selected },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                BackdropView(b, Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(12.dp))
                                    .border(if (selected) 2.5.dp else 1.dp,
                                        if (selected) Theme.accent else Theme.hairline, RoundedCornerShape(12.dp)))
                                Text(b.title, fontSize = 12.sp, maxLines = 1,
                                    color = if (selected) Theme.ink else Theme.mutedInk)
                            }
                        }
                    }
                }
            }
        }

        Section("Background music") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Play background music", color = Theme.ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Switch(settings.musicEnabled, { settings.setMusicOn(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Theme.accent))
            }
            Divider()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeMute, null, tint = Theme.mutedInk)
                    Slider(settings.musicVolume.toFloat(), { settings.setVolume(it.toDouble()) },
                        colors = SliderDefaults.colors(thumbColor = Theme.accent, activeTrackColor = Theme.accent,
                            inactiveTrackColor = Theme.progressTrack),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = Theme.mutedInk)
                }
                Text("Volume ${(settings.musicVolume * 100).toInt()}%", color = Theme.mutedInk, fontSize = 12.sp)
            }
        }

        Section("Soundtrack") {
            val active = settings.activeMusicChoice
            Catalog.bundledTracks.forEachIndexed { i, t ->
                if (i > 0) Divider()
                TrackRow(t.title, "Included", Icons.Filled.MusicNote, active == MusicChoice.Bundled(t.id)) {
                    hint = null; settings.selectMusic(MusicChoice.Bundled(t.id))
                }
            }
            settings.importedMusic.forEach { name ->
                Divider()
                TrackRow(ImportedMusic.title(name), "Your file", Icons.Filled.GraphicEq,
                    active == MusicChoice.Imported(name), onDelete = { settings.deleteImportedMusic(name) }) {
                    hint = null; settings.selectMusic(MusicChoice.Imported(name))
                }
            }
        }

        Section(null) {
            Row(
                Modifier.fillMaxWidth().clickable { importer.launch(arrayOf("audio/*", "application/ogg")) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Filled.FileDownload, null, tint = Theme.accent)
                Text("Import MP3 or audio file", color = Theme.accent, fontSize = 16.sp)
            }
        }
        Text(
            hint ?: "Import MP3, M4A, WAV, OGG or FLAC files from this phone or from Google Drive, Dropbox " +
                "and other apps in the file picker. Imported tracks are copied into the app; tap the bin to remove one.",
            color = Theme.mutedInk, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp),
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Section(title: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (title != null) Text(title.uppercase(), color = Theme.mutedInk, fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, top = 8.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Theme.card)
                .border(1.dp, Theme.hairline, RoundedCornerShape(16.dp)),
            content = content,
        )
    }
}

@Composable
private fun Divider() = HorizontalDivider(color = Theme.hairline, modifier = Modifier.padding(start = 16.dp))

@Composable
private fun TrackRow(title: String, detail: String, icon: ImageVector, selected: Boolean,
                     onDelete: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).semantics { this.selected = selected }
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = Theme.accent, modifier = Modifier.width(24.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Theme.ink, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = Theme.mutedInk, fontSize = 12.sp)
        }
        if (selected) Icon(Icons.Filled.Check, "Selected", tint = Theme.accent)
        if (onDelete != null) IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, "Remove $title", tint = Theme.mutedInk)
        } else Box(Modifier.size(8.dp))
    }
}
