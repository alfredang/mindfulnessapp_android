package com.alfredang.mindfulnesspractice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.PowerManager
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Plays the selected session + voice (mirrors iOS `PracticePlayerViewModel`).
 *
 * A flexible session is an intro clip, a silence that scales with the chosen length, and an outro
 * clip that always lands exactly at the end; a fixed session is one pre-paced clip. Background
 * music loops underneath (or alone, in "music only"). While a session is active [PlaybackService]
 * keeps the process in the foreground and a partial wake lock keeps the timers running, so the
 * session carries on — outro, fade-out and auto-stop included — with the screen locked.
 */
class PlayerEngine private constructor(private val context: Context) {

    var isPlaying by mutableStateOf(false); private set
    /** True from Start until Stop (or the end), including while paused. Drives Start ⇄ Stop. */
    var isSessionActive by mutableStateOf(false); private set
    var currentTime by mutableDoubleStateOf(0.0); private set
    var sessionLength by mutableDoubleStateOf(0.0); private set
    var audioMissing by mutableStateOf(false); private set
    var musicError by mutableStateOf<String?>(null); private set
    var sessionTitle by mutableStateOf(""); private set

    private val scope = MainScope()
    private var intro: MediaPlayer? = null
    private var outro: MediaPlayer? = null
    private var music: MediaPlayer? = null
    private var introDuration = 0.0
    private var outroDuration = 0.0

    private var session = Catalog.sessions[0]
    private var loadedKey: String? = null
    private var preferredLength = 600.0
    private var musicVolumePref = 0.5
    private var musicOnly = false
    private var loadedMusicKey: String? = null

    private var ticker: Job? = null
    private var outroJob: Job? = null
    private var anchorElapsed = 0.0
    private var anchorClock = 0L

