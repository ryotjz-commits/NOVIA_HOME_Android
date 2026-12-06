package com.noviahome.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class NoviaApi(base: String) {
    var baseUrl: String = base.trim().trimEnd('/')

    private suspend fun request(path: String, fields: Map<String, String> = emptyMap(), post: Boolean = false): JSONObject = withContext(Dispatchers.IO) {
        val conn = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4500
            readTimeout = 5500
            useCaches = false
            setRequestProperty("Accept", "application/json")
            if (post || fields.isNotEmpty()) {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                val body = fields.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
                outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("HTTP $code: ${runCatching { JSONObject(text).optString("error", text) }.getOrDefault(text)}")
            if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally { conn.disconnect() }
    }
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    suspend fun state() = request("/api/state")
    suspend fun health() = request("/api/system/health")
    suspend fun setRelay(ch: Int, on: Boolean) = request("/api/set", mapOf("ch" to "$ch", "state" to if (on) "1" else "0"))
    suspend fun mode(mode: String) = request("/api/mode", mapOf("mode" to mode))
    suspend fun timer(ch: Int, minutes: Int) = request("/api/timer", mapOf("ch" to "$ch", "minutes" to "$minutes"))
    suspend fun schedule(ch: Int, enabled: Boolean, on: Int, off: Int) = request("/api/schedule", mapOf("ch" to "$ch", "enabled" to if (enabled) "1" else "0", "on" to "$on", "off" to "$off"))
    suspend fun wifiConfig() = request("/api/wifi/config")
    suspend fun saveWifi(ssid: String, pass: String) = request("/savewifi", mapOf("ssid" to ssid, "pass" to pass))
    suspend fun forgetWifi() = request("/api/wifi/forget", post = true)
    suspend fun scanStart() = request("/api/scan")
    suspend fun scanStatus() = request("/api/scan/status")
    suspend fun deviceConfig() = request("/api/device/config")
    suspend fun saveDevice(name: String) = request("/api/device/config", mapOf("name" to name))
    suspend fun blynkConfig() = request("/api/blynk/config")
    suspend fun saveBlynk(id: String, name: String, token: String) = request("/api/blynk/config", mapOf("templateId" to id, "templateName" to name, "token" to token))
    suspend fun clearBlynk() = request("/api/blynk/clear", post = true)
    suspend fun saveAp(ssid: String, pass: String) = request("/saveap", mapOf("ssid" to ssid, "pass" to pass))
}

fun JSONObject.intArray(key: String, size: Int = 4): List<Int> = (optJSONArray(key) ?: JSONArray()).let { a -> (0 until size).map { a.optInt(it, 0) } }
fun JSONObject.boolArray(key: String, size: Int = 4): List<Boolean> = (optJSONArray(key) ?: JSONArray()).let { a -> (0 until size).map { a.optBoolean(it, false) } }
