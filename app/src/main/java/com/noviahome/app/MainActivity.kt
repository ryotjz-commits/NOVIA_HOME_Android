package com.noviahome.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var connectivityManager: ConnectivityManager
    @Volatile private var cloudModeActive: Boolean = false

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            if (!cloudModeActive && capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                connectivityManager.bindProcessToNetwork(network)
            }
        }

        override fun onLost(network: Network) {
            if (!cloudModeActive) bindToAvailableWifi()
        }
    }

    private fun bindToAvailableWifi() {
        if (cloudModeActive) {
            connectivityManager.bindProcessToNetwork(null)
            return
        }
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
        val universalRepository = UniversalRepository(this)
        val savedTheme = prefs.getString("theme", "Midnight") ?: "Midnight"
        val savedFontScale = (prefs.getFloat("font_scale", 1.00f)).coerceIn(0.90f, 1.30f)
        val savedHeaderScale = (prefs.getFloat("header_scale", 1.00f)).coerceIn(0.90f, 1.30f)
        val savedCompactDensity = prefs.getBoolean("compact_density", true)
        val defaultNames = listOf("Lampu Depan", "Lampu Tengah", "Lampu Kamar", "Kipas Angin")
        val initialNames = List(4) { idx ->
            prefs.getString("ch_name_${idx + 1}", defaultNames[idx]) ?: defaultNames[idx]
        }

        setContent {
            var selectedTheme by remember { mutableStateOf(savedTheme) }
            var fontScale by remember { mutableFloatStateOf(savedFontScale) }
            var headerScale by remember { mutableFloatStateOf(savedHeaderScale) }
            var compactDensity by remember { mutableStateOf(savedCompactDensity) }
            val customColors = remember {
                mutableStateMapOf<String, String>().apply {
                    listOf("primary", "secondary", "background", "surface", "text", "textSecondary").forEach { key ->
                        prefs.getString("custom_color_$key", null)?.let { put(key, it) }
                    }
                }
            }
            val channelNames = remember {
                mutableStateListOf<String>().apply { addAll(initialNames) }
            }

            NoviaTheme(
                themeName = selectedTheme,
                fontScale = fontScale,
                headerScale = headerScale,
                customColors = customColors
            ) {
                NoviaApp(
                    initialBase = prefs.getString("base", "http://192.168.4.1") ?: "http://192.168.4.1",
                    saveBase = { prefs.edit().putString("base", it).apply() },
                    repository = universalRepository,
                    selectedTheme = selectedTheme,
                    onThemeChange = {
                        selectedTheme = it
                        prefs.edit().putString("theme", it).apply()
                    },
                    fontScale = fontScale,
                    onFontScaleChange = {
                        val clamped = it.coerceIn(0.90f, 1.30f)
                        fontScale = clamped
                        prefs.edit().putFloat("font_scale", clamped).apply()
                    },
                    headerScale = headerScale,
                    onHeaderScaleChange = {
                        val clamped = it.coerceIn(0.90f, 1.30f)
                        headerScale = clamped
                        prefs.edit().putFloat("header_scale", clamped).apply()
                    },
                    compactDensity = compactDensity,
                    onCompactDensityChange = {
                        compactDensity = it
                        prefs.edit().putBoolean("compact_density", it).apply()
                    },
                    customColors = customColors,
                    onCustomColorChange = { key, value ->
                        if (value.isBlank()) {
                            customColors.remove(key)
                            prefs.edit().remove("custom_color_$key").apply()
                        } else if (parseHexColor(value) != null) {
                            customColors[key] = value.uppercase(Locale.ROOT)
                            prefs.edit().putString("custom_color_$key", value.uppercase(Locale.ROOT)).apply()
                        }
                    },
                    onResetCustomColors = {
                        customColors.clear()
                        prefs.edit().also { editor ->
                            listOf("primary", "secondary", "background", "surface", "text", "textSecondary").forEach { editor.remove("custom_color_$it") }
                        }.apply()
                    },
                    channelNames = channelNames,
                    onCloudModeChange = { active ->
                        cloudModeActive = active
                        if (active) connectivityManager.bindProcessToNetwork(null)
                        else bindToAvailableWifi()
                    },
                    onSaveChannelNames = { updated ->
                        updated.forEachIndexed { idx, label ->
                            val clean = label.trim().ifBlank { defaultNames[idx] }
                            channelNames[idx] = clean
                            prefs.edit().putString("ch_name_${idx + 1}", clean).apply()
                        }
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
        if (::connectivityManager.isInitialized && !cloudModeActive) bindToAvailableWifi()
    }

    override fun onDestroy() {
        if (::connectivityManager.isInitialized) {
            runCatching { connectivityManager.unregisterNetworkCallback(wifiCallback) }
            connectivityManager.bindProcessToNetwork(null)
        }
        super.onDestroy()
    }
}

private fun buildDynamicTypography(bodyScale: Float, headerScale: Float): Typography {
    fun b(baseSp: Float) = (baseSp * bodyScale).sp
    fun h(baseSp: Float) = (baseSp * headerScale).sp
    return Typography(
        headlineSmall = TextStyle(fontSize = h(20f), fontWeight = FontWeight.Bold, letterSpacing = 0.15.sp, lineHeight = h(25f)),
        titleLarge = TextStyle(fontSize = h(18f), fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp, lineHeight = h(23f)),
        titleMedium = TextStyle(fontSize = h(16f), fontWeight = FontWeight.SemiBold, lineHeight = h(21f)),
        titleSmall = TextStyle(fontSize = h(14f), fontWeight = FontWeight.SemiBold, lineHeight = h(18f)),
        bodyLarge = TextStyle(fontSize = b(15f), fontWeight = FontWeight.Normal, lineHeight = b(21f)),
        bodyMedium = TextStyle(fontSize = b(14f), fontWeight = FontWeight.Normal, lineHeight = b(19f)),
        bodySmall = TextStyle(fontSize = b(12f), fontWeight = FontWeight.Normal, lineHeight = b(16f)),
        labelLarge = TextStyle(fontSize = b(13f), fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp),
        labelMedium = TextStyle(fontSize = b(12f), fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp),
        labelSmall = TextStyle(fontSize = b(11f), fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp)
    )
}

private fun parseHexColor(raw: String?): Color? {
    if (raw.isNullOrBlank()) return null
    val hex = raw.trim().removePrefix("#")
    if (!hex.matches(Regex("[0-9A-Fa-f]{6}"))) return null
    return runCatching { Color(android.graphics.Color.parseColor("#$hex")) }.getOrNull()
}

@Composable
private fun NoviaTheme(
    themeName: String,
    fontScale: Float,
    headerScale: Float,
    customColors: Map<String, String>,
    content: @Composable () -> Unit
) {
    val colors = when (themeName) {
        "Ocean Light" -> lightColorScheme(
            primary = Color(0xFF0F6CBD),
            onPrimary = Color(0xFFFFFFFF),
            secondary = Color(0xFF4A6B82),
            background = Color(0xFFF2F6FA),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE6EEF6),
            onSurface = Color(0xFF0F172A),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFD5E0EC),
            error = Color(0xFFDC2626)
        )
        "Nature" -> lightColorScheme(
            primary = Color(0xFF2F6F4E),
            onPrimary = Color(0xFFFFFFFF),
            secondary = Color(0xFF5D7A68),
            background = Color(0xFFF2F6F3),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE5EFE8),
            onSurface = Color(0xFF132219),
            onSurfaceVariant = Color(0xFF475E4F),
            outline = Color(0xFFD3E2D8),
            error = Color(0xFFDC2626)
        )
        "Champagne" -> lightColorScheme(
            primary = Color(0xFF8C6239),
            onPrimary = Color(0xFFFFFFFF),
            secondary = Color(0xFF7D6B5D),
            background = Color(0xFFF8F4EE),
            surface = Color(0xFFFFFDFA),
            surfaceVariant = Color(0xFFEFE7DC),
            onSurface = Color(0xFF241B14),
            onSurfaceVariant = Color(0xFF5E5044),
            outline = Color(0xFFE3D7C8),
            error = Color(0xFFDC2626)
        )
        "Slate" -> darkColorScheme(
            primary = Color(0xFF38BDF8),
            onPrimary = Color(0xFF061A26),
            secondary = Color(0xFF818CF8),
            background = Color(0xFF0B111E),
            surface = Color(0xFF131C2E),
            surfaceVariant = Color(0xFF1C2840),
            onSurface = Color(0xFFF8FAFC),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF253552),
            error = Color(0xFFF43F5E)
        )
        else -> darkColorScheme(
            primary = Color(0xFF2DD4BF),
            onPrimary = Color(0xFF06201D),
            secondary = Color(0xFF38BDF8),
            background = Color(0xFF090E17),
            surface = Color(0xFF111827),
            surfaceVariant = Color(0xFF192336),
            onSurface = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF223049),
            error = Color(0xFFFB7185)
        )
    }
    val customizedColors = colors.copy(
        primary = parseHexColor(customColors["primary"]) ?: colors.primary,
        secondary = parseHexColor(customColors["secondary"]) ?: colors.secondary,
        background = parseHexColor(customColors["background"]) ?: colors.background,
        surface = parseHexColor(customColors["surface"]) ?: colors.surface,
        onSurface = parseHexColor(customColors["text"]) ?: colors.onSurface,
        onSurfaceVariant = parseHexColor(customColors["textSecondary"]) ?: colors.onSurfaceVariant
    )
    MaterialTheme(
        colorScheme = customizedColors,
        typography = remember(fontScale, headerScale) { buildDynamicTypography(fontScale, headerScale) },
        content = content
    )
}

