package com.vhanz.unparalleled.core

import org.json.JSONObject
import java.io.File

class MinecraftAssetDownloader(
    private val gameDir: File
) {

    fun downloadAssetIndex(
        metadata: JSONObject,
        onProgress: ((InstallProgress) -> Unit)? = null
    ): JSONObject {
        val assetIndex = metadata.getJSONObject("assetIndex")
        val id = assetIndex.getString("id")
        val url = assetIndex.getString("url")
        val sha1 = assetIndex.optString("sha1", "").takeIf { it.isNotBlank() }
        val size = assetIndex.optLong("size", 0L).takeIf { it > 0L }

        val indexesDir = File(gameDir, "assets/indexes")
        val indexFile = File(indexesDir, "$id.json")

        if (!isFileVerified(indexFile, sha1, size)) {
            downloadVerifiedFile(
                url = url,
                destination = indexFile,
                expectedSha1 = sha1,
                expectedSize = size
            )
        }

        onProgress?.invoke(InstallProgress("Asset Index", 1, 1))

        return indexFile.inputStream()
            .bufferedReader()
            .use { JSONObject(it.readText()) }
    }

    fun downloadAssetObjects(
        assetIndex: JSONObject,
        onProgress: ((InstallProgress) -> Unit)? = null
    ): List<File> {
        val objects = assetIndex.getJSONObject("objects")
        val keys = objects.keys().asSequence().toList()
        val downloaded = mutableListOf<File>()
        val objectsDir = File(gameDir, "assets/objects")
        var current = 0

        for (key in keys) {
            val item = objects.getJSONObject(key)
            val hash = item.getString("hash")

            if (!hash.matches(Regex("[a-fA-F0-9]{40}"))) continue

            val size = item.optLong("size", 0L)
                .takeIf { it > 0L }

            val prefix = hash.substring(0, 2)
            val destination = File(objectsDir, "$prefix/$hash")
            val url = "https://resources.download.minecraft.net/$prefix/$hash"

            if (!isFileVerified(destination, hash, size)) {
                downloadVerifiedFile(
                    url = url,
                    destination = destination,
                    expectedSha1 = hash,
                    expectedSize = size
                )
            }

            downloaded.add(destination)
            current++
            onProgress?.invoke(
                InstallProgress("Assets", current, keys.size)
            )
        }

        return downloaded
    }
}
