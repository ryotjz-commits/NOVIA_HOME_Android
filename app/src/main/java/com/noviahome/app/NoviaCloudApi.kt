package com.noviahome.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Client resmi NOVIA HOME Cloudflare Worker API (JSON + Bearer session). */
class NoviaCloudApi(
    baseUrl: String = DEFAULT_BASE_URL,
    @Volatile var sessionToken: String = ""
) {
    val base: String = baseUrl.trim().trimEnd('/')

    companion object {
        const val DEFAULT_BASE_URL = "https://novia-home-api.ryo-tjz.workers.dev"
    }

    private suspend fun request(path: String, body: JSONObject? = null, auth: Boolean = true): JSONObject =
        withContext(Dispatchers.IO) {
            require(path.startsWith('/') && !path.startsWith("//")) { "Path Cloud API tidak valid" }
            val connection = (URL(base + path).openConnection() as HttpURLConnection)
            try {
                connection.connectTimeout = 10000
                connection.readTimeout = 12000
                connection.useCaches = false
                connection.instanceFollowRedirects = false
                connection.requestMethod = if (body == null) "GET" else "POST"
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "NOVIA-HOME-Android/2.0")
                if (auth && sessionToken.isNotBlank()) {
                    connection.setRequestProperty("Authorization", "Bearer $sessionToken")
                }
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code in listOf(301, 302, 307, 308)) throw IllegalStateException("Cloud API mengalihkan URL; periksa alamat Worker")
                val result = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                if (code == 401 || code == 403) throw IllegalStateException("Sesi Cloud tidak valid atau kedaluwarsa. Silakan login kembali.")
                if (code !in 200..299 || result.optBoolean("success") == false) {
                    throw IllegalStateException(result.optString("error").ifBlank { "Cloud API HTTP $code" })
                }
                result
            } finally { connection.disconnect() }
        }

    suspend fun login(username: String, password: String): JSONObject {
        require(username.isNotBlank() && password.isNotBlank()) { "Username dan password wajib diisi" }
        val response = request("/api/auth/login", JSONObject().put("username", username.trim()).put("password", password), auth = false)
        val token = response.optString("token")
        require(token.isNotBlank()) { "Server tidak mengembalikan token sesi" }
        sessionToken = token
        return response
    }

    suspend fun me() = request("/api/auth/me")
    suspend fun logout(): JSONObject = try { request("/api/auth/logout", JSONObject()) } finally { sessionToken = "" }
    suspend fun status() = request("/api/status")
    suspend fun control(channel: Int, on: Boolean): JSONObject {
        require(channel in 0..3) { "Channel harus 0 sampai 3" }
        return request("/api/control", JSONObject().put("channel", channel).put("value", if (on) 1 else 0))
    }
    suspend fun timers() = request("/api/timers")
    suspend fun timer(channel: Int, minutes: Int) = request("/api/timer", JSONObject().put("channel", channel).put("minutes", minutes))
    suspend fun schedules() = request("/api/schedules")
    suspend fun schedule(channel: Int, enabled: Boolean, onTime: String, offTime: String, weekdayMask: Int = 127, name: String = "") =
        request("/api/schedule", JSONObject().put("channel", channel).put("enabled", if (enabled) 1 else 0)
            .put("on_time", onTime).put("off_time", offTime).put("weekday_mask", weekdayMask).put("name", name))

    /** Konversi payload Cloud menjadi bentuk relay yang mudah dipakai UI Android. */
    fun toDashboardState(cloud: JSONObject): JSONObject {
        val channels = cloud.optJSONObject("channels") ?: JSONObject()
        val outputs = org.json.JSONArray()
        for (index in 0..3) outputs.put(if (channels.isNull("V$index")) 0 else channels.optInt("V$index", 0))
        return JSONObject().put("channels", outputs)
            .put("timers", org.json.JSONArray().put(0).put(0).put(0).put(0))
            .put("usageSeconds", org.json.JSONArray().put(0).put(0).put(0).put(0))
            .put("scheduleEnabled", org.json.JSONArray().put(false).put(false).put(false).put(false))
            .put("scheduleOn", org.json.JSONArray().put(0).put(0).put(0).put(0))
            .put("scheduleOff", org.json.JSONArray().put(0).put(0).put(0).put(0))
            .put("active", (0..3).count { channels.optInt("V$it", 0) == 1 })
            .put("wifi", false).put("blynk", cloud.optBoolean("deviceOnline", false))
            .put("ip", "Cloud / Blynk").put("mode", "MANUAL")
            .put("deviceOnline", cloud.optBoolean("deviceOnline", false))
            .put("connectionStatus", cloud.optString("connectionStatus", "UNKNOWN"))
            .put("cloud", true).put("checkedAt", cloud.optString("checkedAt"))
    }
}
