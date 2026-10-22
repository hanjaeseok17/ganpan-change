package com.ganpanchange.app.adapter.scan

import android.graphics.Bitmap
import android.util.Log
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.port.RecognitionResult
import com.ganpanchange.domain.port.ScanImage
import com.ganpanchange.domain.port.TextRecognizer
import com.ganpanchange.domain.port.Translator
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** A photo held in memory only (FR-119): never written to app storage or cache. */
class BitmapScanImage(val bitmap: Bitmap) : ScanImage

/**
 * ML Kit Korean text recognition with the model bundled in the app, so it works offline (NFR-10).
 * Large photos are scaled to 1600px on the long side first; any failure reads as [RecognitionResult.Failed].
 */
class MlKitTextRecognizer(private val io: CoroutineDispatcher) : TextRecognizer {
    private val client by lazy { TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build()) }

    override suspend fun read(image: ScanImage): RecognitionResult = withContext(io) {
        val bitmap = (image as? BitmapScanImage)?.bitmap ?: return@withContext RecognitionResult.Failed
        val scaled = scaleDown(bitmap)
        suspendCancellableCoroutine<RecognitionResult> { cont ->
            client.process(InputImage.fromBitmap(scaled, 0))
                .addOnSuccessListener { text -> cont.resume(RecognitionResult.Lines(text.textBlocks.flatMap { b -> b.lines.map { it.text } })) }
                .addOnFailureListener { e -> Log.w(TAG, "recognition failed", e); cont.resume(RecognitionResult.Failed) }
        }
    }

    private fun scaleDown(b: Bitmap): Bitmap {
        val long = maxOf(b.width, b.height)
        if (long <= MAX_SIDE) return b
        val f = MAX_SIDE.toFloat() / long
        return Bitmap.createScaledBitmap(b, (b.width * f).toInt(), (b.height * f).toInt(), true)
    }

    private companion object {
        const val TAG = "MlKitTextRecognizer"
        const val MAX_SIDE = 1600
    }
}

/**
 * ML Kit on-device translation, Korean → UI language. Translates only when the language model is already on
 * the device; otherwise it starts a Wi-Fi-only download for next time and returns nothing (romanization only).
 */
class MlKitTranslator(private val io: CoroutineDispatcher) : Translator {
    private val models by lazy { RemoteModelManager.getInstance() }

    override suspend fun translate(texts: List<String>, to: LanguageTag): Map<String, String> = withContext(io) {
        val target = targetOf(to) ?: return@withContext emptyMap()
        val options = TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.KOREAN).setTargetLanguage(target).build()
        val translator = Translation.getClient(options)
        try {
            if (!downloaded(TranslateLanguage.KOREAN) || !downloaded(target)) {
                translator.downloadModelIfNeeded(DownloadConditions.Builder().requireWifi().build())   // for next time
                return@withContext emptyMap()
            }
            texts.mapNotNull { t -> await { cb -> translator.translate(t).addOnSuccessListener { cb(it) }.addOnFailureListener { cb(null) } }?.let { t to it } }.toMap()
        } finally {
            translator.close()
        }
    }

    private suspend fun downloaded(lang: String): Boolean =
        await { cb -> models.isModelDownloaded(TranslateRemoteModel.Builder(lang).build()).addOnSuccessListener { cb(it) }.addOnFailureListener { cb(false) } } == true

    private suspend fun <T> await(start: (callback: (T?) -> Unit) -> Unit): T? =
        suspendCancellableCoroutine { cont -> start { if (cont.isActive) cont.resume(it) } }

    /** Korean UI shows English (NFR-31); ML Kit has no "Simplified Chinese" separately from Chinese. */
    private fun targetOf(tag: LanguageTag): String? = when (tag.value.substringBefore('-')) {
        "ko", "en" -> TranslateLanguage.ENGLISH
        "es" -> TranslateLanguage.SPANISH
        "ja" -> TranslateLanguage.JAPANESE
        "zh" -> TranslateLanguage.CHINESE
        else -> null
    }
}