private enum class NavRoute(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    HOME("Kontrol", "Relay & Mode", Icons.Outlined.Home),
    CLOUD("Cloud", "Remote access", Icons.Outlined.Cloud),
    AUTOMATION("Otomasi", "Timer & Jadwal", Icons.Outlined.Schedule),
    WIFI("Jaringan", "STA, AP & Scan", Icons.Outlined.Wifi),
    UI_CONFIG("Tampilan", "Tema & Font", Icons.Outlined.Palette),
    SYSTEM("Sistem", "Device & Blynk", Icons.Outlined.Settings)
}

@Composable
private fun NoviaApp(
    initialBase: String,
    saveBase: (String) -> Unit,
    repository: UniversalRepository,
    selectedTheme: String,
    onThemeChange: (String) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    headerScale: Float,
    onHeaderScaleChange: (Float) -> Unit,
    compactDensity: Boolean,
    onCompactDensityChange: (Boolean) -> Unit,
    customColors: Map<String, String>,
    onCustomColorChange: (String, String) -> Unit,
    onResetCustomColors: () -> Unit,
    channelNames: List<String>,
    onCloudModeChange: (Boolean) -> Unit,
    onSaveChannelNames: (List<String>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var devices by remember { mutableStateOf(repository.devices()) }
    var activeDevice by remember {
        mutableStateOf(devices.firstOrNull { it.id == repository.activeDeviceId() }
            ?: devices.firstOrNull() ?: EspDevice("novia-main", "NOVIA HOME", initialBase, isDefault = true))
    }
    var base by remember { mutableStateOf(activeDevice.baseUrl) }
    var api by remember { mutableStateOf(NoviaApi(activeDevice.baseUrl, activeDevice.apiKey)) }
    var isSidebarOpen by remember { mutableStateOf(false) }
    var currentRoute by remember { mutableStateOf(NavRoute.HOME) }
    var status by remember { mutableStateOf("Menghubungkan...") }
    var isConnected by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var state by remember { mutableStateOf<JSONObject?>(null) }
    var health by remember { mutableStateOf<JSONObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    var lastCommandAt by remember { mutableLongStateOf(0L) }
    var lastHealthAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(currentRoute) {
        val cloudActive = currentRoute == NavRoute.CLOUD
        onCloudModeChange(cloudActive)
        if (cloudActive) error = ""
    }

    fun activateDevice(device: EspDevice) {
        activeDevice = device
        base = device.baseUrl
        api = NoviaApi(device.baseUrl, device.apiKey)
        repository.saveActiveDeviceId(device.id)
        isConnected = false
        state = null
        health = null
        status = "Menghubungkan ke ${device.name}..."
    }

    fun persistDevices(updated: List<EspDevice>) {
        devices = updated
        repository.saveDevices(updated)
        if (updated.none { it.id == activeDevice.id } && updated.isNotEmpty()) activateDevice(updated.first())
    }

    fun runTask(success: (JSONObject) -> Unit = {}) {
        scope.launch {
            busy = true
            error = ""
            try {
                val s = api.state()
                state = s
                health = runCatching { api.health() }.getOrNull()
                isConnected = true
                status = "Terhubung · ${s.optString("ip", base.removePrefix("https://").removePrefix("http://"))}"
                success(s)
            } catch (e: Exception) {
                isConnected = false
                status = if (activeDevice.isRemoteHttps) "Offline · Remote HTTPS" else "Offline · Lokal"
                error = e.message ?: "Gagal menghubungi ESP32"
            } finally {
                delay(120)
                busy = false
            }
        }
    }

    LaunchedEffect(api, currentRoute) {
        while (true) {
            val sinceLastCmd = System.currentTimeMillis() - lastCommandAt
            if (currentRoute != NavRoute.CLOUD && !busy && sinceLastCmd > 1600L) {
                runCatching {
                    val s = api.state()
                    if (System.currentTimeMillis() - lastCommandAt > 1600L) {
                        state = s
                        if (health == null || System.currentTimeMillis() - lastHealthAt >= 30_000L) {
                            health = runCatching { api.health() }.getOrNull()
                            lastHealthAt = System.currentTimeMillis()
                        }
                        isConnected = true
                        status = "Terhubung · ${s.optString("ip", base.removePrefix("https://").removePrefix("http://"))}"
                    }
                }.onFailure {
                    if (System.currentTimeMillis() - lastCommandAt > 1600L) {
                        isConnected = false
                        status = if (activeDevice.isRemoteHttps) "Offline · Remote HTTPS" else "Offline · Lokal"
                    }
                }
            }
            delay(5000)
        }
    }

    val refreshRotation by animateFloatAsState(
        targetValue = if (busy) 360f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "refreshSpin"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Navigasi utama berada di kiri agar mudah dijangkau dengan ibu jari.
                    SidebarToggleButton(
                        isOpen = isSidebarOpen,
                        onToggle = { isSidebarOpen = !isSidebarOpen }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("N", color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(
                            text = if (currentRoute == NavRoute.HOME) "NOVIA HOME" else "NOVIA ${currentRoute.title.uppercase()}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("SMART CONTROL", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.4.sp)
                            Spacer(Modifier.width(6.dp))
                            ConnectionBadge(connected = isConnected)
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                val next = if (selectedTheme in listOf("Midnight", "Slate")) "Ocean Light" else "Midnight"
                                onThemeChange(next)
                            }.padding(horizontal = 10.dp, vertical = 10.dp)) {
                            Icon(Icons.Outlined.Palette, contentDescription = "Ganti tema",
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (selectedTheme in listOf("Midnight", "Slate")) "DARK" else "LIGHT",
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    IconButton(onClick = { runTask() }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh",
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.rotate(refreshRotation))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                if (busy) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                } else {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.padding(padding).fillMaxSize()
        ) {
            // Area konten utama memenuhi layar; drawer tampil di atasnya.
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = error.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tutup",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { error = "" }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = {
                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (slideInHorizontally(tween(210, easing = FastOutSlowInEasing)) { it / 14 * dir } +
                            fadeIn(tween(190))) togetherWith
                            (slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { -it / 14 * dir } +
                                fadeOut(tween(150)))
                    },
                    label = "routeContent"
                ) { route ->
                    when (route) {
                        NavRoute.HOME -> HomePage(
                            state = state,
                            health = health,
                            names = channelNames,
                            busy = busy,
                            compactDensity = compactDensity,
                            onRelay = { ch, on ->
                                if (busy) return@HomePage
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastCommandAt = System.currentTimeMillis()
                                scope.launch {
                                    busy = true
                                    error = ""
                                    try {
                                        api.setRelay(ch, on)
                                        val s = api.state()
                                        state = s
                                        isConnected = true
                                        status = "Perintah diterima"
                                    } catch (e: Exception) {
                                        error = e.message ?: "Perintah gagal"
                                    } finally {
                                        lastCommandAt = System.currentTimeMillis()
                                        busy = false
                                    }
                                }
                            },
                            onMode = { m ->
                                if (busy) return@HomePage
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastCommandAt = System.currentTimeMillis()
                                scope.launch {
                                    busy = true
                                    try {
                                        api.mode(m)
                                        state = api.state()
                                    } catch (e: Exception) {
                                        error = e.message ?: "Gagal mengubah mode"
                                    } finally {
                                        lastCommandAt = System.currentTimeMillis()
                                        busy = false
                                    }
                                }
                            }
                        )
                        NavRoute.CLOUD -> CloudPage(
                            channelNames = channelNames,
                            onConnection = { connected, message, cloudState ->
                                isConnected = connected
                                status = message
                                if (cloudState != null) state = cloudState
                            },
                            onError = { error = it }
                        )
                        NavRoute.AUTOMATION -> AutomationPage(
                            state = state,
                            names = channelNames,
                            busy = busy,
                            api = api,
                            scope = scope,
                            onRefresh = { runTask() },
                            onError = { error = it }
                        )
                        NavRoute.WIFI -> WifiPage(
                            api = api,
                            initialBase = base,
                            onBase = { newBase ->
                                val updatedDevice = activeDevice.copy(baseUrl = NoviaApi.normalizeBaseUrl(newBase))
                                persistDevices(devices.map { if (it.id == activeDevice.id) updatedDevice else it })
                                activateDevice(updatedDevice)
                                saveBase(updatedDevice.baseUrl)
                                runTask()
                            },
                            onError = { error = it }
                        )
                        NavRoute.UI_CONFIG -> UiConfigPage(
                            selectedTheme = selectedTheme,
                            onThemeChange = onThemeChange,
                            fontScale = fontScale,
                            onFontScaleChange = onFontScaleChange,
                            headerScale = headerScale,
                            onHeaderScaleChange = onHeaderScaleChange,
                            compactDensity = compactDensity,
                            onCompactDensityChange = onCompactDensityChange,
                            customColors = customColors,
                            onCustomColorChange = onCustomColorChange,
                            onResetCustomColors = onResetCustomColors
                        )
                        NavRoute.SYSTEM -> SystemPage(
                            api = api,
                            channelNames = channelNames,
                            onSaveChannelNames = onSaveChannelNames,
                            onError = { error = it }
                        )
                    }
                }
            }

            BackHandler(enabled = isSidebarOpen) { isSidebarOpen = false }
            if (isSidebarOpen) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f))
                        .clickable { isSidebarOpen = false }.zIndex(1f)
                )
            }
            ResponsiveNavigationSidebar(
                isOpen = isSidebarOpen,
                routes = NavRoute.entries.map { Triple(it.name, it.title, it.icon) },
                activeRouteKey = currentRoute.name,
                devices = devices,
                activeDevice = activeDevice,
                isConnected = isConnected,
                onSelectRoute = { key ->
                    NavRoute.entries.firstOrNull { it.name == key }?.let { currentRoute = it }
                },
                onSelectDevice = { activateDevice(it) },
                onSaveDevices = { persistDevices(it) },
                onCloseSidebar = { isSidebarOpen = false },
                modifier = Modifier.align(Alignment.TopStart).zIndex(2f)
            )
        }
    }
}

