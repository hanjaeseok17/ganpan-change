package com.ganpanchange.app.adapter.content

import android.content.res.AssetManager
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Small seam over [AssetManager] so the content, photo and voice adapters can be tested on the JVM
 * with fake files (docs/IMPLEMENTATION_DESIGN.md §5). Blocking: call it on an I/O dispatcher.
 */
interface AssetLister {
    /** File names in an asset folder; empty when the folder does not exist. */
    fun list(dir: String): List<String>

    /** UTF-8 text of an asset file, or null when it does not exist. */
    fun read(path: String): String?
}

class AndroidAssetLister(private val assets: AssetManager) : AssetLister {
    override fun list(dir: String): List<String> =
        try {
            assets.list(dir).orEmpty().toList()
        } catch (_: IOException) {
            emptyList()
        }

    override fun read(path: String): String? =
        try {
            assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: FileNotFoundException) {
            null
        }
}
