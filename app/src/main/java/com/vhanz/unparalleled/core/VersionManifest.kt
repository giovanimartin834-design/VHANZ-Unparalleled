package com.vhanz.unparalleled.core

import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection

data class MinecraftVersion(
    val id: String,
    val type: String,
    val url: String,
    val releaseTime: String
)

class VersionManifest {

    companion object {
        private const val MANIFEST_URL =
            "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    }

    fun fetchVersions(): List<MinecraftVersion> {
        val connection = URL(MANIFEST_URL)
            .openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            val json = JSONObject(response)
            val versions = json.getJSONArray("versions")
            val result = mutableListOf<MinecraftVersion>()

            for (i in 0 until versions.length()) {
                val item = versions.getJSONObject(i)

                result.add(
                    MinecraftVersion(
                        id = item.getString("id"),
                        type = item.getString("type"),
                        url = item.getString("url"),
                        releaseTime = item.getString("releaseTime")
                    )
                )
            }

            return result

        } finally {
            connection.disconnect()
        }
    }
}