@Composable
private fun CloudPage(
    channelNames: List<String>,
    onConnection: (Boolean, String, JSONObject?) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember {
        val masterKey = androidx.security.crypto.MasterKey.Builder(context)
            .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM).build()
        androidx.security.crypto.EncryptedSharedPreferences.create(
            context, "novia_cloud_secure", masterKey,
            androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    val cloud = remember { NoviaCloudApi() }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var loggedIn by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var cloudStatus by remember { mutableStateOf("Belum terhubung ke Cloud") }
    var deviceOnline by remember { mutableStateOf(false) }
    var channels by remember { mutableStateOf(List(4) { false }) }

    fun refreshCloud() {
        scope.launch {
            loading = true
            try {
                val result = cloud.status()
                val online = result.optBoolean("deviceOnline", false)
                val pins = result.optJSONObject("channels")
                channels = List(4) { index -> pins?.optInt("V$index", 0) == 1 }
                deviceOnline = online
                cloudStatus = if (online) "ESP32 terhubung melalui Blynk" else "Cloud aktif · ESP32 sedang offline"
                onConnection(online, cloudStatus, cloud.toDashboardState(result))
                onError("")
            } catch (e: Exception) {
                cloudStatus = e.message ?: "Gagal membaca status Cloud"
                onConnection(false, "Cloud tidak tersedia", null)
                onError(cloudStatus)
                if (e.message?.contains("login kembali", true) == true) {
                    loggedIn = false
                    prefs.edit().remove("session_token").apply()
                    cloud.sessionToken = ""
                }
            } finally { loading = false }
        }
    }

    LaunchedEffect(Unit) {
        val saved = prefs.getString("session_token", "").orEmpty()
        if (saved.isNotBlank()) {
            cloud.sessionToken = saved
            runCatching { cloud.me() }.onSuccess {
                loggedIn = true
                refreshCloud()
            }.onFailure {
                cloud.sessionToken = ""
                prefs.edit().remove("session_token").apply()
            }
        }
    }

    LaunchedEffect(loggedIn) {
        while (loggedIn) {
            delay(10_000)
            if (loggedIn && !loading) refreshCloud()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .imePadding().padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header follows the same compact relay-matrix language as the local dashboard.
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(
                Modifier.background(
                    Brush.horizontalGradient(
                        listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), Color.Transparent)
                    )
                ).padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Cloud, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("NOVIA HOME", style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface)
                            Text("REMOTE CONTROL", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        ConnectionBadge(connected = loggedIn && deviceOnline)
                    }
                    Text(
                        if (loggedIn) cloudStatus else "Kendalikan perangkat dari mana saja dengan koneksi Cloud.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        MiniStatChip(Modifier.weight(1f), "AKUN", if (loggedIn) "Aktif" else "Belum login")
                        MiniStatChip(Modifier.weight(1f), "ESP32", if (deviceOnline) "Online" else "Offline")
                        MiniStatChip(Modifier.weight(1f), "LINK", "HTTPS")
                    }
                }
            }
        }

        if (!loggedIn) {
            PremiumCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.DeveloperBoard, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Masuk ke Cloud", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Gunakan akun NOVIA HOME yang sudah dibuat pada Worker. Token Blynk tidak diperlukan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = username, onValueChange = { username = it },
                    label = { Text("Username") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)
                )
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("Password") }, singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) "Sembunyikan password" else "Tampilkan password")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)
                )
                Button(
                    onClick = {
                        scope.launch {
                            loading = true
                            try {
                                cloud.login(username.trim(), password)
                                prefs.edit().putString("session_token", cloud.sessionToken).apply()
                                loggedIn = true
                                password = ""
                                refreshCloud()
                            } catch (e: Exception) { onError(e.message ?: "Login gagal") }
                            finally { loading = false }
                        }
                    },
                    enabled = !loading && username.isNotBlank() && password.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    if (loading) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(17.dp), strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (loading) "Menghubungkan..." else "Masuk Cloud")
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("REMOTE RELAY MATRIX", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary)
                            Text("${channels.count { it }} / 4 Aktif", style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface)
                        }
                        OutlinedButton(onClick = { refreshCloud() }, enabled = !loading,
                            shape = RoundedCornerShape(11.dp)) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Refresh")
                        }
                    }
                    // Gunakan grid 2 kolom yang sama seperti halaman lokal.
                    // LazyVerticalGrid mengukur lebar setiap kartu dengan benar; Row + fillMaxWidth
                    // sebelumnya membuat kartu kedua terdorong keluar sehingga CH 2 dan CH 4 tersembunyi.
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        // Dua baris kartu harus mendapat ruang penuh untuk ikon, switch,
                        // nama perangkat, Virtual Pin, GPIO, dan status ON/OFF.
                        // Tinggi sebelumnya (196.dp) hanya cukup untuk kartu yang sangat pendek,
                        // sehingga bagian bawah kartu terpotong pada tab Cloud.
                        modifier = Modifier.fillMaxWidth().height(340.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        userScrollEnabled = false
                    ) {
                        items(4) { index ->
                            SmoothRelayTile(
                                name = channelNames.getOrNull(index) ?: "Relay ${index + 1}",
                                channelIndex = index + 1,
                                isOn = channels[index],
                                timerSeconds = 0,
                                usageSeconds = 0,
                                tileHeight = 166.dp,
                                enabled = !loading && deviceOnline,
                                onToggle = {
                                    val nextValue = !channels[index]
                                    scope.launch {
                                        loading = true
                                        try {
                                            cloud.control(index, nextValue)
                                            channels = channels.toMutableList().also { it[index] = nextValue }
                                            refreshCloud()
                                        } catch (e: Exception) { onError(e.message ?: "Kontrol Cloud gagal") }
                                        finally { loading = false }
                                    }
                                }
                            )
                        }
                    }
                    Text(
                        if (deviceOnline) "Ketuk kartu relay untuk mengubah status perangkat."
                        else "Relay terkunci sampai ESP32 kembali online.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            PremiumCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Cloud, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("KONEKSI REMOTE", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary)
                }
                KeyValueRow("Gateway", "Cloudflare Worker")
                KeyValueRow("Transport", "HTTPS / Secure session")
                KeyValueRow("Perangkat", if (deviceOnline) "ESP32 · Online" else "ESP32 · Offline")
                KeyValueRow("Pembaruan", "Otomatis setiap 10 detik")
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        loading = true
                        runCatching { cloud.logout() }
                        cloud.sessionToken = ""
                        prefs.edit().remove("session_token").apply()
                        loggedIn = false
                        deviceOnline = false
                        channels = List(4) { false }
                        onConnection(false, "Keluar dari Cloud", null)
                        loading = false
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(13.dp)
            ) {
                Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                Text("Keluar dari Cloud")
            }
        }
    }
}

