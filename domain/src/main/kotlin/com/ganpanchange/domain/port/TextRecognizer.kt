package com.ganpanchange.domain.port

import com.ganpanchange.domain.model.LanguageTag

/** A photo to read; the app wraps an Android Bitmap. Kept only in memory, never saved (FR-119). */
interface ScanImage

sealed interface RecognitionResult {
    data class Lines(val lines: List<String>) : RecognitionResult
    data object Failed : RecognitionResult
}

/** On-device Korean text recognition (FR-113). */
interface TextRecognizer {
    suspend fun read(image: ScanImage): RecognitionResult
}

/** On-device Korean → UI-language translation; an empty map when the model is not there (FR-117, offline). */
interface Translator {
    suspend fun translate(texts: List<String>, to: LanguageTag): Map<String, String>
}