    private val minGap = 30.0          // shortest mid-session silence
    private val musicFadeOut = 8.0     // music fades over the final seconds

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val wakeLock = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Mindfulness:session").apply { setReferenceCounted(false) }
    private var resumeOnFocusGain = false
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attrs(AudioAttributes.CONTENT_TYPE_SPEECH))
        .setOnAudioFocusChangeListener { change -> scope.launch { onFocusChange(change) } }
        .build()
    private var noisyRegistered = false
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { pause() }   // headphones unplugged
    }

    // MARK: - Configuration

    /** Apply every setting; only what changed is touched, so recomposition never interrupts audio. */
    fun configure(settings: PracticeSettings) {
        val key = "${settings.session.id}|${settings.voice.id}"
        if (key != loadedKey) load(settings.session, settings.voice, settings.sessionLength)
        if (settings.sessionLength != preferredLength) setPreferredLength(settings.sessionLength)
        setMusicOnly(settings.musicOnly)
        val musicOn = settings.musicEnabled || settings.musicOnly
        applyMusic(musicOn, settings.musicVolume, if (musicOn) settings.resolvedMusic() else null)
    }

    private fun load(session: MeditationSession, voice: Voice, length: Double) {
        stop()
        intro?.release(); outro?.release()
        this.session = session
        sessionTitle = session.title
        loadedKey = "${session.id}|${voice.id}"
        preferredLength = length
        intro = makeVoicePlayer(session.introResource(voice))
        introDuration = (intro?.duration ?: 0) / 1000.0
        outro = session.outroResource(voice)?.let { makeVoicePlayer(it) }
        outroDuration = (outro?.duration ?: 0) / 1000.0
        audioMissing = intro == null
        applyNarrationVolume()
        recomputeSessionLength()
        currentTime = 0.0
    }

    private fun setPreferredLength(length: Double) {
        preferredLength = length
        recomputeSessionLength()
        if (currentTime > sessionLength) seek(sessionLength)
        else if (isPlaying) reschedule()
    }

    private fun setMusicOnly(on: Boolean) {
        if (on == musicOnly) return
        musicOnly = on
        applyNarrationVolume()
        music?.setVolume(musicLevel, musicLevel)
    }

    private fun applyNarrationVolume() {
        val v = if (musicOnly) 0f else 1f
        intro?.setVolume(v, v); outro?.setVolume(v, v)
    }

    // MARK: - Background music

    private fun applyMusic(enabled: Boolean, volume: Double, resolved: ResolvedMusic?) {
        musicVolumePref = volume
        if (!enabled || resolved == null) {
            music?.release(); music = null; loadedMusicKey = null; musicError = null
            return
        }
        if (resolved.key != loadedMusicKey || music == null) {
            music?.release(); music = null
            loadedMusicKey = resolved.key
            music = makeMusicPlayer(resolved)
            if (isPlaying) music?.let { startMusic(it, clampedNow()) }
        }
        music?.setVolume(musicLevel, musicLevel)
    }

    /** Music sits gently beneath the voice; with the narration off it plays fuller. */
    private val musicLevel: Float get() = (musicVolumePref * if (musicOnly) 0.9 else 0.45).toFloat()

    private fun makeMusicPlayer(m: ResolvedMusic): MediaPlayer? = runCatching {
        MediaPlayer().apply {
            setAudioAttributes(attrs(AudioAttributes.CONTENT_TYPE_MUSIC))
            setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            when {
                m.rawRes != null -> context.resources.openRawResourceFd(m.rawRes).use {
                    setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                m.file != null -> setDataSource(m.file.absolutePath)
            }
            isLooping = true
            prepare()
            setVolume(musicLevel, musicLevel)
        }
    }.onSuccess { musicError = null }
        .onFailure { musicError = "Couldn’t play “${m.title}”. Pick another soundtrack." }
        .getOrNull()

    private fun startMusic(player: MediaPlayer, sessionTime: Double) {
        val unit = (player.duration / 1000.0).coerceAtLeast(1.0)
        player.seekTo(((sessionTime % unit) * 1000).toInt())
        player.setVolume(musicLevel, musicLevel)
        player.start()
    }

    // MARK: - Transport

    fun start() {
        if (intro == null || isPlaying) return
        if (currentTime >= sessionLength - 0.3) currentTime = 0.0
        audioManager.requestAudioFocus(focusRequest)
        if (!noisyRegistered) {
            ContextCompat.registerReceiver(context, noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
            noisyRegistered = true
        }
        wakeLock.acquire(((sessionLength - currentTime + 120) * 1000).toLong())
        schedule(currentTime)
        isPlaying = true
        isSessionActive = true
        startTicker()
        PlaybackService.sync(context)
    }

    fun pause() {
        if (!isPlaying) return
        currentTime = clampedNow()
        haltPlayers()
        isPlaying = false
        ticker?.cancel()
        if (wakeLock.isHeld) wakeLock.release()
        PlaybackService.sync(context)
    }

    fun togglePause() = if (isPlaying) pause() else start()

    fun stop() {
        haltPlayers()
        runCatching { intro?.seekTo(0); outro?.seekTo(0) }
        ticker?.cancel()
        isPlaying = false
        isSessionActive = false
        currentTime = 0.0
        resumeOnFocusGain = false
        music?.setVolume(musicLevel, musicLevel)
        if (wakeLock.isHeld) wakeLock.release()
        audioManager.abandonAudioFocusRequest(focusRequest)
        if (noisyRegistered) { runCatching { context.unregisterReceiver(noisyReceiver) }; noisyRegistered = false }
        PlaybackService.sync(context)
    }

    fun seek(seconds: Double) {
        val clamped = seconds.coerceIn(0.0, sessionLength)
        currentTime = clamped
        if (isPlaying) { haltPlayers(); schedule(clamped) }
    }

    private fun reschedule() {
        val t = clampedNow()
        haltPlayers(); schedule(t)
    }

    // MARK: - Scheduling

    private fun schedule(t: Double) {
        val intro = intro ?: return
        outroJob?.cancel()
        if (outro == null) {
            // Fixed session: one clip spans the whole session.
            intro.seekTo((minOf(t, maxOf(introDuration - 0.05, 0.0)) * 1000).toInt())
            intro.start()
        } else {
            if (t < introDuration) {
                intro.seekTo((t * 1000).toInt()); intro.start()
            }
            val outroStart = sessionLength - outroDuration
            val o = outro!!
            if (t >= outroStart) {
                o.seekTo(((t - outroStart).coerceAtMost(maxOf(outroDuration - 0.05, 0.0)) * 1000).toInt())
                o.start()
            } else {
                outroJob = scope.launch {
                    delay(((outroStart - t) * 1000).toLong())
                    o.seekTo(0); o.start()
                }
            }
        }
        music?.let { startMusic(it, t) }
        anchorElapsed = t
        anchorClock = SystemClock.elapsedRealtime()
    }

    private fun haltPlayers() {
        outroJob?.cancel()
        listOf(intro, outro, music).forEach { p -> runCatching { if (p?.isPlaying == true) p.pause() } }
    }

    // MARK: - Internals

    private fun recomputeSessionLength() {
        sessionLength = when (val mode = session.lengthMode) {
            LengthMode.Fixed -> maxOf(introDuration, 1.0)
            is LengthMode.Flexible -> maxOf(preferredLength, introDuration + outroDuration + minGap)
        }
    }

    private fun makeVoicePlayer(name: String): MediaPlayer? {
        val res = Catalog.narrationRes(name) ?: return null
        return runCatching {
            MediaPlayer().apply {
                setAudioAttributes(attrs(AudioAttributes.CONTENT_TYPE_SPEECH))
                setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
                context.resources.openRawResourceFd(res).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                prepare()
            }
        }.getOrNull()
    }

    private fun attrs(content: Int) = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(content).build()

    private fun clampedNow(): Double {
        if (!isPlaying) return currentTime
        val now = anchorElapsed + (SystemClock.elapsedRealtime() - anchorClock) / 1000.0
        return minOf(now, sessionLength)
    }

    private fun onFocusChange(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> { resumeOnFocusGain = false; pause() }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // Only auto-resume a session the interruption paused, not one the user paused.
                resumeOnFocusGain = isPlaying
                pause()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (resumeOnFocusGain) start()
                resumeOnFocusGain = false
            }
        }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (true) { tick(); delay(200) }
        }
    }

    private fun tick() {
        if (!isPlaying) return
        currentTime = clampedNow()
        val remaining = sessionLength - currentTime
        if (remaining < musicFadeOut) {
            val v = musicLevel * (maxOf(remaining, 0.0) / musicFadeOut).toFloat()
            music?.setVolume(v, v)
        }
        if (remaining <= 0.05) stop()
    }

    companion object {
        @Volatile private var instance: PlayerEngine? = null
        fun get(context: Context): PlayerEngine =
            instance ?: synchronized(this) {
                instance ?: PlayerEngine(context.applicationContext).also { instance = it }
            }
    }
}