@Composable
private fun ConnectionBadge(connected: Boolean) {
    val badgeColor by animateColorAsState(
        targetValue = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(250),
        label = "badgeColor"
    )
    Surface(
        shape = CircleShape,
        color = badgeColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (connected) Icons.Outlined.CheckCircle else Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(9.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = if (connected) "ONLINE" else "OFFLINE",
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor
            )
        }
    }
}

@Composable
private fun PremiumCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.outline,
        animationSpec = tween(200),
        label = "cardBorder"
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .padding(13.dp)
                .animateContentSize(animationSpec = tween(220)),
            content = content
        )
    }
}

@Composable
private fun HomePage(
    state: JSONObject?,
    health: JSONObject?,
    names: List<String>,
    busy: Boolean,
    compactDensity: Boolean,
    onRelay: (Int, Boolean) -> Unit,
    onMode: (String) -> Unit
) {
    val channels = state?.intArray("channels") ?: List(4) { 0 }
    val timers = state?.intArray("timers") ?: List(4) { 0 }
    val usageSeconds = state?.intArray("usageSeconds") ?: List(4) { 0 }
    val activeCount = channels.count { it == 1 }
    val currentMode = state?.optString("mode", "MANUAL") ?: "MANUAL"
    val timeSynced = state?.optBoolean("timeSynced", false) == true
    val tileHeight = if (compactDensity) 146.dp else 166.dp
    val gridHeight = if (compactDensity) 304.dp else 344.dp

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HomeHeroBanner(activeCount = activeCount)
        }
        item {
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("KONTROL RUANGAN", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary, letterSpacing = 1.8.sp)
                    Text("Perangkat", style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface)
                }
                Text("${names.size} PERANGKAT", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "RELAY MATRIX",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "$activeCount / 4 Aktif",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(2.dp)
                            ) {
                                listOf("MANUAL", "AUTO").forEach { modeItem ->
                                    val isSelected = currentMode == modeItem
                                    val pillBg by animateColorAsState(
                                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        animationSpec = tween(180),
                                        label = "modePill"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(pillBg)
                                            .clickable { onMode(modeItem) }
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = modeItem,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MiniStatChip(
                                modifier = Modifier.weight(1f),
                                label = "WIFI",
                                value = if (state?.optBoolean("wifi") == true) "STA OK" else "AP Mode"
                            )
                            MiniStatChip(
                                modifier = Modifier.weight(1f),
                                label = "BLYNK",
                                value = if (state?.optBoolean("blynk") == true) "Online" else "Offline"
                            )
                            MiniStatChip(
                                modifier = Modifier.weight(1f),
                                label = "NTP/RSSI",
                                value = "${if (timeSynced) "NTP" else "NoNTP"} · ${state?.optInt("rssi", health?.optInt("rssi", 0) ?: 0) ?: 0}"
                            )
                        }
                    }
                }
            }
        }

        item {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = false
            ) {
                items(names.size) { i ->
                    val isOn = channels[i] == 1
                    val timerSec = timers.getOrNull(i) ?: 0
                    val usedSec = usageSeconds.getOrNull(i) ?: 0
                    SmoothRelayTile(
                        name = names[i],
                        channelIndex = i + 1,
                        isOn = isOn,
                        timerSeconds = timerSec,
                        usageSeconds = usedSec,
                        tileHeight = tileHeight,
                        enabled = !busy,
                        onToggle = { onRelay(i + 1, !isOn) }
                    )
                }
            }
        }

        item {
            PremiumCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Router,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "TELEMETRI",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                KeyValueRow("IP", state?.optString("ip", "-") ?: "-")
                KeyValueRow("AP", "${state?.optString("apSSID", "-") ?: "-"} (${state?.optString("apIP", "192.168.4.1") ?: "-"})")
                KeyValueRow("Uptime", formatDuration(health?.optLong("uptimeSeconds", 0) ?: 0))
            }
        }
    }
}

