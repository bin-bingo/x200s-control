package com.x200s.smartgov.control.core

import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class OtaInfo(
    val channel: String = "stable",
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0L,
    val notes: String = "",
)

object OtaClient {
    const val DEFAULT_URL = "https://raw.githubusercontent.com/bin-bingo/x200s-control/main/update.json"
    const val CHANNEL_STABLE = "stable"
    const val CHANNEL_BETA = "beta"

    fun fetch(url: String, channel: String = CHANNEL_STABLE): OtaInfo = parseManifest(readText(url), channel)

    fun readText(url: String): String {
        val conn = open(url)
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseManifest(text: String, channel: String): OtaInfo {
        val root = JSONObject(text)
        val section = root.optJSONObject(channel)
            ?: root.optJSONObject("channels")?.optJSONObject(channel)
            ?: if (root.has("versionCode")) root else null
            ?: throw IOException("update.json 没有 $channel 渠道")
        val versionCode = section.optInt("versionCode", 0)
        val versionName = section.optString("versionName", "")
        val apkUrl = section.optString("apkUrl", "")
        if (versionCode <= 0 || versionName.isBlank() || apkUrl.isBlank()) throw IOException("update.json 缺少版本信息")
        return OtaInfo(
            channel = channel,
            versionCode = versionCode,
            versionName = versionName,
            apkUrl = apkUrl,
            sha256 = section.optString("sha256", "").lowercase(),
            sizeBytes = section.optLong("sizeBytes", 0L),
            notes = section.optString("notes", ""),
        )
    }

    fun isNewer(currentVersionCode: Int, info: OtaInfo): Boolean = info.versionCode > currentVersionCode

    fun download(url: String, dest: File, expectedSha256: String): File {
        val conn = open(url)
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            dest.parentFile?.mkdirs()
            conn.inputStream.use { input -> FileOutputStream(dest).use { out -> input.copyTo(out) } }
        } finally {
            conn.disconnect()
        }
        val actual = sha256Hex(dest.readBytes())
        val expected = expectedSha256.lowercase()
        if (expected.isNotBlank() && actual != expected) {
            dest.delete()
            throw IOException("SHA256 校验失败")
        }
        return dest
    }

    internal fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "X200sControl-OTA")
            setRequestProperty("Accept", "application/json, application/octet-stream, */*")
        }
}
