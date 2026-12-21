package com.vhanz.unparalleled.core

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class MinecraftDownloader(
    private val gameDir: File
) {
    private fun getJson(url: String): JSONObject {
        val connection = URL(url)
            .openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty("Accept", "application/json")

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            return JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    fun downloadClient(
        versionUrl: String,
        versionId: String,
        onProgress: (Long, Long) -> Unit
    ): File {
        val metadata = getJson(versionUrl)
        val downloads = metadata.getJSONObject("downloads")
        val client = downloads.getJSONObject("client")

        val downloadUrl = client.getString("url")
        val expectedSha1 = client.getString("sha1")
        val expectedSize = client.getLong("size")

        val versionDir = File(gameDir, "versions/$versionId")

        if (!versionDir.exists() && !versionDir.mkdirs()) {
            throw Exception("Could not create version folder")
        }

        val outputFile = File(versionDir, "$versionId.jar")
        val tempFile = File(versionDir, "$versionId.jar.tmp")

        val connection = URL(downloadUrl)
            .openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 20000
            connection.readTimeout = 30000

            connection.connect()

            val total = connection.contentLengthLong
                .takeIf { it > 0 } ?: expectedSize

            var downloaded = 0L

            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)

                    while (true) {
                        val count = input.read(buffer)
                        if (count == -1) break

                        output.write(buffer, 0, count)
                        downloaded += count
                        onProgress(downloaded, total)
                    }
                }
            }

            if (downloaded != expectedSize) {
                throw Exception("Downloaded file size does not match")
            }

            val digest = MessageDigest.getInstance("SHA-1")
            val actualSha1 = tempFile.inputStream().use { input ->
                val buffer = ByteArray(8192)

                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    digest.update(buffer, 0, count)
                }

                digest.digest().joinToString("") {
                    "%02x".format(it)
                }
            }

            if (!actualSha1.equals(expectedSha1, ignoreCase = true)) {
                throw Exception("SHA-1 verification failed")
            }

            if (outputFile.exists() && !outputFile.delete()) {
                throw Exception("Could not replace old client file")
            }

            if (!tempFile.renameTo(outputFile)) {
                throw Exception("Could not save Minecraft client")
            }

            return outputFile

        } catch (error: Exception) {
            tempFile.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }
}
