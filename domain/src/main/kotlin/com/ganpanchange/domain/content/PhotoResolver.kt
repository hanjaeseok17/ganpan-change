package com.ganpanchange.domain.content

import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.SignId

/**
 * Pairs photo files with cards by file name only — no JSON or code change needed (PRD §6.4.1, FR-27).
 *   real photos: photos/<id>.<ext>, photos/<id>-2.<ext>, photos/<id>-3.<ext> … (stops at the first gap)
 *   AI photo:    photos/ai/<id>.<ext>, used only when the card has no real photo
 */
object PhotoResolver {
    /** Allowed extensions, in the order used when one number has several files (prototype's findFile). */
    val EXTENSIONS = listOf("jpg", "jpeg", "png", "webp")
    const val REAL_DIR = "photos"
    const val AI_DIR = "photos/ai"

    fun resolve(ids: Set<SignId>, realFiles: Collection<String>, aiFiles: Collection<String>): Map<SignId, List<Photo>> {
        val real = realFiles.toSet()
        val ai = aiFiles.toSet()
        return ids.associateWith { id ->
            val realPhotos = generateSequence(1) { it + 1 }
                .map { n -> find(real, if (n == 1) id.value else "${id.value}-$n") }
                .takeWhile { it != null }
                .filterNotNull()
                .map { Photo("$REAL_DIR/$it", isAi = false) }
                .toList()
            realPhotos.ifEmpty {
                listOfNotNull(find(ai, id.value)?.let { Photo("$AI_DIR/$it", isAi = true) })
            }
        }
    }

    private fun find(files: Set<String>, baseName: String): String? =
        EXTENSIONS.map { "$baseName.$it" }.firstOrNull { it in files }
}
