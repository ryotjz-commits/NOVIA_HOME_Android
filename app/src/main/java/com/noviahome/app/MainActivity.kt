package com.noviahome.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.view.View
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var connectivityManager: ConnectivityManager

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                // ESP32 AP biasanya tidak menyediakan internet. Paksa trafik aplikasi
                // tetap melewati Wi-Fi lokal, bukan dialihkan ke data seluler.
                connectivityManager.bindProcessToNetwork(network)
            }
        }

        override fun onLost(network: Network) {
            bindToAvailableWifi()
        }
    }

    private fun bindToAvailableWifi() {
        val wifiNetwork = connectivityManager.allNetworks.firstOrNull { network ->
            connectivityManager.getNetworkCapabilities(network)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
        if (wifiNetwork != null) {
            connectivityManager.bindProcessToNetwork(wifiNetwork)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveMode()
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        runCatching {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager.registerNetworkCallback(request, wifiCallback)
        }
        bindToAvailableWifi()

        val prefs = getSharedPreferences("novia", Context.MODE_PRIVATE)
        val savedTheme = prefs.getString("theme", "Ocean Light") ?: "Ocean Light"
        setContent {
            var selectedTheme by remember { mutableStateOf(savedTheme) }
            NoviaTheme(selectedTheme) {
                NoviaApp(
                    initialBase = prefs.getString("base", "http://192.168.4.1") ?: "http://192.168.4.1",
                    saveBase = { prefs.edit().putString("base", it).apply() },
                    selectedTheme = selectedTheme,
                    onThemeChange = {
                        selectedTheme = it
                        prefs.edit().putString("theme", it).apply()
                    }
                )
            }
        }
    }

    private fun enableImmersiveMode() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveMode()
    }

    override fun onResume() {
        super.onResume()
        if (::connectivityManager.isInitialized) bindToAvailableWifi()
    }

    override fun onDestroy() {
        if (::connectivityManager.isInitialized) {
            runCatching { connectivityManager.unregisterNetworkCallback(wifiCallback) }
            connectivityManager.bindProcessToNetwork(null)
        }
        super.onDestroy()
    }
}

@Composable
private fun NoviaTheme(themeName: String, content: @Composable () -> Unit) {
    val colors = when (themeName) {
        "Midnight" -> darkColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFF9FC5FF),
            secondary = androidx.compose.ui.graphics.Color(0xFFB8C9E5),
            background = androidx.compose.ui.graphics.Color(0xFF101827),
            surface = androidx.compose.ui.graphics.Color(0xFF1B2638)
        )
        "Nature" -> lightColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFF52745B),
            secondary = androidx.compose.ui.graphics.Color(0xFF78927A),
            background = androidx.compose.ui.graphics.Color(0xFFF1F5EF),
            surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
        )
        "Champagne" -> lightColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFF8A6745),
            secondary = androidx.compose.ui.graphics.Color(0xFFAA8C6B),
            background = androidx.compose.ui.graphics.Color(0xFFF7F1E8),
            surface = androidx.compose.ui.graphics.Color(0xFFFFFCF7)
        )
        else -> lightColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFF356B9A),
            secondary = androidx.compose.ui.graphics.Color(0xFF638BAE),
            background = androidx.compose.ui.graphics.Color(0xFFF1F6FA),
            surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoviaApp(
    initialBase: String,
    saveBase: (String) -> Unit,
    selectedTheme: String,
    onThemeChange: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var base by remember { mutableStateOf(initialBase) }
    var api by remember { mutableStateOf(NoviaApi(base)) }
    var tab by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Belum terhubung") }
    var error by remember { mutableStateOf("") }
    var state by remember { mutableStateOf<JSONObject?>(null) }
    var health by remember { mutableStateOf<JSONObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    val names = listOf("Lampu Depan", "Lampu Tengah", "Lampu Kamar", "Kipas Angin")

    fun runTask(success: (JSONObject) -> Unit = {}) { scope.launch {
        busy = true; error = ""
        try { val s = api.state(); state = s; health = runCatching { api.health() }.getOrNull(); status = "Terhubung · ${s.optString("ip", base)}"; success(s) }
        catch (e: Exception) { status = "Tidak terhubung"; error = e.message ?: "Gagal menghubungi ESP32" }
        finally { busy = false }
    } }
    LaunchedEffect(api) {
        while (true) {
            if (!busy) {
                runCatching {
                    val s = api.state()
                    state = s
                    health = runCatching { api.health() }.getOrNull()
                    status = "Terhubung · ${s.optString("ip", "")}" 
                }.onFailure {
                    status = "Tidak terhubung"
                }
            }
            delay(4000)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Column { Text("NOVIA HOME", fontWeight = FontWeight.Bold); Text("SMART HOME CONTROL", style = MaterialTheme.typography.labelSmall) } }, actions = { IconButton(onClick = { runTask() }) { Icon(Icons.Default.Refresh, "Refresh") } }) }, bottomBar = { NavigationBar {
        listOf("Home", "Otomasi", "WiFi", "Sistem").forEachIndexed { i, label -> NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(when (i) { 0 -> Icons.Default.Home; 1 -> Icons.Default.Schedule; 2 -> Icons.Default.Wifi; else -> Icons.Default.Settings }, label) }, label = { Text(label) }) }
    } }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = { runTask() }, label = { Text(status, maxLines = 1) }, leadingIcon = { Icon(if (status.startsWith("Terhubung")) Icons.Default.CheckCircle else Icons.Default.CloudOff, null) })
                Spacer(Modifier.weight(1f)); Text("${state?.optInt("active", 0) ?: 0}/4 aktif", style = MaterialTheme.typography.labelMedium)
            }
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
            when (tab) {
                0 -> HomePage(state, names, busy, onRelay = { ch, on -> scope.launch { busy = true; try { api.setRelay(ch, on); val s = api.state(); state = s; status = "Perintah diterima" } catch (e: Exception) { error = e.message ?: "Perintah gagal" } finally { busy = false } } }, onMode = { m -> scope.launch { try { api.mode(m); state = api.state() } catch (e: Exception) { error = e.message ?: "Gagal mengubah mode" } } })
                1 -> AutomationPage(state, names, busy, api, scope, onRefresh = { runTask() }, onError = { error = it })
                2 -> WifiPage(api, base, onBase = { base = it; api = NoviaApi(it); saveBase(it) }, onError = { error = it })
                else -> SystemPage(api, base, selectedTheme, onThemeChange, onBase = { base = it; api = NoviaApi(it); saveBase(it) }, onError = { error = it })
            }
        }
    }
}

