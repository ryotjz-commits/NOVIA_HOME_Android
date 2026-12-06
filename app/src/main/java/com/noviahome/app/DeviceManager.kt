package com.noviahome.app

import android.content.Context

/** Coordinates the registry and keeps an independent API client for each ESP. */
class DeviceManager(context: Context) {
    private val repository = DeviceRepository(context)
    private val apiClients = mutableMapOf<String, NoviaApi>()

    fun devices(): List<EspDevice> = repository.getDevices()

    fun activeDevice(): EspDevice? = repository.getActiveDevice()

    fun addOrUpdate(device: EspDevice): EspDevice {
        val saved = repository.saveDevice(device)
        apiClients.remove(saved.id)
        return saved
    }

    fun remove(deviceId: String) {
        repository.removeDevice(deviceId)
        apiClients.remove(deviceId)
    }

    fun select(deviceId: String): EspDevice? {
        repository.setActiveDevice(deviceId)
        return repository.getActiveDevice()
    }

    /** Returns a separate NoviaApi instance for the selected device; never shares baseUrl state. */
    fun apiFor(device: EspDevice): NoviaApi {
        val normalized = device.normalized()
        val cached = apiClients[normalized.id]
        if (cached != null && cached.baseUrl == normalized.baseUrl) return cached
        return NoviaApi(normalized.baseUrl).also { apiClients[normalized.id] = it }
    }

    fun activeApi(): NoviaApi? = activeDevice()?.let(::apiFor)
}
