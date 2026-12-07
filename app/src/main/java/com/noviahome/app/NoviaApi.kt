package com.noviahome.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

class NoviaApi(
    base: String,
    apiKey: String = ""
) {
    var baseUrl: String = normalizeBaseUrl(base)
    var token: String = apiKey.trim()

    val isHttpsRemote: Boolean
        get() = baseUrl.startsWith("https://", ignoreCase = true)

    companion object {
        fun normalizeBaseUrl(raw: String): String {
            val cleaned = raw.trim().trimEnd('/')
            if (cleaned.isBlank()) return "http://192.168.4.1"
            return if (cleaned.startsWith("http://", ignoreCase = true) ||
                cleaned.startsWith("https://", ignoreCase = true)
            ) {
                cleaned
            } else {
                // Otomatis pakai https jika berupa domain publik, http jika IP lokal
                val isLocalIp = cleaned.startsWith("192.168.") ||
                    cleaned.startsWith("10.") ||
                    cleaned.startsWith("172.") ||
                    cleaned.startsWith("localhost")
                if (isLocalIp) "http://$cleaned" else "https://$cleaned"
            }
        }
    }

    private suspend fun request(
        path: String,
        fields: Map<String, String> = emptyMap(),
        post: Boolean = false
    ): JSONObject = withContext(Dispatchers.IO) {
        val fullUrl = URL(baseUrl + path)
        val conn = (fullUrl.openConnection() as HttpURLConnection).apply {
            // Remote HTTPS lewat internet butuh timeout sedikit lebih longgar dibanding LAN
            connectTimeout = if (isHttpsRemote) 8000 else 4500
            readTimeout = if (isHttpsRemote) 10000 else 5500
            useCaches = false
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NOVIA-HOME-Android/2.1")

            if (token.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("X-API-Key", token)
            }

            if (post || fields.isNotEmpty()) {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                val body = fields.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
                outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
        }

        if (conn is HttpsURLConnection) {
            // Mengandalkan TrustManager bawaan Android untuk sertifikat SSL valid (Cloudflare, Let's Encrypt, DuckDNS)
            conn.setRequestProperty("X-Forwarded-Proto", "https")
        }

        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code == 401 || code == 403) {
                throw IllegalStateException("Akses ditolak (HTTP $code): Periksa API Key / Token perangkat")
            }
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: ${runCatching { JSONObject(text).optString("error", text) }.getOrDefault(text)}")
            }
            if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    suspend fun state() = request("/api/state")
    suspend fun health() = request("/api/system/health")
    suspend fun setRelay(ch: Int, on: Boolean) = request("/api/set", mapOf("ch" to "$ch", "state" to if (on) "1" else "0"))
    suspend fun mode(mode: String) = request("/api/mode", mapOf("mode" to mode))
    suspend fun timer(ch: Int, minutes: Int) = request("/api/timer", mapOf("ch" to "$ch", "minutes" to "$minutes"))
    suspend fun schedule(ch: Int, enabled: Boolean, on: Int, off: Int) = request(
        "/api/schedule",
        mapOf("ch" to "$ch", "enabled" to if (enabled) "1" else "0", "on" to "$on", "off" to "$off")
    )
    suspend fun wifiConfig() = request("/api/wifi/config")
    suspend fun saveWifi(ssid: String, pass: String) = request("/savewifi", mapOf("ssid" to ssid, "pass" to pass))
    suspend fun forgetWifi() = request("/api/wifi/forget", post = true)
    suspend fun scanStart() = request("/api/scan")
    suspend fun scanStatus() = request("/api/scan/status")
    suspend fun deviceConfig() = request("/api/device/config")
    suspend fun saveDevice(name: String) = request("/api/device/config", mapOf("name" to name))
    suspend fun blynkConfig() = request("/api/blynk/config")
    suspend fun saveBlynk(id: String, name: String, token: String) = request(
        "/api/blynk/config",
        mapOf("templateId" to id, "templateName" to name, "token" to token)
    )
    suspend fun clearBlynk() = request("/api/blynk/clear", post = true)
    suspend fun saveAp(ssid: String, pass: String) = request("/saveap", mapOf("ssid" to ssid, "pass" to pass))
}

fun JSONObject.intArray(key: String, size: Int = 4): List<Int> =
    (optJSONArray(key) ?: JSONArray()).let { a -> (0 until size).map { a.optInt(it, 0) } }

fun JSONObject.boolArray(key: String, size: Int = 4): List<Boolean> =
    (optJSONArray(key) ?: JSONArray()).let { a -> (0 until size).map { a.optBoolean(it, false) } }
    
