package com.alfredang.mindfulnesspractice

/** How a session's total length is determined (mirrors iOS `SessionLengthMode`). */
sealed interface LengthMode {
    /** User picks from [options] (seconds); a silence between intro and outro clips scales
     *  so the closing wake-up always lands exactly at the chosen length. */
    data class Flexible(val options: List<Double>) : LengthMode
    /** Length is fixed by the recording itself (one pre-paced clip). */
    data object Fixed : LengthMode
}

data class MeditationSession(
    val id: String,
    val title: String,
    val subtitle: String,
    val lengthMode: LengthMode,
) {
    val isSegmented get() = lengthMode is LengthMode.Flexible
    fun introResource(voice: Voice) = if (isSegmented) "${id}_${voice.key}_intro" else "${id}_${voice.key}"
    fun outroResource(voice: Voice) = if (isSegmented) "${id}_${voice.key}_outro" else null
}

/** A narration voice; [id] matches the iOS ids (en-f…), [key] the raw-resource suffix. */
data class Voice(val id: String, val label: String) {
    val key get() = id.replace('-', '_')
}

data class BundledTrack(val id: String, val title: String, val rawRes: Int)

object Catalog {
    val sessions = listOf(
        MeditationSession("original", "Mindfulness Practice", "Breathe with the light",
            LengthMode.Flexible(listOf(5 * 60.0, 10 * 60.0, 15 * 60.0, 20 * 60.0))),
        MeditationSession("awareness10", "Awareness of Breath", "Ten-minute guided practice", LengthMode.Fixed),
        MeditationSession("awareness5", "Awareness of Breath", "Five-minute guided practice", LengthMode.Fixed),
        MeditationSession("sitting10", "Just Sitting", "Ten-minute open-awareness practice", LengthMode.Fixed),
    )

    val voices = listOf(
        Voice("en-f", "English · Female"),
        Voice("en-m", "English · Male"),
        Voice("zh-f", "中文 · 女声"),
        Voice("zh-m", "中文 · 男声"),
    )

    /** Soundtracks shipped in the app; the first is the default background music. */
    val bundledTracks = listOf(
        BundledTrack("stillness-in-the-breath", "Stillness in the Breath", R.raw.stillness_in_the_breath),
        BundledTrack("breath-between-bowls", "Breath Between Bowls", R.raw.breath_between_bowls),
    )

    fun session(id: String) = sessions.firstOrNull { it.id == id } ?: sessions[0]
    fun voice(id: String) = voices.firstOrNull { it.id == id } ?: voices[0]

    /** Narration clips by resource name (explicit, so the resource shrinker can never drop one). */
    private val narration: Map<String, Int> = mapOf(
        "original_en_f_intro" to R.raw.original_en_f_intro, "original_en_f_outro" to R.raw.original_en_f_outro,
        "original_en_m_intro" to R.raw.original_en_m_intro, "original_en_m_outro" to R.raw.original_en_m_outro,
        "original_zh_f_intro" to R.raw.original_zh_f_intro, "original_zh_f_outro" to R.raw.original_zh_f_outro,
        "original_zh_m_intro" to R.raw.original_zh_m_intro, "original_zh_m_outro" to R.raw.original_zh_m_outro,
        "awareness10_en_f" to R.raw.awareness10_en_f, "awareness10_en_m" to R.raw.awareness10_en_m,
        "awareness10_zh_f" to R.raw.awareness10_zh_f, "awareness10_zh_m" to R.raw.awareness10_zh_m,
        "awareness5_en_f" to R.raw.awareness5_en_f, "awareness5_en_m" to R.raw.awareness5_en_m,
        "awareness5_zh_f" to R.raw.awareness5_zh_f, "awareness5_zh_m" to R.raw.awareness5_zh_m,
        "sitting10_en_f" to R.raw.sitting10_en_f, "sitting10_en_m" to R.raw.sitting10_en_m,
        "sitting10_zh_f" to R.raw.sitting10_zh_f, "sitting10_zh_m" to R.raw.sitting10_zh_m,
    )

    fun narrationRes(name: String): Int? = narration[name]
}
