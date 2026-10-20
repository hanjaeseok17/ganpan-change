package com.ganpanchange.app.testing

import com.ganpanchange.app.adapter.content.AssetLister
import java.io.File

/** Reads the real app assets from src/main/assets (unit tests run in the app/ folder). */
class FileAssetLister(private val root: File = File("src/main/assets")) : AssetLister {
    override fun list(dir: String): List<String> =
        File(root, dir).listFiles().orEmpty().filter { it.isFile }.map { it.name }.sorted()

    override fun read(path: String): String? = File(root, path).takeIf { it.isFile }?.readText()
}

/** In-memory assets: path → text. Folders are implied by the paths. */
class MapAssetLister(private val files: Map<String, String>) : AssetLister {
    var reads = 0
        private set

    override fun list(dir: String): List<String> =
        files.keys.filter { it.substringBeforeLast('/', "") == dir }.map { it.substringAfterLast('/') }.sorted()

    override fun read(path: String): String? {
        reads++
        return files[path]
    }
}
