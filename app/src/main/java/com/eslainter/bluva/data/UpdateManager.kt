package com.eslainter.bluva.data

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class BluvaRelease(
    val tag: String,
    val version: String,
    val versionCode: Long,
    val notes: String,
    val apkUrl: String,
    val sha256: String,
    val pageUrl: String
)

object UpdateManager {
    private const val UPDATE_INFO_URL =
        "https://raw.githubusercontent.com/IEslainter/Bluva/bluva-updates/version.json"

    fun findUpdate(context: Context, channel: String): BluvaRelease? {
        val info = JSONObject(requestText(UPDATE_INFO_URL))
        val remoteChannel = info.optString("channel", "estable")
        if (channel == "estable" && remoteChannel != "estable") return null

        val remoteCode = info.optLong("versionCode", 0L)
        val installedCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
        }
        if (remoteCode <= installedCode) return null

        val version = info.optString("versionName")
        val apkUrl = info.optString("apkUrl")
        val sha256 = info.optString("sha256").lowercase()
        require(version.isNotBlank() && apkUrl.startsWith("https://") &&
            sha256.matches(Regex("[a-f0-9]{64}"))) {
            "La información de actualización no es válida."
        }

        return BluvaRelease(
            tag = "ci-$version",
            version = version,
            versionCode = remoteCode,
            notes = info.optString("notes").ifBlank { "Actualización de Bluva." },
            apkUrl = apkUrl,
            sha256 = sha256,
            pageUrl = "https://github.com/IEslainter/Bluva/tree/bluva-updates"
        )
    }

    fun downloadAndVerify(context: Context, release: BluvaRelease): File {
        val directory = File(context.filesDir, "updates").apply { mkdirs() }
        val destination = File(directory, "Bluva-${release.version}.apk")
        val connection = URL(release.apkUrl).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15000
            connection.readTimeout = 60000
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

    private fun requestText(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 12000
            connection.readTimeout = 20000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Bluva-Android-Updater")
            connection.connect()
            if (connection.responseCode !in 200..299) {
                error("No se pudo consultar el servidor de actualizaciones (${connection.responseCode}).")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
