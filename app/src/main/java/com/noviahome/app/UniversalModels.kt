package com.noviahome.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class EspDevice(
    val id: String,
    val name: String,
    val baseUrl: String,
    val protocol: String = "NOVIA_REST",
    val isDefault: Boolean = false
)

data class DashboardComponent(
    val id: String,
    val deviceId: String,
    val title: String,
    val type: String,
    val channel: Int = 1,
    val unit: String = "",
    val enabled: Boolean = true,
    val size: Int = 1
)

class UniversalRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("novia_universal", Context.MODE_PRIVATE)

    fun devices(): List<EspDevice> {
        val raw = prefs.getString("devices", null)
        if (raw.isNullOrBlank()) {
            val legacyBase = contextLegacyBase()
            val first = EspDevice("novia-main", "NOVIA HOME", legacyBase, "NOVIA_REST", true)
            saveDevices(listOf(first))
            return listOf(first)
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                EspDevice(o.optString("id"), o.optString("name"), o.optString("baseUrl"), o.optString("protocol", "NOVIA_REST"), o.optBoolean("isDefault"))
            }
        }.getOrDefault(emptyList())
    }

    private fun contextLegacyBase(): String = prefs.getString("legacy_base", null)
        ?: context.getSharedPreferences("novia", Context.MODE_PRIVATE).getString("base", "http://192.168.4.1")
        ?: "http://192.168.4.1"

    fun saveDevices(items: List<EspDevice>) {
        val arr = JSONArray()
        items.forEach { d -> arr.put(JSONObject().put("id", d.id).put("name", d.name).put("baseUrl", d.baseUrl).put("protocol", d.protocol).put("isDefault", d.isDefault)) }
        prefs.edit().putString("devices", arr.toString()).apply()
    }

    fun components(deviceId: String): List<DashboardComponent> {
        val key = "components_$deviceId"
        val raw = prefs.getString(key, null)
        if (raw.isNullOrBlank()) {
            val defaults = (1..4).mapIndexed { i, ch -> DashboardComponent(UUID.randomUUID().toString(), deviceId, listOf("Lampu Depan", "Lampu Tengah", "Lampu Kamar", "Kipas Angin")[i], "RELAY", ch) }
            saveComponents(deviceId, defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                DashboardComponent(o.optString("id"), deviceId, o.optString("title"), o.optString("type"), o.optInt("channel", 1), o.optString("unit"), o.optBoolean("enabled", true), o.optInt("size", 1))
            }
        }.getOrDefault(emptyList())
    }

    fun saveComponents(deviceId: String, items: List<DashboardComponent>) {
        val arr = JSONArray()
        items.forEach { c -> arr.put(JSONObject().put("id", c.id).put("title", c.title).put("type", c.type).put("channel", c.channel).put("unit", c.unit).put("enabled", c.enabled).put("size", c.size)) }
        prefs.edit().putString("components_$deviceId", arr.toString()).apply()
    }

    fun theme(): String = prefs.getString("theme", null) ?: context.getSharedPreferences("novia", Context.MODE_PRIVATE).getString("theme", "Ocean Light") ?: "Ocean Light"
    fun saveTheme(value: String) { prefs.edit().putString("theme", value).apply() }
    fun saveLegacyBase(value: String) { prefs.edit().putString("legacy_base", value).apply() }
}
