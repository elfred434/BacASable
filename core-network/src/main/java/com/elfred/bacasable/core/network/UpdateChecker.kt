package com.elfred.bacasable.core.network

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/**
 * Vérification et téléchargement des mises à jour via GitHub Releases.
 * Source réelle : l'API GitHub. Pas d'API simulée.
 * Le fichier version.json (asset de la release) porte versionCode/versionName.
 */
object UpdateChecker {

    private const val REPO = "elfred434/BacASable"
    private const val USER_AGENT = "BacASable"

    data class UpdateInfo(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
    )

    /** Vérifie la dernière release publiée. Renvoie null si aucune / échec réseau. */
    fun checkLatest(): UpdateInfo? {
        return try {
            val body = httpGet("https://api.github.com/repos/$REPO/releases/latest")
            if (body == null) return null
            val release = JSONObject(body)

            val assets = release.optJSONArray("assets")?.let { arr ->
                (0 until arr.length()).map { arr.getJSONObject(it) }
            } ?: return null

            val versionJson = assets.firstOrNull { it.getString("name") == "version.json" }
            if (versionJson == null) return null
            val vjText = httpGet(versionJson.getString("browser_download_url"))
            if (vjText == null) return null
            val vj = JSONObject(vjText)

            val apkName = vj.optString("apk", "bacasable-release.apk")
            val apkAsset = assets.firstOrNull { it.getString("name") == apkName }
            if (apkAsset == null) return null

            UpdateInfo(
                versionCode = vj.getInt("versionCode"),
                versionName = vj.getString("versionName"),
                apkUrl = apkAsset.getString("browser_download_url"),
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Télécharge un fichier vers le cache. Renvoie false en cas d'échec. */
    fun downloadToFile(url: String, file: File): Boolean {
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                connectTimeout = 10_000
                readTimeout = 60_000
            }
            if (conn.responseCode != 200) {
                false
            } else {
                val input = conn.inputStream
                if (input == null) {
                    false
                } else {
                    file.outputStream().use { out ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            out.write(buffer, 0, read)
                        }
                    }
                    true
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun httpGet(url: String): String? {
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", USER_AGENT)
                connectTimeout = 10_000
                readTimeout = 15_000
            }
            if (conn.responseCode != 200) {
                null
            } else {
                val stream = conn.inputStream
                if (stream == null) {
                    null
                } else {
                    stream.bufferedReader().use { it.readText() }
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
