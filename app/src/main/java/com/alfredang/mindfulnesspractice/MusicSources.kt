package com.alfredang.mindfulnesspractice

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/** Which soundtrack is selected. Persisted as [key]: "bundled:<id>" or "file:<name>". */
sealed interface MusicChoice {
    data class Bundled(val id: String) : MusicChoice
    data class Imported(val name: String) : MusicChoice

    val key: String
        get() = when (this) {
            is Bundled -> "bundled:$id"
            is Imported -> "file:$name"
        }

    companion object {
        val default: MusicChoice get() = Bundled(Catalog.bundledTracks[0].id)

        fun fromKey(key: String?): MusicChoice? = when {
            key == null -> null
            key.startsWith("bundled:") -> Bundled(key.removePrefix("bundled:"))
            key.startsWith("file:") -> Imported(key.removePrefix("file:"))
            else -> null
        }
    }
}

/** A selection resolved to something playable: a raw resource or a file. */
data class ResolvedMusic(val key: String, val title: String, val rawRes: Int? = null, val file: File? = null)

/**
 * The user's own audio files. Picked with the system file picker (local storage, Google Drive,
 * Dropbox… anything the picker offers), then COPIED into app storage so the track keeps working
 * even when the source permission or cloud file goes away. Mirrors iOS `ImportedMusic`.
 */
object ImportedMusic {
    private val audioExtensions = setOf("mp3", "m4a", "aac", "wav", "ogg", "oga", "flac", "opus", "3gp", "amr")

    fun folder(context: Context) = File(context.filesDir, "music").apply { mkdirs() }

    fun list(context: Context): List<String> =
        folder(context).listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in audioExtensions }
            ?.sortedBy { it.name.lowercase() }
            ?.map { it.name } ?: emptyList()

    fun file(context: Context, name: String) = File(folder(context), name)

    fun title(name: String) = name.substringBeforeLast('.')

    fun delete(context: Context, name: String) { file(context, name).delete() }

    /** Copy [uri] into app storage; returns the stored name, or throws with a friendly message. */
    fun import(context: Context, uri: Uri): String {
        val display = displayName(context, uri) ?: "Imported track.mp3"
        val base = display.substringBeforeLast('.').ifBlank { "Imported track" }
        var ext = display.substringAfterLast('.', "").lowercase()
        if (ext !in audioExtensions) ext = "mp3"
        val dest = uniqueDestination(context, base, ext)
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Couldn’t read “$display”." }
            dest.outputStream().use { input.copyTo(it) }
        }
        // Make sure Android can actually play it before we offer it.
        val ok = runCatching {
            MediaPlayer().apply { setDataSource(dest.absolutePath); prepare(); release() }
        }.isSuccess
        if (!ok) {
            dest.delete()
            throw IllegalArgumentException("“$display” isn’t an audio file this phone can play.")
        }
        return dest.name
    }

    private fun uniqueDestination(context: Context, base: String, ext: String): File {
        val safe = base.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80)
        var f = File(folder(context), "$safe.$ext")
        var n = 2
        while (f.exists()) f = File(folder(context), "$safe $n.$ext").also { n++ }
        return f
    }

    private fun displayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
