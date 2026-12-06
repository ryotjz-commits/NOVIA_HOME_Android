package com.noviahome.app

import android.content.Context
import org.json.JSONArray

/** Local device registry backed by the app's existing SharedPreferences. */
class DeviceRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun getDevices(): List<EspDevice> {
        val raw = prefs.getString(KEY_DEVICES, null)
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    EspDevice.fromJson(array.optJSONObject(index) ?: continue)?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun getActiveDeviceId(): String? = prefs.getString(KEY_ACTIVE_DEVICE, null)

    @Synchronized
    fun getActiveDevice(): EspDevice? {
        val devices = getDevices()
        val activeId = getActiveDeviceId()
        return devices.firstOrNull { it.id == activeId } ?: devices.firstOrNull()
    }

    @Synchronized
    fun saveDevice(device: EspDevice): EspDevice {
        val normalized = device.normalized()
        require(normalized.baseUrl.isNotBlank()) { "Alamat perangkat belum diisi" }
        val devices = getDevices().toMutableList()
        val index = devices.indexOfFirst { it.id == normalized.id }
        if (index >= 0) devices[index] = normalized else devices.add(normalized)
        persist(devices)
        if (getActiveDeviceId().isNullOrBlank()) setActiveDevice(normalized.id)
        return normalized
    }

    @Synchronized
    fun removeDevice(deviceId: String) {
        val remaining = getDevices().filterNot { it.id == deviceId }
        persist(remaining)
        if (getActiveDeviceId() == deviceId) {
            prefs.edit().putString(KEY_ACTIVE_DEVICE, remaining.firstOrNull()?.id).apply()
        }
    }

    @Synchronized
    fun setActiveDevice(deviceId: String) {
        require(getDevices().any { it.id == deviceId }) { "Perangkat tidak ditemukan" }
        prefs.edit().putString(KEY_ACTIVE_DEVICE, deviceId).apply()
    }

    @Synchronized
    private fun persist(devices: List<EspDevice>) {
        val array = JSONArray()
        devices.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_DEVICES, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "novia_devices"
        private const val KEY_DEVICES = "registered_devices"
        private const val KEY_ACTIVE_DEVICE = "active_device_id"
    }
}
