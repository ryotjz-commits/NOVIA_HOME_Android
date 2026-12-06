package com.noviahome.app

import org.json.JSONObject
import java.util.UUID

/** A controller registered in NOVIA HOME. */
data class EspDevice(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val baseUrl: String,
    val protocol: DeviceProtocol = DeviceProtocol.NOVIA_REST,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun normalized(): EspDevice = copy(
        name = name.trim().ifBlank { "ESP Device" },
        baseUrl = normalizeBaseUrl(baseUrl)
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("baseUrl", baseUrl)
        put("protocol", protocol.name)
        put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(json: JSONObject): EspDevice? {
            val id = json.optString("id").takeIf { it.isNotBlank() } ?: return null
            val url = json.optString("baseUrl").takeIf { it.isNotBlank() } ?: return null
            val protocol = runCatching {
                DeviceProtocol.valueOf(json.optString("protocol", DeviceProtocol.NOVIA_REST.name))
            }.getOrDefault(DeviceProtocol.NOVIA_REST)
            return EspDevice(
                id = id,
                name = json.optString("name", "ESP Device"),
                baseUrl = normalizeBaseUrl(url),
                protocol = protocol,
                createdAt = json.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }
}

/** Communication type is explicit so new adapters can be added without changing device storage. */
enum class DeviceProtocol {
    NOVIA_REST,
    GENERIC_REST,
    MQTT
}

fun normalizeBaseUrl(raw: String): String {
    var value = raw.trim().trimEnd('/')
    if (value.isNotBlank() && !value.startsWith("http://", true) && !value.startsWith("https://", true)) {
        value = "http://$value"
    }
    return value
}
