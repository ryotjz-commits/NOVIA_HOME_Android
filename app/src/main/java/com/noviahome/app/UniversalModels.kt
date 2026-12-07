package com.noviahome.app

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class EspDevice(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String = "",
    val protocol: String = "NOVIA_REST",
    val isDefault: Boolean = false
) {
    val isRemoteHttps: Boolean
        get() = baseUrl.trim().startsWith("https://", ignoreCase = true)
}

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
    // Endpoint dan API key disimpan terenkripsi di SharedPreferences Android Keystore.
    private val prefs: SharedPreferences = createSecurePreferences(context)

    private fun createSecurePreferences(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        val secure = EncryptedSharedPreferences.create(
            context,
            "novia_universal_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        // Migrasi data lama satu kali dari SharedPreferences biasa.
        val legacy = context.getSharedPreferences("novia_universal", Context.MODE_PRIVATE)
        if (secure.all.isEmpty() && legacy.all.isNotEmpty()) {
            val editor = secure.edit()
            legacy.all.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
            if (editor.commit()) legacy.edit().clear().apply()
        }
        return secure
    }

    fun devices(): List<EspDevice> {
        val raw = prefs.getString("devices", null)
        if (raw.isNullOrBlank()) {
            val legacyBase = contextLegacyBase()
            val first = EspDevice(
                id = "novia-main",
                name = "NOVIA HOME",
                baseUrl = legacyBase,
                apiKey = "",
                protocol = "NOVIA_REST",
                isDefault = true
            )
            saveDevices(listOf(first))
            return listOf(first)
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                EspDevice(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    name = o.optString("name", "NOVIA Device"),
                    baseUrl = o.optString("baseUrl", "http://192.168.4.1"),
                    apiKey = o.optString("apiKey", ""),
                    protocol = o.optString("protocol", "NOVIA_REST"),
                    isDefault = o.optBoolean("isDefault", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun contextLegacyBase(): String = prefs.getString("legacy_base", null)
        ?: context.getSharedPreferences("novia", Context.MODE_PRIVATE).getString("base", "http://192.168.4.1")
        ?: "http://192.168.4.1"

    fun saveDevices(items: List<EspDevice>) {
        val arr = JSONArray()
        items.forEach { d ->
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("name", d.name)
                    .put("baseUrl", d.baseUrl.trim().trimEnd('/'))
                    .put("apiKey", d.apiKey.trim())
                    .put("protocol", d.protocol)
                    .put("isDefault", d.isDefault)
            )
        }
        prefs.edit().putString("devices", arr.toString()).apply()
    }

    fun activeDeviceId(): String? = prefs.getString("active_device_id", null)
    fun saveActiveDeviceId(id: String) {
        prefs.edit().putString("active_device_id", id).apply()
    }

    fun isSidebarExpanded(): Boolean = prefs.getBoolean("sidebar_expanded", false)
    fun saveSidebarExpanded(expanded: Boolean) {
        prefs.edit().putBoolean("sidebar_expanded", expanded).apply()
    }

    fun components(deviceId: String): List<DashboardComponent> {
        val key = "components_$deviceId"
        val raw = prefs.getString(key, null)
        if (raw.isNullOrBlank()) {
            val defaults = (1..4).mapIndexed { i, ch ->
                DashboardComponent(
                    id = UUID.randomUUID().toString(),
                    deviceId = deviceId,
                    title = listOf("Lampu Depan", "Lampu Tengah", "Lampu Kamar", "Kipas Angin")[i],
                    type = "RELAY",
                    channel = ch
                )
            }
            saveComponents(deviceId, defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                DashboardComponent(
                    id = o.optString("id"),
                    deviceId = deviceId,
                    title = o.optString("title"),
                    type = o.optString("type"),
                    channel = o.optInt("channel", 1),
                    unit = o.optString("unit"),
                    enabled = o.optBoolean("enabled", true),
                    size = o.optInt("size", 1)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveComponents(deviceId: String, items: List<DashboardComponent>) {
        val arr = JSONArray()
        items.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("title", c.title)
                    .put("type", c.type)
                    .put("channel", c.channel)
                    .put("unit", c.unit)
                    .put("enabled", c.enabled)
                    .put("size", c.size)
            )
        }
        prefs.edit().putString("components_$deviceId", arr.toString()).apply()
    }

    fun theme(): String = prefs.getString("theme", null)
        ?: context.getSharedPreferences("novia", Context.MODE_PRIVATE).getString("theme", "Midnight")
        ?: "Midnight"

    fun saveTheme(value: String) {
        prefs.edit().putString("theme", value).apply()
    }

    fun saveLegacyBase(value: String) {
        prefs.edit().putString("legacy_base", value).apply()
    }
}