@Composable
private fun HomePage(state: JSONObject?, names: List<String>, busy: Boolean, onRelay: (Int, Boolean) -> Unit, onMode: (String) -> Unit) {
    val channels = state?.intArray("channels") ?: List(4) { 0 }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Card { Column(Modifier.padding(16.dp)) { Text("Kontrol perangkat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text("Kontrol langsung melalui jaringan lokal ESP32.", style = MaterialTheme.typography.bodySmall); Spacer(Modifier.height(12.dp)); Row(verticalAlignment = Alignment.CenterVertically) { Text("Mode sistem", fontWeight = FontWeight.SemiBold); Spacer(Modifier.weight(1f)); SingleChoiceSegmentedButtonRow { listOf("MANUAL", "AUTO").forEachIndexed { i, m -> SegmentedButton(selected = state?.optString("mode", "MANUAL") == m, onClick = { onMode(m) }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(m) } } } } } } }
        items(names.size) { i -> Card { Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Lightbulb, null, tint = if (channels[i] == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(names[i], fontWeight = FontWeight.SemiBold); Text(if (channels[i] == 1) "MENYALA" else "MATI", style = MaterialTheme.typography.labelSmall, color = if (channels[i] == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }; Switch(checked = channels[i] == 1, enabled = !busy, onCheckedChange = { onRelay(i + 1, it) }) } } }
        item { Card { Column(Modifier.padding(16.dp)) { Text("Ringkasan", fontWeight = FontWeight.Bold); Text("WiFi ESP32: ${if (state?.optBoolean("wifi") == true) "Terhubung" else "Tidak terhubung ke router"}"); Text("Blynk: ${if (state?.optBoolean("blynk") == true) "Terhubung" else "Tidak terhubung"}"); Text("IP perangkat: ${state?.optString("ip", "-") ?: "-"}"); Text("AP: ${state?.optString("apSSID", "-") ?: "-"}") } } }
    }
}

@Composable
private fun AutomationPage(state: JSONObject?, names: List<String>, busy: Boolean, api: NoviaApi, scope: kotlinx.coroutines.CoroutineScope, onRefresh: () -> Unit, onError: (String) -> Unit) {
    var channel by remember { mutableIntStateOf(1) }; var minutes by remember { mutableStateOf("30") }
    var enabled by remember { mutableStateOf(false) }; var onTime by remember { mutableStateOf("07:00") }; var offTime by remember { mutableStateOf("22:00") }
    val enabledList = state?.boolArray("scheduleEnabled") ?: List(4) { false }
    val onList = state?.intArray("scheduleOn") ?: List(4) { 0 }; val offList = state?.intArray("scheduleOff") ?: List(4) { 0 }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Timer relay", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { ChannelPicker(channel, names) { channel = it }; OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(4) }, label = { Text("Durasi (menit, 0 = batal)") }, modifier = Modifier.fillMaxWidth()); Button(onClick = { scope.launch { runCatching { api.timer(channel, minutes.toIntOrNull() ?: 0); onRefresh() }.onFailure { onError(it.message ?: "Timer gagal") } } }, enabled = !busy) { Text("Simpan timer") }; Text("Sisa timer: ${state?.intArray("timers")?.getOrNull(channel - 1) ?: 0} detik") } }
        Text("Jadwal harian", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { ChannelPicker(channel, names) { channel = it; enabled = enabledList[it - 1]; onTime = minuteText(onList[it - 1]); offTime = minuteText(offList[it - 1]) }; Row(verticalAlignment = Alignment.CenterVertically) { Text("Aktifkan jadwal"); Spacer(Modifier.weight(1f)); Switch(enabled, { enabled = it }) }; OutlinedTextField(onTime, { onTime = it }, label = { Text("Jam ON (HH:mm)") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(offTime, { offTime = it }, label = { Text("Jam OFF (HH:mm)") }, modifier = Modifier.fillMaxWidth()); Button(onClick = { val a = parseMinute(onTime); val b = parseMinute(offTime); if (a == null || b == null || a == b) onError("Format waktu harus HH:mm dan jam ON/OFF berbeda") else scope.launch { runCatching { api.schedule(channel, enabled, a, b); onRefresh() }.onFailure { onError(it.message ?: "Jadwal gagal") } } }) { Text("Simpan jadwal") }; Text("Jadwal tersimpan: ${if (enabledList[channel - 1]) "Aktif" else "Nonaktif"} · ${minuteText(onList[channel - 1])} – ${minuteText(offList[channel - 1])}") } }
        Text("Mode AUTO menjalankan jadwal berdasarkan waktu ESP32. Sinkronisasi waktu mengikuti NTP firmware.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ChannelPicker(value: Int, names: List<String>, onChange: (Int) -> Unit) { var expanded by remember { mutableStateOf(false) }; Box { OutlinedButton(onClick = { expanded = true }) { Text(names[value - 1]); Icon(Icons.Default.ArrowDropDown, null) }; DropdownMenu(expanded, { expanded = false }) { names.forEachIndexed { i, n -> DropdownMenuItem(text = { Text(n) }, onClick = { onChange(i + 1); expanded = false }) } } } }

@Composable
private fun WifiPage(api: NoviaApi, initialBase: String, onBase: (String) -> Unit, onError: (String) -> Unit) {
    var base by remember(initialBase) { mutableStateOf(initialBase) }; var ssid by remember { mutableStateOf("") }; var pass by remember { mutableStateOf("") }; var apSsid by remember { mutableStateOf("") }; var apPass by remember { mutableStateOf("") }; var scan by remember { mutableStateOf("") }; var info by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Koneksi ESP32", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(base, { base = it }, label = { Text("Alamat ESP32 (contoh http://192.168.4.1)") }, modifier = Modifier.fillMaxWidth()); Button(onClick = { onBase(base) }) { Text("Gunakan alamat ini") }; Text("Mode AP default: 192.168.4.1. Untuk mode router, masukkan IP STA ESP32.", style = MaterialTheme.typography.bodySmall) } }
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("WiFi router (STA)", fontWeight = FontWeight.Bold); OutlinedTextField(ssid, { ssid = it }, label = { Text("Nama WiFi / SSID") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(pass, { pass = it }, label = { Text("Password (kosong untuk jaringan terbuka)") }, modifier = Modifier.fillMaxWidth()); Button(enabled = !busy, onClick = { busy = true; kotlinx.coroutines.MainScope().launch { runCatching { api.saveWifi(ssid, pass).optString("message") }.onSuccess { info = it }.onFailure { onError(it.message ?: "Gagal menyimpan WiFi") }; busy = false } }) { Text("Simpan WiFi router") }; OutlinedButton(onClick = { kotlinx.coroutines.MainScope().launch { runCatching { api.forgetWifi().optString("message") }.onSuccess { info = it }.onFailure { onError(it.message ?: "Gagal") } } }) { Text("Hapus konfigurasi router") } } }
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Pemindai jaringan", fontWeight = FontWeight.Bold); Button(onClick = { kotlinx.coroutines.MainScope().launch { try { api.scanStart(); var result = JSONObject().put("scanning", true); repeat(35) { delay(1000); result = api.scanStatus(); if (!result.optBoolean("scanning")) return@repeat }; val arr = result.optJSONArray("networks"); scan = buildString { if (arr == null || arr.length() == 0) append("Tidak ada jaringan ditemukan") else for (i in 0 until arr.length()) { val n = arr.getJSONObject(i); append("${n.optString("ssid", "(hidden)")} · ${n.optInt("rssi")} dBm · CH ${n.optInt("channel")}\n") } } } catch (e: Exception) { onError(e.message ?: "Scan gagal") } } }) { Text("Pindai WiFi sekitar") }; Text(scan, style = MaterialTheme.typography.bodySmall) } }
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Konfigurasi Access Point", fontWeight = FontWeight.Bold); OutlinedTextField(apSsid, { apSsid = it }, label = { Text("Nama AP baru") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(apPass, { apPass = it }, label = { Text("Password AP (8–63 karakter)") }, modifier = Modifier.fillMaxWidth()); Button(onClick = { kotlinx.coroutines.MainScope().launch { runCatching { api.saveAp(apSsid, apPass).optString("message") }.onSuccess { info = "$it · Sambungkan ulang HP ke AP baru." }.onFailure { onError(it.message ?: "Gagal") } } }) { Text("Simpan AP & restart ESP32") } } }
        if (info.isNotBlank()) Text(info, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SystemPage(api: NoviaApi, initialBase: String, selectedTheme: String, onThemeChange: (String) -> Unit, onBase: (String) -> Unit, onError: (String) -> Unit) {
    var deviceName by remember { mutableStateOf("NOVIA HOME") }; var mac by remember { mutableStateOf("-") }; var health by remember { mutableStateOf<JSONObject?>(null) }; var templateId by remember { mutableStateOf("") }; var templateName by remember { mutableStateOf("") }; var token by remember { mutableStateOf("") }; var blynk by remember { mutableStateOf<JSONObject?>(null) }; var msg by remember { mutableStateOf("") }
    LaunchedEffect(api) { runCatching { val d = api.deviceConfig(); deviceName = d.optString("name", "NOVIA HOME"); mac = d.optString("mac", "-"); health = api.health(); blynk = api.blynkConfig(); templateId = blynk?.optString("templateId", "") ?: ""; templateName = blynk?.optString("templateName", "") ?: "" } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tema aplikasi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pilih tampilan NOVIA HOME")
                listOf("Ocean Light", "Midnight", "Nature", "Champagne").forEach { theme ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedTheme == theme,
                            onClick = { onThemeChange(theme) }
                        )
                        Text(theme, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Text("Identitas perangkat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(deviceName, { deviceName = it }, label = { Text("Nama perangkat") }, modifier = Modifier.fillMaxWidth()); Text("MAC: $mac"); Button(onClick = { kotlinx.coroutines.MainScope().launch { runCatching { api.saveDevice(deviceName); msg = "Nama perangkat disimpan" }.onFailure { onError(it.message ?: "Gagal") } } }) { Text("Simpan nama") } } }
        Text("Monitoring", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { Text("Chip: ${health?.optString("chipModel", "-")}"); Text("IP: ${health?.optString("ip", "-")}"); Text("RSSI: ${health?.optInt("rssi", 0)} dBm"); Text("Klien AP: ${health?.optInt("apClients", 0)}"); Text("Heap bebas: ${health?.optInt("freeHeap", 0)} byte"); Text("Uptime: ${health?.optLong("uptimeSeconds", 0)} detik"); Text("WiFi: ${health?.optBoolean("wifiConnected", false)} · Blynk: ${health?.optBoolean("blynkConnected", false)}") } }
        Text("Blynk IoT", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Status: ${if (blynk?.optBoolean("connected") == true) "Terhubung" else "Tidak terhubung"} · ${if (blynk?.optBoolean("configured") == true) "Terkonfigurasi" else "Belum dikonfigurasi"}"); OutlinedTextField(templateId, { templateId = it }, label = { Text("Template ID") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(templateName, { templateName = it }, label = { Text("Template Name") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(token, { token = it }, label = { Text("Device Auth Token") }, modifier = Modifier.fillMaxWidth()); Button(onClick = { kotlinx.coroutines.MainScope().launch { runCatching { api.saveBlynk(templateId, templateName, token); msg = "Konfigurasi Blynk disimpan"; blynk = api.blynkConfig() }.onFailure { onError(it.message ?: "Gagal") } } }) { Text("Simpan konfigurasi Blynk") }; OutlinedButton(onClick = { kotlinx.coroutines.MainScope().launch { runCatching { api.clearBlynk(); msg = "Konfigurasi Blynk dihapus"; blynk = api.blynkConfig() }.onFailure { onError(it.message ?: "Gagal") } } }) { Text("Hapus konfigurasi Blynk") } } }
        if (msg.isNotBlank()) Text(msg, color = MaterialTheme.colorScheme.primary)
        Text("NOVIA HOME Native · v1.0.0 · Android 10+", style = MaterialTheme.typography.labelSmall)
    }
}

private fun parseMinute(value: String): Int? = runCatching { val p = value.split(":"); if (p.size != 2) return null; val h = p[0].toInt(); val m = p[1].toInt(); if (h !in 0..23 || m !in 0..59) null else h * 60 + m }.getOrNull()
private fun minuteText(value: Int): String = String.format(Locale.US, "%02d:%02d", value / 60, value % 60)
