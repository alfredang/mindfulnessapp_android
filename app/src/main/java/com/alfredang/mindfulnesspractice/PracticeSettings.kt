package com.alfredang.mindfulnesspractice

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/**
 * User choices that persist across launches (session, voice, length, backdrop, background music,
 * music-only). Compose state backed by SharedPreferences — mirrors iOS `PracticeSettings`.
 * One instance per process ([get]).
 */
class PracticeSettings private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("practice", Context.MODE_PRIVATE)

    var sessionId by mutableStateOf(prefs.getString("session", null) ?: Catalog.sessions[0].id)
        private set
    var voiceId by mutableStateOf(prefs.getString("voice", null) ?: Catalog.voices[0].id)
        private set
    var sessionLength by mutableDoubleStateOf(prefs.getFloat("length", 600f).toDouble())
        private set
    var backdropId by mutableStateOf(prefs.getString("backdrop", null) ?: Backdrop.Aurora.id)
        private set
    /** Background music under the narration — on by default (the app ships its own soundtracks). */
    var musicEnabled by mutableStateOf(prefs.getBoolean("musicOn", true))
        private set
    /** "Music only": the narration is silenced and the soundtrack plays on its own. */
    var musicOnly by mutableStateOf(prefs.getBoolean("musicOnly", false))
        private set
    var musicVolume by mutableDoubleStateOf(prefs.getFloat("musicVolume", 0.5f).toDouble())
        private set
    var musicChoiceKey by mutableStateOf(prefs.getString("musicChoice", null) ?: MusicChoice.default.key)
        private set
    var importedMusic by mutableStateOf(ImportedMusic.list(context))
        private set

    val session get() = Catalog.session(sessionId)
    val voice get() = Catalog.voice(voiceId)
    val backdrop get() = Backdrop.from(backdropId)

    fun selectSession(id: String) { sessionId = id; prefs.edit { putString("session", id) } }
    fun selectVoice(id: String) { voiceId = id; prefs.edit { putString("voice", id) } }
    fun selectLength(seconds: Double) { sessionLength = seconds; prefs.edit { putFloat("length", seconds.toFloat()) } }
    fun selectBackdrop(b: Backdrop) { backdropId = b.id; prefs.edit { putString("backdrop", b.id) } }
    fun setMusicOn(on: Boolean) { musicEnabled = on; prefs.edit { putBoolean("musicOn", on) } }
    fun setMusicOnlyMode(on: Boolean) { musicOnly = on; prefs.edit { putBoolean("musicOnly", on) } }
    fun setVolume(v: Double) { musicVolume = v; prefs.edit { putFloat("musicVolume", v.toFloat()) } }

    /** The selection that will actually play — falls back to the default track if it's gone. */
    val activeMusicChoice: MusicChoice
        get() = when (val c = MusicChoice.fromKey(musicChoiceKey)) {
            is MusicChoice.Bundled -> if (Catalog.bundledTracks.any { it.id == c.id }) c else MusicChoice.default
            is MusicChoice.Imported -> if (c.name in importedMusic) c else MusicChoice.default
            null -> MusicChoice.default
        }

    fun resolvedMusic(): ResolvedMusic = when (val c = activeMusicChoice) {
        is MusicChoice.Bundled -> {
            val t = Catalog.bundledTracks.firstOrNull { it.id == c.id } ?: Catalog.bundledTracks[0]
            ResolvedMusic(c.key, t.title, rawRes = t.rawRes)
        }
        is MusicChoice.Imported -> ResolvedMusic(c.key, ImportedMusic.title(c.name),
            file = ImportedMusic.file(context, c.name))
    }

    fun selectMusic(choice: MusicChoice) {
        musicChoiceKey = choice.key
        prefs.edit { putString("musicChoice", choice.key) }
        setMusicOn(true)
    }

    /** Import picked files; selects the last one that worked. Returns an error message or null. */
    fun importMusic(uris: List<android.net.Uri>): String? {
        val failures = mutableListOf<String>()
        var last: String? = null
        for (uri in uris) {
            runCatching { ImportedMusic.import(context, uri) }
                .onSuccess { last = it }
                .onFailure { failures += (it.message ?: "Couldn’t import that file.") }
        }
        refreshImportedMusic()
        last?.let { selectMusic(MusicChoice.Imported(it)) }
        return failures.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    fun deleteImportedMusic(name: String) {
        ImportedMusic.delete(context, name)
        refreshImportedMusic()
        if (musicChoiceKey == MusicChoice.Imported(name).key) {
            musicChoiceKey = MusicChoice.default.key
            prefs.edit { putString("musicChoice", musicChoiceKey) }
        }
    }

    fun refreshImportedMusic() {
        val list = ImportedMusic.list(context)
        if (list != importedMusic) importedMusic = list
    }

    companion object {
        @Volatile private var instance: PracticeSettings? = null
        fun get(context: Context): PracticeSettings =
            instance ?: synchronized(this) {
                instance ?: PracticeSettings(context.applicationContext).also { instance = it }
            }
    }
}
