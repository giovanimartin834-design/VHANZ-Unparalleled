package com.vhanz.unparalleled.core

import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class InstallProgress(
    val stage: String,
    val current: Int,
    val total: Int
)

class MinecraftInstaller(
    private val gameDir: File
) {

    private fun getJson(url: String): JSONObject {
        val connection = URL(url)
            .openConnection() as HttpURLConnection

        try {
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.setRequestProperty("Accept", "application/json")

            return connection.inputStream
                .bufferedReader()
                .use { JSONObject(it.readText()) }

        } finally {
            connection.disconnect()
        }
    }

    fun getVersionMetadata(versionUrl: String): JSONObject {
        return getJson(versionUrl)
    }

    fun getJavaMajorVersion(metadata: JSONObject): Int {
        return metadata
            .optJSONObject("javaVersion")
            ?.optInt("majorVersion", 8) ?: 8
    }

    fun getAssetIndex(metadata: JSONObject): JSONObject {
        return metadata.getJSONObject("assetIndex")
    }

    fun downloadLibraryArtifacts(
        metadata: JSONObject,
        librariesDir: File,
        osName: String,
        osVersion: String,
        osArch: String,
        features: Map<String, Boolean> = emptyMap(),
        onProgress: ((InstallProgress) -> Unit)? = null
    ): List<File> {
        val libraries = MinecraftLibraryParser.getLibraries(metadata)
        val pending = linkedMapOf<String, Triple<JSONObject, String, File>>()
        val downloaded = mutableListOf<File>()

        for (i in 0 until libraries.length()) {
            val library = libraries.optJSONObject(i) ?: continue

            if (!MinecraftLibraryParser.isAllowedForAndroid(
                library, features
            )) continue

            val url = MinecraftLibraryParser.getArtifactUrl(library)
            val destination = MinecraftLibraryParser.getArtifactFile(
                library, librariesDir
            ) ?: continue

            if (url.isBlank()) continue

            val sha1 = MinecraftLibraryParser.getArtifactSha1(library)
            val size = MinecraftLibraryParser.getArtifactSize(library)
                .takeIf { it > 0L }

            if (isFileVerified(destination, sha1, size)) {
                downloaded.add(destination)
                continue
            }

            pending.putIfAbsent(
                destination.canonicalPath,
                Triple(library, url, destination)
            )
        }

        val total = pending.size
        for ((index, item) in pending.values.withIndex()) {
            val (library, url, destination) = item

            downloaded.add(
                downloadVerifiedFile(
                    url = url,
                    destination = destination,
                    expectedSha1 = MinecraftLibraryParser.getArtifactSha1(library),
                    expectedSize = MinecraftLibraryParser.getArtifactSize(library)
                        .takeIf { it > 0L }
                )
            )

            onProgress?.invoke(
                InstallProgress("Libraries", index + 1, total)
            )
        }

        return downloaded
    }

    fun downloadLibraryArtifact(
        library: JSONObject,
        librariesDir: File
    ): File? {
        val url = MinecraftLibraryParser.getArtifactUrl(library)
        if (url.isBlank()) return null

        val destination = MinecraftLibraryParser.getArtifactFile(
            library, librariesDir
        ) ?: return null

        return downloadVerifiedFile(
            url = url,
            destination = destination,
            expectedSha1 = MinecraftLibraryParser.getArtifactSha1(library),
            expectedSize = MinecraftLibraryParser.getArtifactSize(library)
                .takeIf { it > 0L }
        )
    }
}

internal fun isFileVerified(
    file: File,
    expectedSha1: String?,
    expectedSize: Long?
): Boolean {
    if (!file.isFile) return false
    if (expectedSize == null && expectedSha1.isNullOrBlank()) return false
    if (expectedSize != null && file.length() != expectedSize) return false

    if (!expectedSha1.isNullOrBlank()) {
        val digest = java.security.MessageDigest.getInstance("SHA-1")
        file.inputStream().use { input ->
            val buffer = ByteArray(16384)
            while (true) {
                val count = input.read(buffer)
                if (count == -1) break
                digest.update(buffer, 0, count)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (!actual.equals(expectedSha1, true)) return false
    }
    return true
}

internal fun downloadVerifiedFile(
    url: String,
    destination: File,
    expectedSha1: String? = null,
    expectedSize: Long? = null,
    onProgress: ((Long, Long) -> Unit)? = null
): File {
    val parent = destination.parentFile
        ?: throw Exception("Invalid destination")

    if (!parent.exists() && !parent.mkdirs()) {
        throw Exception("Could not create folder")
    }

    val tempFile = File(parent, destination.name + ".part")
    val connection = URL(url)
        .openConnection() as HttpURLConnection

    try {
        connection.connectTimeout = 20000
        connection.readTimeout = 60000
        connection.connect()

        val total = connection.contentLengthLong
            .takeIf { it > 0 }
            ?: (expectedSize ?: 0L)

        var downloaded = 0L

        connection.inputStream.use { input ->
            tempFile.outputStream().use { output ->
                val buffer = ByteArray(16384)

                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break

                    output.write(buffer, 0, count)
                    downloaded += count
                    onProgress?.invoke(downloaded, total)
                }
            }
        }

        if (expectedSize != null && downloaded != expectedSize) {
            throw Exception("File size verification failed")
        }

        if (!expectedSha1.isNullOrBlank()) {
            val digest = java.security.MessageDigest.getInstance("SHA-1")

            tempFile.inputStream().use { input ->
                val buffer = ByteArray(16384)

                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    digest.update(buffer, 0, count)
                }
            }

            val actual = digest.digest().joinToString("") {
                "%02x".format(it)
            }

            if (!actual.equals(expectedSha1, true)) {
                throw Exception("SHA-1 verification failed")
            }
        }

        if (destination.exists() && !destination.delete()) {
            throw Exception("Could not replace old file")
        }

        if (!tempFile.renameTo(destination)) {
            throw Exception("Could not save downloaded file")
        }

        return destination

    } catch (e: Exception) {
        tempFile.delete()
        throw e
    } finally {
        connection.disconnect()
    }
}

