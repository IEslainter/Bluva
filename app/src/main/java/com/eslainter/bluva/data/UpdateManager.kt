package com.eslainter.bluva.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class BluvaRelease(
    val tag: String,
    val version: String,
    val notes: String,
    val apkUrl: String,
    val sha256: String,
    val pageUrl: String
)

object UpdateManager {
    private const val RELEASES_URL = "https://api.github.com/repos/IEslainter/Bluva/releases?per_page=20"

    fun findUpdate(context: Context, channel: String): BluvaRelease? {
        val installedVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.0.0"
        val releases = requestJson(RELEASES_URL)
        val array = JSONArray(releases)
        val candidates = mutableListOf<BluvaRelease>()

        for (index in 0 until array.length()) {
            val release = array.getJSONObject(index)
            if (release.optBoolean("draft", false)) continue
            val prerelease = release.optBoolean("prerelease", false)
            if (channel == "estable" && prerelease) continue

            val tag = release.optString("tag_name")
            val version = tag.removePrefix("v").removePrefix("V")
            if (version.isBlank() || compareVersions(version, installedVersion) <= 0) continue

            val assets = release.optJSONArray("assets") ?: JSONArray()
            var apkUrl: String? = null
            var checksumUrl: String? = null
            var digest: String? = null

            for (assetIndex in 0 until assets.length()) {
                val asset = assets.getJSONObject(assetIndex)
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                if (name.endsWith(".apk", true) && apkUrl == null) {
                    apkUrl = url
                    digest = asset.optString("digest").removePrefix("sha256:").takeIf { it.matches(Regex("[a-fA-F0-9]{64}")) }
                }
                if ((name.endsWith(".sha256", true) || name.endsWith(".sha256sum", true) || name.contains("checksum", true)) && checksumUrl == null) {
                    checksumUrl = url
                }
            }

            val apk = apkUrl ?: continue
            if (digest == null && checksumUrl != null) {
                val checksumText = requestText(checksumUrl)
                digest = Regex("[a-fA-F0-9]{64}").find(checksumText)?.value
            }
            val verifiedDigest = digest ?: continue
            candidates += BluvaRelease(
                tag = tag,
                version = version,
                notes = release.optString("body").take(5000).ifBlank { "Actualización de Bluva." },
                apkUrl = apk,
                sha256 = verifiedDigest.lowercase(),
                pageUrl = release.optString("html_url")
            )
        }

        return candidates.maxWithOrNull { left, right -> compareVersions(left.version, right.version) }
    }

    fun downloadAndVerify(context: Context, release: BluvaRelease): File {
        val directory = File(context.filesDir, "updates").apply { mkdirs() }
        val destination = File(directory, "Bluva-${release.version}.apk")
        val connection = URL(release.apkUrl).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.setRequestProperty("User-Agent", "Bluva-Android-Updater")
            connection.connect()
            if (connection.responseCode !in 200..299) error("No se pudo descargar la actualización.")
            connection.inputStream.use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            }
        } finally {
            connection.disconnect()
        }

        val actualDigest = MessageDigest.getInstance("SHA-256")
            .digest(destination.readBytes())
            .joinToString("") { "%02x".format(it) }
        if (!actualDigest.equals(release.sha256, ignoreCase = true)) {
            destination.delete()
            error("La verificación de seguridad falló. No se instalará este archivo.")
        }
        return destination
    }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    private fun requestJson(url: String): String = requestText(url)

    private fun requestText(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 12000
            connection.readTimeout = 20000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("User-Agent", "Bluva-Android-Updater")
            connection.connect()
            if (connection.responseCode !in 200..299) error("No se pudo consultar GitHub (${connection.responseCode}).")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun compareVersions(first: String, second: String): Int {
        fun parts(value: String): Pair<List<Int>, String?> {
            val clean = value.substringBefore("+")
            val core = clean.substringBefore("-")
            val suffix = clean.substringAfter("-", "").takeIf { it.isNotBlank() }
            return core.split(".").map { it.toIntOrNull() ?: 0 } to suffix
        }
        val (a, aSuffix) = parts(first)
        val (b, bSuffix) = parts(second)
        for (index in 0 until maxOf(a.size, b.size)) {
            val comparison = (a.getOrElse(index) { 0 }).compareTo(b.getOrElse(index) { 0 })
            if (comparison != 0) return comparison
        }
        if (aSuffix == null && bSuffix != null) return 1
        if (aSuffix != null && bSuffix == null) return -1
        if (aSuffix == null || bSuffix == null) return 0
        val aParts = aSuffix.split(".")
        val bParts = bSuffix.split(".")
        for (index in 0 until maxOf(aParts.size, bParts.size)) {
            if (index >= aParts.size) return -1
            if (index >= bParts.size) return 1
            val left = aParts[index]
            val right = bParts[index]
            val leftNumber = left.toLongOrNull()
            val rightNumber = right.toLongOrNull()
            val comparison = when {
                leftNumber != null && rightNumber != null -> leftNumber.compareTo(rightNumber)
                leftNumber != null -> -1
                rightNumber != null -> 1
                else -> left.compareTo(right)
            }
            if (comparison != 0) return comparison
        }
        return 0
    }
}
