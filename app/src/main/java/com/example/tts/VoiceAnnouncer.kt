package com.example.tts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VoiceAnnouncer(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private val isReady = AtomicBoolean(false)
    private val pendingQueue = mutableListOf<PendingSpeech>()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _ttsReady = MutableStateFlow(false)
    val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

    private var savedVolumeBeforeBoost: Int? = null
    private var activeFocusRequest: AudioFocusRequest? = null

    private data class PendingSpeech(
        val text: String,
        val isArabic: Boolean,
        val speechRate: Float,
        val boostVolume: Boolean,
        val playChime: Boolean,
        val repeatTwice: Boolean
    )

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isReady.set(true)
                _ttsReady.value = true
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId?.endsWith("_FINAL") == true) {
                            _isSpeaking.value = false
                            releaseAudioBoostAndFocus()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        releaseAudioBoostAndFocus()
                    }
                })
                flushPending()
            } else {
                Log.e("VoiceAnnouncer", "TTS init failed with status=$status")
            }
        }
    }

    fun speakReceivedAmount(
        text: String,
        isArabic: Boolean,
        speechRate: Float,
        boostVolume: Boolean,
        playChime: Boolean,
        repeatTwice: Boolean
    ) {
        val request = PendingSpeech(
            text = text,
            isArabic = isArabic,
            speechRate = speechRate.coerceIn(0.6f, 1.5f),
            boostVolume = boostVolume,
            playChime = playChime,
            repeatTwice = repeatTwice
        )
        if (!isReady.get()) {
            synchronized(pendingQueue) {
                pendingQueue.add(request)
            }
            return
        }
        scope.launch {
            executeSpeech(request)
        }
    }

    private fun flushPending() {
        val items = synchronized(pendingQueue) {
            val copy = pendingQueue.toList()
            pendingQueue.clear()
            copy
        }
        if (items.isNotEmpty()) {
            scope.launch {
                items.forEach { executeSpeech(it) }
            }
        }
    }

    private suspend fun executeSpeech(req: PendingSpeech) {
        val engine = tts ?: return
        requestFocusAndBoost(req.boostVolume)

        if (req.playChime) {
            playCrispChime()
            delay(260)
        }

        val targetLocale = if (req.isArabic) Locale("ar", "BH") else Locale.US
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (req.isArabic) {
                engine.setLanguage(Locale("ar"))
            } else {
                engine.setLanguage(Locale.ENGLISH)
            }
        }
        engine.setSpeechRate(req.speechRate)
        engine.setPitch(1.0f)

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        val baseId = UUID.randomUUID().toString()
        if (req.repeatTwice) {
            engine.speak(req.text, TextToSpeech.QUEUE_ADD, params, "${baseId}_FIRST")
            engine.playSilentUtterance(450L, TextToSpeech.QUEUE_ADD, "${baseId}_PAUSE")
            engine.speak(req.text, TextToSpeech.QUEUE_ADD, params, "${baseId}_FINAL")
        } else {
            engine.speak(req.text, TextToSpeech.QUEUE_ADD, params, "${baseId}_FINAL")
        }
    }

    private fun playCrispChime() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 90)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 180)
            scope.launch {
                delay(240)
                runCatching { tone.release() }
            }
        } catch (t: Throwable) {
            Log.w("VoiceAnnouncer", "Unable to play chime: ${t.message}")
        }
    }

    private fun requestFocusAndBoost(boostVolume: Boolean) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                activeFocusRequest = focus
                audioManager.requestAudioFocus(focus)
            }
            if (boostVolume) {
                val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                if (savedVolumeBeforeBoost == null) {
                    savedVolumeBeforeBoost = current
                }
                val target = (max * 0.92f).toInt().coerceAtLeast(current)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            }
        } catch (t: Throwable) {
            Log.w("VoiceAnnouncer", "Audio focus/boost error: ${t.message}")
        }
    }

    private fun releaseAudioBoostAndFocus() {
        try {
            savedVolumeBeforeBoost?.let { previous ->
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, previous, 0)
                savedVolumeBeforeBoost = null
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activeFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                activeFocusRequest = null
            }
        } catch (t: Throwable) {
            Log.w("VoiceAnnouncer", "Restore audio error: ${t.message}")
        }
    }

    fun shutdown() {
        releaseAudioBoostAndFocus()
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady.set(false)
        _ttsReady.value = false
    }
}