internal object MinecraftLibraryParser {

    fun getLibraryName(library: JSONObject): String {
        return library.optString("name", "")
    }

    fun getLibraries(metadata: JSONObject): JSONArray {
        return metadata.optJSONArray("libraries") ?: JSONArray()
    }

    fun getArtifact(library: JSONObject): JSONObject? {
        return library.optJSONObject("downloads")
            ?.optJSONObject("artifact")
    }

    fun getArtifactUrl(library: JSONObject): String {
        return getArtifact(library)?.optString("url", "") ?: ""
    }

    fun getArtifactSha1(library: JSONObject): String {
        return getArtifact(library)?.optString("sha1", "") ?: ""
    }

    fun getArtifactSize(library: JSONObject): Long {
        return getArtifact(library)?.optLong("size", 0L) ?: 0L
    }

    fun getArtifactPath(library: JSONObject): String {
        return getArtifact(library)?.optString("path", "") ?: ""
    }

    fun getArtifactFile(library: JSONObject, librariesDir: File): File? {
        val path = getArtifactPath(library)
        if (path.isBlank()) return null

        val root = librariesDir.canonicalFile
        val target = File(root, path).canonicalFile

        if (!target.toPath().startsWith(root.toPath())) return null

        return target
    }

    fun getRules(library: JSONObject): JSONArray? {
        return library.optJSONArray("rules")
    }

    fun getClassifiers(library: JSONObject): JSONObject? {
        return library.optJSONObject("downloads")
            ?.optJSONObject("classifiers")
    }

    fun getClassifier(
        library: JSONObject,
        classifier: String
    ): JSONObject? {
        return getClassifiers(library)?.optJSONObject(classifier)
    }

    fun isAllowedForAndroid(
        library: JSONObject,
        features: Map<String, Boolean> = emptyMap()
    ): Boolean {
        val rules = getRules(library) ?: return true
        if (rules.length() == 0) return true

        var allowed = false

        for (i in 0 until rules.length()) {
            val rule = rules.optJSONObject(i) ?: continue

            // Skip desktop-specific OS rules on Android.
            if (rule.optJSONObject("os") != null) continue

            val requiredFeatures = rule.optJSONObject("features")
            var matches = true

            if (requiredFeatures != null) {
                val keys = requiredFeatures.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if ((features[key] ?: false) !=
                        requiredFeatures.optBoolean(key)) {
                        matches = false
                    }
                }
            }

            if (matches) {
                allowed = rule.optString("action") == "allow"
            }
        }

        return allowed
    }

    fun isAllowed(
        library: JSONObject,
        osName: String,
        osVersion: String,
        osArch: String,
        features: Map<String, Boolean> = emptyMap()
    ): Boolean {
        val rules = getRules(library) ?: return true
        if (rules.length() == 0) return true

        var allowed = false

        for (i in 0 until rules.length()) {
            val rule = rules.optJSONObject(i) ?: continue
            val os = rule.optJSONObject("os")
            val requiredFeatures = rule.optJSONObject("features")

            var matches = true

            if (os != null) {
                if (os.has("name") &&
                    os.optString("name") != osName) matches = false

                if (os.has("version") &&
                    !Regex(os.optString("version")).containsMatchIn(osVersion)) matches = false

                if (os.has("arch") &&
                    !Regex(os.optString("arch")).containsMatchIn(osArch)) matches = false
            }

            if (requiredFeatures != null) {
                val keys = requiredFeatures.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if ((features[key] ?: false) != requiredFeatures.optBoolean(key)) {
                        matches = false
                    }
                }
            }

            if (matches) {
                allowed = rule.optString("action") == "allow"
            }
        }

        return allowed
    }
}