@Composable
private fun HomeHeroBanner(activeCount: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(224.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Box {
            Box(Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f),
                    MaterialTheme.colorScheme.surface
                ))))
            Icon(Icons.Outlined.Home, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp).size(170.dp))
            Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text("NOVIA HOME · SMART LIVING", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary, letterSpacing = 2.sp)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Rumahku", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 34.sp),
                        color = MaterialTheme.colorScheme.onSurface)
                    Text("Semua perangkat rumah dalam satu kendali.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.End).clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                        .padding(horizontal = 13.dp, vertical = 9.dp)) {
                    Icon(Icons.Outlined.DeveloperBoard, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("ESP32", style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface)
                        Text("$activeCount / 4 AKTIF", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatChip(
    modifier: Modifier = Modifier,
    label: String,
    value: String
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmoothRelayTile(
    name: String,
    channelIndex: Int,
    isOn: Boolean,
    timerSeconds: Int,
    usageSeconds: Int,
    tileHeight: androidx.compose.ui.unit.Dp,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val deviceIcon = when {
        name.contains("kipas", true) || name.contains("ac", true) || channelIndex == 4 -> Icons.Outlined.AcUnit
        name.contains("depan", true) -> Icons.Outlined.Bolt
        else -> Icons.Outlined.Lightbulb
    }
    val iconTint = when (channelIndex) {
        1 -> Color(0xFFB58B32)
        2 -> Color(0xFF527DAF)
        3 -> Color(0xFF8061B5)
        else -> Color(0xFF299C9A)
    }
    val iconBg = when (channelIndex) {
        1 -> Color(0xFFFFF0C5)
        2 -> Color(0xFFDCE9FF)
        3 -> Color(0xFFEBDDFF)
        else -> Color(0xFFD8F3F0)
    }
    Surface(
        modifier = Modifier.fillMaxWidth().height(tileHeight),
        shape = RoundedCornerShape(25.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(58.dp).clip(RoundedCornerShape(20.dp)).background(iconBg),
                    contentAlignment = Alignment.Center) {
                    Icon(deviceIcon, contentDescription = null, tint = iconTint, modifier = Modifier.size(30.dp))
                }
                Switch(checked = isOn, onCheckedChange = { onToggle() }, enabled = enabled,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF2FB58F)))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("VIRTUAL PIN ${channelIndex - 1}", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("GPIO ${listOf(23, 22, 21, 19).getOrElse(channelIndex - 1) { 0 }}",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(if (timerSeconds > 0) "TIMER · ${formatDuration(timerSeconds.toLong())}" else if (isOn) "ON" else "OFF",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOn) Color(0xFF269A78) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clip(RoundedCornerShape(20.dp))
                            .background(if (isOn) Color(0x1F2FB58F) else MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 5.dp))
                }
            }
        }
    }
}

