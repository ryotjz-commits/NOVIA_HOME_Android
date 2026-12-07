package com.noviahome.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** HTTP client untuk firmware NOVIA. Satu instance digunakan untuk satu perangkat aktif. */
class NoviaApi(
    base: String,
    apiKey: String = ""
) {
    @Volatile var baseUrl: String = normalizeBaseUrl(base)
        set(value) { field = normalizeBaseUrl(value) }

    @Volatile var token: String = apiKey.trim()

    val isHttpsRemote: Boolean
        get() = baseUrl.startsWith("https://", ignoreCase = true)

    companion object {
        fun normalizeBaseUrl(raw: String): String {
            val cleaned = raw.trim().trimEnd('/')
            require(cleaned.isNotBlank()) { "Alamat perangkat belum diisi" }
            val withScheme = when {
                cleaned.startsWith("https://", true) || cleaned.startsWith("http://", true) -> cleaned
                isLocalHostOrIp(cleaned) -> "http://$cleaned"
                else -> "https://$cleaned"
            }
            val url = URL(withScheme)
            require(url.protocol == "http" || url.protocol == "https") { "Protokol harus HTTP atau HTTPS" }
            require(url.host.isNotBlank() && url.userInfo == null) { "URL perangkat tidak valid" }
            require(url.query == null && url.ref == null) { "URL dasar tidak boleh berisi query atau fragment" }
            // Domain publik tidak boleh memakai HTTP; HTTP hanya untuk host/IP privat.
            if (url.protocol.equals("http", true) && !isLocalHostOrIp(url.host)) {
                return "https://${url.authority}${url.path.orEmpty()}".trimEnd('/')
            }
            return withScheme
        }

        private fun isLocalHostOrIp(host: String): Boolean {
            val value = host.substringBefore('/').substringBefore(':').lowercase()
            return value == "localhost" || value == "127.0.0.1" || value == "0.0.0.0" ||
                value.startsWith("192.168.") || value.startsWith("10.") ||
                value.matches(Regex("172\\.(1[6-9]|2[0-9]|3[01])\\..+")) ||
                value.endsWith(".local")
        }
    }

    private suspend fun request(
        path: String,
        fields: Map<String, String> = emptyMap(),
        post: Boolean = false
    ): JSONObject = withContext(Dispatchers.IO) {
        require(path.startsWith('/') && !path.startsWith("//")) { "Path API tidak valid" }
        val conn = (URL(baseUrl + path).openConnection() as HttpURLConnection)
        try {
            conn.connectTimeout = if (isHttpsRemote) 10_000 else 5_000
            conn.readTimeout = if (isHttpsRemote) 12_000 else 6_000
            conn.useCaches = false
            // Jangan mengikuti redirect: mencegah header API key terkirim ke host lain.
            conn.instanceFollowRedirects = false
            conn.requestMethod = if (post || fields.isNotEmpty()) "POST" else "GET"
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "NOVIA-HOME-Android/1.1")

            if (token.isNotBlank()) {
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.setRequestProperty("X-API-Key", token)
            }

            if (conn.requestMethod == "POST") {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                val body = fields.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code == 301 || code == 302 || code == 307 || code == 308) {
                throw IllegalStateException("Server mengalihkan URL (HTTP $code). Periksa URL endpoint HTTPS secara langsung.")
            }
            if (code == 401 || code == 403) {
                throw IllegalStateException("Akses ditolak (HTTP $code). Periksa API Key dan konfigurasi autentikasi pada server/ESP32.")
            }
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(responseText).optString("error", responseText) }
                    .getOrDefault(responseText)
                throw IllegalStateException("HTTP $code: ${detail.ifBlank { "Respons server kosong" }}")
            }
            if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
        } finally {
            conn.disconnect()
        }
    }

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")

    suspend fun state() = request("/api/state")
    suspend fun health() = request("/api/system/health")
    suspend fun setRelay(ch: Int, on: Boolean) = request("/api/set", mapOf("ch" to "$ch", "state" to if (on) "1" else "0"))
    suspend fun mode(mode: String) = request("/api/mode", mapOf("mode" to mode))
    suspend fun timer(ch: Int, minutes: Int) = request("/api/timer", mapOf("ch" to "$ch", "minutes" to "$minutes"))
    suspend fun schedule(ch: Int, enabled: Boolean, on: Int, off: Int) = request(
        "/api/schedule", mapOf("ch" to "$ch", "enabled" to if (enabled) "1" else "0", "on" to "$on", "off" to "$off")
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
        "/api/blynk/config", mapOf("templateId" to id, "templateName" to name, "token" to token)
    )
    suspend fun clearBlynk() = request("/api/blynk/clear", post = true)
    suspend fun saveAp(ssid: String, pass: String) = request("/saveap", mapOf("ssid" to ssid, "pass" to pass))
}

fun JSONObject.intArray(key: String, size: Int = 4): List<Int> =
    (optJSONArray(key) ?: JSONArray()).let { array -> (0 until size).map { array.optInt(it, 0) } }

fun JSONObject.boolArray(key: String, size: Int = 4): List<Boolean> =
    (optJSONArray(key) ?: JSONArray()).let { array -> (0 until size).map { array.optBoolean(it, false) } }
