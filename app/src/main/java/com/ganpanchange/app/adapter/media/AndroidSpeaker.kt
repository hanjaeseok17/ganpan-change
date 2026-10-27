package com.ganpanchange.app.adapter.media

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.ganpanchange.app.adapter.content.AssetLister
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.port.TtsStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale

/**
 * [Speaker] on Android (design §5): `assets/audio/<id>.mp3` through [MediaPlayer] when the card has a
 * recording, otherwise [TextToSpeech] in Korean at 0.9× speed. The TTS engine answers asynchronously;
 * if it has not answered after 1.5s the voice counts as missing, and a late answer still updates [status].
 */
class AndroidSpeaker(
    private val context: Context,
    private val assets: AssetLister,
    io: CoroutineDispatcher,
) : Speaker {

    private val scope = CoroutineScope(SupervisorJob() + io)
    private val _status = MutableStateFlow(TtsStatus.CHECKING)
    override val status: StateFlow<TtsStatus> = _status
    private val _playing = MutableStateFlow<SignId?>(null)
    override val playing: StateFlow<SignId?> = _playing

    @Volatile private var recordings: Set<String> = emptySet()
    private var player: MediaPlayer? = null

    private val progress = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) = Unit
        override fun onDone(utteranceId: String?) { _playing.compareAndSet(utteranceId?.let(::SignId), null) }
        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) { _playing.compareAndSet(utteranceId?.let(::SignId), null) }
    }

    /** The device's default engine first; replaced by Google's engine when the default has no Korean voice. */
    @Volatile private var tts: TextToSpeech = engine(null)

    init {
        scope.launch {
            recordings = assets.list(AUDIO_DIR).filter { it.endsWith(".mp3") }.map { it.removeSuffix(".mp3") }.toSet()
        }
        scope.launch {
            delay(TTS_TIMEOUT_MS)
            _status.compareAndSet(TtsStatus.CHECKING, TtsStatus.MISSING)
        }
    }

    private fun engine(name: String?): TextToSpeech =
        TextToSpeech(context.applicationContext, { result -> onTtsReady(result, triedGoogle = name != null) }, name)
            .apply { setOnUtteranceProgressListener(progress) }

    private fun onTtsReady(result: Int, triedGoogle: Boolean) {
        val ok = result == TextToSpeech.SUCCESS &&
            tts.isLanguageAvailable(Locale.KOREAN) >= TextToSpeech.LANG_AVAILABLE &&
            tts.setLanguage(Locale.KOREAN) >= TextToSpeech.LANG_AVAILABLE
        // Samsung devices default to Samsung TTS, often without Korean data, even when Google's engine is
        // installed (QA T-02). Try Google's engine once before telling the user the voice is missing.
        if (!ok && !triedGoogle && tts.defaultEngine != GOOGLE_TTS && googleTtsInstalled()) {
            tts.shutdown()
            tts = engine(GOOGLE_TTS)
            return
        }
        if (ok) tts.setSpeechRate(SPEECH_RATE)
        _status.value = if (ok) TtsStatus.READY else TtsStatus.MISSING
    }

    private fun googleTtsInstalled(): Boolean =
        runCatching { context.packageManager.getPackageInfo(GOOGLE_TTS, 0) }.isSuccess

    override fun canSpeak(sign: SignId): Boolean = sign.value in recordings || _status.value == TtsStatus.READY

    override fun speak(text: String, sign: SignId) {
        stop()
        _playing.value = sign
        if (sign.value in recordings && playRecording(sign)) return
        if (_status.value == TtsStatus.READY) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, sign.value)
        } else {
            _playing.value = null
        }
    }

    private fun playRecording(sign: SignId): Boolean = try {
        context.assets.openFd("$AUDIO_DIR/${sign.value}.mp3").use { fd ->
            player = MediaPlayer().apply {
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                setOnCompletionListener { _playing.compareAndSet(sign, null) }
                prepare()
                start()
            }
        }
        true
    } catch (e: IOException) {
        Log.w(TAG, "recording ${sign.value} failed, using TTS", e)
        false
    }

    override fun stop() {
        player?.run { runCatching { stop() }; release() }
        player = null
        tts.stop()
        _playing.value = null
    }

    private companion object {
        const val TAG = "AndroidSpeaker"
        const val AUDIO_DIR = "audio"
        const val TTS_TIMEOUT_MS = 1_500L
        const val SPEECH_RATE = 0.9f
        const val GOOGLE_TTS = "com.google.android.tts"
    }
}