@Composable
private fun UiConfigPage(
    selectedTheme: String,
    onThemeChange: (String) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    headerScale: Float,
    onHeaderScaleChange: (Float) -> Unit,
    compactDensity: Boolean,
    onCompactDensityChange: (Boolean) -> Unit,
    customColors: Map<String, String>,
    onCustomColorChange: (String, String) -> Unit,
    onResetCustomColors: () -> Unit
) {
    val themes = listOf("Midnight", "Slate", "Ocean Light", "Nature", "Champagne")
    val presets = listOf(
        Pair("Normal (1.00x)", 1.00f),
        Pair("Nyaman (1.10x)", 1.10f),
        Pair("Besar (1.20x)", 1.20f)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("TEMA ANTARMUKA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                themes.forEach { theme ->
                    val active = selectedTheme == theme
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onThemeChange(theme) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = theme,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (active) "AKTIF" else "PILIH",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        PremiumCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.FormatSize, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("UKURAN FONT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    text = "${(fontScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                presets.forEach { (label, valScale) ->
                    val isPicked = kotlin.math.abs(fontScale - valScale) < 0.03f
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { onFontScaleChange(valScale) },
                        shape = RoundedCornerShape(7.dp),
                        color = if (isPicked) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Slider(
                value = fontScale,
                onValueChange = onFontScaleChange,
                valueRange = 0.90f..1.30f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            Text(
                text = "Pratinjau teks kecil universal: 192.168.4.1 · CH1–CH4 · Otomasi",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("UKURAN HEADER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("${(headerScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Slider(value = headerScale, onValueChange = onHeaderScaleChange, valueRange = 0.90f..1.30f,
                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary))
            Text("Mengatur judul halaman dan judul kartu secara terpisah dari teks isi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Contoh header NOVIA HOME", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Tune, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("EDITOR WARNA KUSTOM", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text("Masukkan kode HEX 6 digit. Perubahan valid langsung diterapkan dan disimpan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val colorFields = listOf(
                Triple("primary", "Aksen / tombol", "#2DD4BF"),
                Triple("secondary", "Aksen sekunder", "#38BDF8"),
                Triple("background", "Latar aplikasi", "#090E17"),
                Triple("surface", "Kartu / panel", "#111827"),
                Triple("text", "Teks utama", "#F1F5F9"),
                Triple("textSecondary", "Teks sekunder", "#94A3B8")
            )
            colorFields.forEach { (key, label, hint) ->
                var draftHex by remember(key, customColors[key]) { mutableStateOf(customColors[key].orEmpty()) }
                OutlinedTextField(
                    value = draftHex,
                    onValueChange = { raw ->
                        val cleaned = raw.trim().removePrefix("#").take(6)
                        if (cleaned.matches(Regex("[0-9A-Fa-f]{0,6}"))) {
                            draftHex = cleaned
                            if (cleaned.isEmpty() || cleaned.length == 6) onCustomColorChange(key, cleaned)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(label) },
                    placeholder = { Text(hint) },
                    singleLine = true,
                    leadingIcon = {
                        val swatch = parseHexColor(customColors[key])
                        Box(Modifier.size(18.dp).clip(CircleShape).background(swatch ?: MaterialTheme.colorScheme.primary))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    colors = OutlinedTextFieldDefaults.colors()
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("PRATINJAU TEMA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("NOVIA HOME", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text("Kontrol perangkat dan otomasi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = {}, enabled = false) { Text("Tombol aksen") }
                }
            }
            OutlinedButton(onClick = onResetCustomColors, modifier = Modifier.fillMaxWidth()) {
                Text("Pulihkan warna tema bawaan")
            }
        }

        PremiumCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DENSITAS KARTU RINGKAS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (compactDensity) "Grid rapat agar muat lebih banyak" else "Grid lebih lega untuk layar lebar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = compactDensity,
                    onCheckedChange = onCompactDensityChange,
                    modifier = Modifier.scale(0.75f),
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary)
                )
            }
        }
    }
}

@Composable
private fun AutomationPage(
    state: JSONObject?,
    names: List<String>,
    busy: Boolean,
    api: NoviaApi,
    scope: CoroutineScope,
    onRefresh: () -> Unit,
    onError: (String) -> Unit
) {
    var cloudMode by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        PremiumCard {
            Text("SUMBER OTOMASI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.FilterChip(
                    selected = !cloudMode, onClick = { cloudMode = false },
                    label = { Text("Lokal · ESP32") }, leadingIcon = { Icon(Icons.Outlined.Wifi, null) }
                )
                androidx.compose.material3.FilterChip(
                    selected = cloudMode, onClick = { cloudMode = true },
                    label = { Text("Cloud · Remote") }, leadingIcon = { Icon(Icons.Outlined.Cloud, null) }
                )
            }
            Text(
                if (cloudMode) "Otomasi disimpan di Cloud dan dijalankan oleh Worker meskipun aplikasi ditutup."
                else "Otomasi dijalankan oleh ESP32 melalui koneksi lokal.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (cloudMode) CloudAutomationContent(names = names, onError = onError)
        else LocalAutomationContent(state, names, busy, api, scope, onRefresh, onError)
    }
}

@Composable
private fun CloudAutomationContent(
    names: List<String>,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember {
        val masterKey = androidx.security.crypto.MasterKey.Builder(context)
            .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM).build()
        androidx.security.crypto.EncryptedSharedPreferences.create(
            context, "novia_cloud_secure", masterKey,
            androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    val cloud = remember { NoviaCloudApi() }
    var channel by remember { mutableIntStateOf(1) }
    var minutes by remember { mutableStateOf("30") }
    var enabled by remember { mutableStateOf(false) }
    var onTime by remember { mutableStateOf("07:00") }
    var offTime by remember { mutableStateOf("22:00") }
    var loading by remember { mutableStateOf(false) }
    var timerSummary by remember { mutableStateOf("Belum ada timer Cloud") }
    var scheduleSummary by remember { mutableStateOf("Belum ada jadwal Cloud") }
    var cloudReady by remember { mutableStateOf(false) }
    var scheduleConfigs by remember { mutableStateOf<Map<Int, Triple<Boolean, String, String>>>(emptyMap()) }

    suspend fun loadCloudAutomation() {
        val token = prefs.getString("session_token", "").orEmpty()
        if (token.isBlank()) throw IllegalStateException("Login Cloud terlebih dahulu melalui menu Remote Cloud.")
        cloud.sessionToken = token
        cloud.me()
        val timerResponse = cloud.timers()
        val timerArray = timerResponse.optJSONArray("timers")
        val timerItems = (0 until (timerArray?.length() ?: 0)).mapNotNull { i ->
            timerArray?.optJSONObject(i)?.let { item ->
                val ch = item.optInt("channel", -1) + 1
                val deadline = item.optLong("deadline_at", 0L)
                if (ch in 1..4) "CH $ch · ${names.getOrNull(ch - 1) ?: "Relay $ch"} · ${if (deadline > 0) "terjadwal" else ""}" else null
            }
        }
        timerSummary = timerItems.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: "Belum ada timer Cloud"

        val scheduleResponse = cloud.schedules()
        val scheduleArray = scheduleResponse.optJSONArray("schedules")
        val configs = mutableMapOf<Int, Triple<Boolean, String, String>>()
        val scheduleItems = (0 until (scheduleArray?.length() ?: 0)).mapNotNull { i ->
            scheduleArray?.optJSONObject(i)?.let { item ->
                val ch = item.optInt("channel", -1) + 1
                if (ch in 1..4) {
                    configs[ch] = Triple(item.optInt("enabled") == 1, item.optString("on_time", "07:00"), item.optString("off_time", "22:00"))
                    "CH $ch · ${item.optString("on_time")} → ${item.optString("off_time")} · ${if (item.optInt("enabled") == 1) "Aktif" else "Nonaktif"}"
                } else null
            }
        }
        scheduleConfigs = configs
        configs[channel]?.let { config -> enabled = config.first; onTime = config.second; offTime = config.third }
        scheduleSummary = scheduleItems.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: "Belum ada jadwal Cloud"
        cloudReady = true
    }

    LaunchedEffect(Unit) {
        loading = true
        runCatching { loadCloudAutomation() }.onFailure { onError(it.message ?: "Gagal memuat otomasi Cloud") }
        loading = false
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Cloud, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(7.dp))
                Text("CLOUD AUTOMATION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                ConnectionBadge(cloudReady)
            }
            Text("Timer dan jadwal tersimpan di database Cloud, tidak bergantung pada aplikasi tetap terbuka.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ChannelPicker(channel, names) { selected ->
                channel = selected
                val config = scheduleConfigs[selected]
                if (config != null) {
                    enabled = config.first
                    onTime = config.second
                    offTime = config.third
                } else {
                    enabled = false
                    onTime = "07:00"
                    offTime = "22:00"
                }
            }
        }

        PremiumCard {
            Text("TIMER HITUNG MUNDUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            CompactTextField(
                value = minutes, onValueChange = { minutes = it.filter(Char::isDigit).take(4) },
                label = "Menit (0 = batalkan timer)", keyboardType = KeyboardType.Number
            )
            CompactButton(text = if (loading) "Memproses..." else "Simpan Timer Cloud", enabled = !loading) {
                scope.launch {
                    loading = true
                    runCatching {
                        val value = minutes.toIntOrNull() ?: 0
                        require(value in 0..10080) { "Timer harus 0 sampai 10080 menit" }
                        cloud.sessionToken = prefs.getString("session_token", "").orEmpty()
                        cloud.timer(channel - 1, value)
                        loadCloudAutomation()
                    }.onFailure { onError(it.message ?: "Gagal menyimpan timer Cloud") }
                    loading = false
                }
            }
            Text(timerSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("JADWAL HARIAN CLOUD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = { enabled = it }, modifier = Modifier.scale(0.8f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                CompactTextField(value = onTime, onValueChange = { onTime = it }, label = "ON (HH:mm)", modifier = Modifier.weight(1f))
                CompactTextField(value = offTime, onValueChange = { offTime = it }, label = "OFF (HH:mm)", modifier = Modifier.weight(1f))
            }
            Text("Berlaku setiap hari · zona waktu Asia/Jakarta", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CompactButton(text = if (loading) "Memproses..." else "Simpan Jadwal Cloud", enabled = !loading) {
                scope.launch {
                    loading = true
                    runCatching {
                        require(Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(onTime) && Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(offTime)) { "Format waktu harus HH:mm" }
                        require(onTime != offTime) { "Jam ON dan OFF harus berbeda" }
                        cloud.sessionToken = prefs.getString("session_token", "").orEmpty()
                        cloud.schedule(channel - 1, enabled, onTime, offTime, 127, names.getOrNull(channel - 1).orEmpty())
                        loadCloudAutomation()
                    }.onFailure { onError(it.message ?: "Gagal menyimpan jadwal Cloud") }
                    loading = false
                }
            }
            Text(scheduleSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        PremiumCard {
            Text("STATUS EKSEKUSI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text("Worker memproses timer dan jadwal melalui Scheduled Trigger. Pastikan cron aktif dan binding D1 bernama DB tersedia.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = {
                scope.launch {
                    loading = true
                    runCatching { loadCloudAutomation() }.onFailure { onError(it.message ?: "Refresh gagal") }
                    loading = false
                }
            }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Refresh, null); Spacer(Modifier.width(6.dp)); Text("Refresh otomasi")
            }
        }
    }
}

@Composable
private fun LocalAutomationContent(
    state: JSONObject?,
    names: List<String>,
    busy: Boolean,
    api: NoviaApi,
    scope: CoroutineScope,
    onRefresh: () -> Unit,
    onError: (String) -> Unit
) {
    var channel by remember { mutableIntStateOf(1) }
    var minutes by remember { mutableStateOf("30") }
    var enabled by remember { mutableStateOf(false) }
    var onTime by remember { mutableStateOf("07:00") }
    var offTime by remember { mutableStateOf("22:00") }
    val enabledList = state?.boolArray("scheduleEnabled") ?: List(4) { false }
    val onList = state?.intArray("scheduleOn") ?: List(4) { 0 }
    val offList = state?.intArray("scheduleOff") ?: List(4) { 0 }

    LaunchedEffect(state) {
        if (state != null) {
            enabled = enabledList[channel - 1]
            onTime = minuteText(onList[channel - 1])
            offTime = minuteText(offList[channel - 1])
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Tune, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("CHANNEL TARGET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            ChannelPicker(channel, names) {
                channel = it
                enabled = enabledList[it - 1]
                onTime = minuteText(onList[it - 1])
                offTime = minuteText(offList[it - 1])
            }
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AccessTime, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("TIMER HITUNG MUNDUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            CompactTextField(
                value = minutes,
                onValueChange = { minutes = it.filter(Char::isDigit).take(4) },
                label = "Menit (0 = batal)",
                keyboardType = KeyboardType.Number
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompactButton(
                    text = "Set Timer",
                    enabled = !busy,
                    onClick = {
                        scope.launch {
                            runCatching {
                                api.timer(channel, minutes.toIntOrNull() ?: 0)
                                onRefresh()
                            }.onFailure { onError(it.message ?: "Timer gagal") }
                        }
                    }
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Sisa: ${formatDuration((state?.intArray("timers")?.getOrNull(channel - 1) ?: 0).toLong())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("JADWAL HARIAN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    modifier = Modifier.scale(0.75f),
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary)
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactTextField(
                    value = onTime,
                    onValueChange = { onTime = it },
                    label = "ON (HH:mm)",
                    modifier = Modifier.weight(1f)
                )
                CompactTextField(
                    value = offTime,
                    onValueChange = { offTime = it },
                    label = "OFF (HH:mm)",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            CompactButton(
                text = "Simpan Jadwal",
                onClick = {
                    val a = parseMinute(onTime)
                    val b = parseMinute(offTime)
                    if (a == null || b == null || a == b) {
                        onError("Format waktu harus HH:mm dan jam ON/OFF berbeda")
                    } else {
                        scope.launch {
                            runCatching {
                                api.schedule(channel, enabled, a, b)
                                onRefresh()
                            }.onFailure { onError(it.message ?: "Jadwal gagal") }
                        }
                    }
                }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${if (enabledList[channel - 1]) "Aktif" else "Off"} · ${minuteText(onList[channel - 1])}–${minuteText(offList[channel - 1])}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChannelPicker(value: Int, names: List<String>, onChange: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                text = "CH $value · ${names[value - 1]}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Outlined.KeyboardArrowDown, null, modifier = Modifier.size(14.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            names.forEachIndexed { i, n ->
                DropdownMenuItem(
                    text = { Text("CH ${i + 1} · $n", style = MaterialTheme.typography.bodyMedium) },
                    onClick = {
                        onChange(i + 1)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun WifiPage(
    api: NoviaApi,
    initialBase: String,
    onBase: (String) -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var base by remember(initialBase) { mutableStateOf(initialBase) }
    var ssid by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showWifiPass by remember { mutableStateOf(false) }
    var apSsid by remember { mutableStateOf("") }
    var apPass by remember { mutableStateOf("") }
    var showApPass by remember { mutableStateOf(false) }
    var scan by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PremiumCard {
            Text("ENDPOINT HOST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            CompactTextField(value = base, onValueChange = { base = it }, label = "URL/IP (http://192.168.4.1)")
            Spacer(Modifier.height(6.dp))
            CompactButton(text = "Terapkan", onClick = { onBase(base) })
        }

        PremiumCard {
            Text("WIFI ROUTER (STA)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            CompactTextField(value = ssid, onValueChange = { ssid = it }, label = "SSID Router")
            Spacer(Modifier.height(6.dp))
            CompactSecretField(
                value = pass,
                onValueChange = { pass = it },
                label = "Password Router",
                visible = showWifiPass,
                onToggleVisible = { showWifiPass = !showWifiPass }
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactButton(
                    text = "Simpan",
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching { api.saveWifi(ssid, pass).optString("message", "Tersimpan") }
                                .onSuccess { info = it }
                                .onFailure { onError(it.message ?: "Gagal menyimpan WiFi") }
                            busy = false
                        }
                    }
                )
                CompactOutlinedButton(
                    text = "Lupakan",
                    onClick = {
                        scope.launch {
                            runCatching { api.forgetWifi().optString("message", "Dihapus") }
                                .onSuccess { info = it }
                                .onFailure { onError(it.message ?: "Gagal") }
                        }
                    }
                )
            }
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.WifiFind, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("SCAN WIFI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            CompactButton(
                text = "Pindai Sekitar",
                onClick = {
                    scope.launch {
                        try {
                            api.scanStart()
                            var result = JSONObject().put("scanning", true)
                            repeat(35) {
                                delay(1000)
                                result = api.scanStatus()
                                if (!result.optBoolean("scanning")) return@repeat
                            }
                            val arr = result.optJSONArray("networks")
                            scan = buildString {
                                if (arr == null || arr.length() == 0) append("Tidak ada jaringan")
                                else for (i in 0 until arr.length()) {
                                    val n = arr.getJSONObject(i)
                                    appendLine("${n.optString("ssid", "(hidden)")} · ${n.optInt("rssi")}dBm · CH${n.optInt("channel")}")
                                }
                            }.trim()
                        } catch (e: Exception) {
                            onError(e.message ?: "Scan gagal")
                        }
                    }
                }
            )
            if (scan.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(scan, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        PremiumCard {
            Text("ACCESS POINT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            CompactTextField(value = apSsid, onValueChange = { apSsid = it }, label = "SSID AP Baru")
            Spacer(Modifier.height(6.dp))
            CompactSecretField(
                value = apPass,
                onValueChange = { apPass = it },
                label = "Password AP (8–63)",
                visible = showApPass,
                onToggleVisible = { showApPass = !showApPass }
            )
            Spacer(Modifier.height(6.dp))
            CompactButton(
                text = "Simpan & Restart",
                onClick = {
                    scope.launch {
                        runCatching { api.saveAp(apSsid, apPass).optString("message", "AP diperbarui") }
                            .onSuccess { info = "$it · Sambungkan ulang WiFi." }
                            .onFailure { onError(it.message ?: "Gagal") }
                    }
                }
            )
        }

        if (info.isNotBlank()) {
            Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SystemPage(
    api: NoviaApi,
    channelNames: List<String>,
    onSaveChannelNames: (List<String>) -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var deviceName by remember { mutableStateOf("NOVIA HOME") }
    var mac by remember { mutableStateOf("-") }
    var health by remember { mutableStateOf<JSONObject?>(null) }
    var templateId by remember { mutableStateOf("") }
    var templateName by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    var blynk by remember { mutableStateOf<JSONObject?>(null) }
    var msg by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }

    LaunchedEffect(api) {
        runCatching {
            val d = api.deviceConfig()
            deviceName = d.optString("name", "NOVIA HOME")
            mac = d.optString("mac", "-")
            health = api.health()
            blynk = api.blynkConfig()
            templateId = blynk?.optString("templateId", "") ?: ""
            templateName = blynk?.optString("templateName", "") ?: ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Edit, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("NAMA CHANNEL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                CompactOutlinedButton(text = "Edit", onClick = { showRenameDialog = true })
            }
            Spacer(Modifier.height(4.dp))
            channelNames.forEachIndexed { idx, label ->
                KeyValueRow("CH ${idx + 1}", label)
            }
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.DeveloperBoard, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("PERANGKAT & HEAP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            CompactTextField(value = deviceName, onValueChange = { deviceName = it }, label = "Nama Perangkat")
            Spacer(Modifier.height(6.dp))
            CompactButton(
                text = "Simpan Nama",
                onClick = {
                    scope.launch {
                        runCatching {
                            api.saveDevice(deviceName)
                            msg = "Nama perangkat disimpan"
                        }.onFailure { onError(it.message ?: "Gagal") }
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            KeyValueRow("MAC", mac)
            KeyValueRow("Chip", health?.optString("chipModel", "-") ?: "-")
            KeyValueRow("RSSI / AP", "${health?.optInt("rssi", 0) ?: 0}dBm · ${health?.optInt("apClients", 0) ?: 0} cl")
            KeyValueRow("Heap", "${health?.optInt("freeHeap", 0) ?: 0} B")
            KeyValueRow("Uptime", formatDuration(health?.optLong("uptimeSeconds", 0) ?: 0))
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Bolt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("BLYNK IOT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${if (blynk?.optBoolean("connected") == true) "Terhubung" else "Offline"} · ${if (blynk?.optBoolean("configured") == true) "Siap" else "Kosong"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            CompactTextField(value = templateId, onValueChange = { templateId = it }, label = "Template ID")
            Spacer(Modifier.height(6.dp))
            CompactTextField(value = templateName, onValueChange = { templateName = it }, label = "Template Name")
            Spacer(Modifier.height(6.dp))
            CompactSecretField(
                value = token,
                onValueChange = { token = it },
                label = "Auth Token",
                visible = showToken,
                onToggleVisible = { showToken = !showToken }
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactButton(
                    text = "Simpan",
                    onClick = {
                        scope.launch {
                            runCatching {
                                api.saveBlynk(templateId, templateName, token)
                                msg = "Blynk disimpan"
                                blynk = api.blynkConfig()
                            }.onFailure { onError(it.message ?: "Gagal") }
                        }
                    }
                )
                CompactOutlinedButton(
                    text = "Hapus",
                    onClick = {
                        scope.launch {
                            runCatching {
                                api.clearBlynk()
                                msg = "Blynk dihapus"
                                blynk = api.blynkConfig()
                            }.onFailure { onError(it.message ?: "Gagal") }
                        }
                    }
                )
            }
        }

        if (msg.isNotBlank()) {
            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.Memory, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = "NOVIA HOME · Sidebar UI",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showRenameDialog) {
        val draftNames = remember {
            mutableStateListOf<String>().apply { addAll(channelNames) }
        }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Nama Channel",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    draftNames.forEachIndexed { idx, value ->
                        CompactTextField(
                            value = value,
                            onValueChange = { draftNames[idx] = it.take(24) },
                            label = "Channel ${idx + 1}"
                        )
                    }
                }
            },
            confirmButton = {
                CompactButton(
                    text = "Simpan",
                    onClick = {
                        onSaveChannelNames(draftNames.toList())
                        showRenameDialog = false
                        msg = "Nama channel disimpan"
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Batal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun KeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
    )
}

@Composable
private fun CompactSecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = onToggleVisible, modifier = Modifier.size(26.dp)) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (visible) "Sembunyikan" else "Tampilkan",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        },
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
    )
}

@Composable
private fun CompactButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun CompactOutlinedButton(
    text: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun parseMinute(value: String): Int? = runCatching {
    val p = value.split(":")
    if (p.size != 2) return null
    val h = p[0].toInt()
    val m = p[1].toInt()
    if (h !in 0..23 || m !in 0..59) null else h * 60 + m
}.getOrNull()

private fun minuteText(value: Int): String = String.format(Locale.US, "%02d:%02d", value / 60, value % 60)

private fun formatDuration(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0d"
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return when {
        h > 0 -> "${h}j ${m}m"
        m > 0 -> "${m}m ${s}d"
        else -> "${s}d"
    }
}
