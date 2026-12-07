package com.noviahome.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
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
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Memory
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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

class MainActivity : ComponentActivity() {
    private lateinit var connectivityManager: ConnectivityManager

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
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
        val savedTheme = prefs.getString("theme", "Midnight") ?: "Midnight"
        val defaultNames = listOf("Lampu Depan", "Lampu Tengah", "Lampu Kamar", "Kipas Angin")
        val initialNames = List(4) { idx ->
            prefs.getString("ch_name_${idx + 1}", defaultNames[idx]) ?: defaultNames[idx]
        }

        setContent {
            var selectedTheme by remember { mutableStateOf(savedTheme) }
            val channelNames = remember {
                mutableStateListOf<String>().apply { addAll(initialNames) }
            }
            NoviaTheme(selectedTheme) {
                NoviaApp(
                    initialBase = prefs.getString("base", "http://192.168.4.1") ?: "http://192.168.4.1",
                    saveBase = { prefs.edit().putString("base", it).apply() },
                    selectedTheme = selectedTheme,
                    onThemeChange = {
                        selectedTheme = it
                        prefs.edit().putString("theme", it).apply()
                    },
                    channelNames = channelNames,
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

// Skala tipografi compact yang tajam dan nyaman dibaca di layar terang maupun gelap
private val CompactTypography = Typography(
    headlineSmall = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
    titleLarge = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.25.sp),
    titleMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    titleSmall = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Normal, lineHeight = 15.5.sp),
    bodyMedium = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Normal, lineHeight = 14.5.sp),
    bodySmall = TextStyle(fontSize = 9.8.sp, fontWeight = FontWeight.Normal, lineHeight = 13.5.sp),
    labelLarge = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.35.sp),
    labelMedium = TextStyle(fontSize = 9.8.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontSize = 8.8.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.55.sp)
)

@Composable
private fun NoviaTheme(themeName: String, content: @Composable () -> Unit) {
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
    MaterialTheme(
        colorScheme = colors,
        typography = CompactTypography,
        content = content
    )
}

@Composable
private fun NoviaApp(
    initialBase: String,
    saveBase: (String) -> Unit,
    selectedTheme: String,
    onThemeChange: (String) -> Unit,
    channelNames: List<String>,
    onSaveChannelNames: (List<String>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var base by remember { mutableStateOf(initialBase) }
    var api by remember { mutableStateOf(NoviaApi(base)) }
    var tab by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Menghubungkan...") }
    var isConnected by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var state by remember { mutableStateOf<JSONObject?>(null) }
    var health by remember { mutableStateOf<JSONObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    var lastCommandAt by remember { mutableLongStateOf(0L) }

    fun runTask(success: (JSONObject) -> Unit = {}) {
        scope.launch {
            busy = true
            error = ""
            try {
                val s = api.state()
                state = s
                health = runCatching { api.health() }.getOrNull()
                isConnected = true
                status = "Terhubung · ${s.optString("ip", base.removePrefix("http://"))}"
                success(s)
            } catch (e: Exception) {
                isConnected = false
                status = "Offline · Lokal"
                error = e.message ?: "Gagal menghubungi ESP32"
            } finally {
                delay(120)
                busy = false
            }
        }
    }

    // Background polling dengan jeda aman setelah perintah manual agar tidak race-condition
    LaunchedEffect(api) {
        while (true) {
            val sinceLastCmd = System.currentTimeMillis() - lastCommandAt
            if (!busy && sinceLastCmd > 1600L) {
                runCatching {
                    val s = api.state()
                    if (System.currentTimeMillis() - lastCommandAt > 1600L) {
                        state = s
                        health = runCatching { api.health() }.getOrNull()
                        isConnected = true
                        status = "Terhubung · ${s.optString("ip", base.removePrefix("http://"))}"
                    }
                }.onFailure {
                    if (System.currentTimeMillis() - lastCommandAt > 1600L) {
                        isConnected = false
                        status = "Offline · Lokal"
                    }
                }
            }
            delay(4000)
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
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "NOVIA HOME",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            ConnectionBadge(connected = isConnected)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$status  •  ${state?.optInt("active", 0) ?: 0}/4 Aktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                runTask()
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(15.dp)
                                    .rotate(refreshRotation)
                            )
                        }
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
        },
        bottomBar = {
            PremiumBottomBar(
                selectedTab = tab,
                onSelectTab = {
                    if (tab != it) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tab = it
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            AnimatedVisibility(visible = error.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                targetState = tab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 12 * dir } +
                        fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 12 * dir } +
                            fadeOut(tween(160)))
                },
                label = "pageTransition"
            ) { currentTab ->
                when (currentTab) {
                    0 -> HomePage(
                        state = state,
                        health = health,
                        names = channelNames,
                        busy = busy,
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
                    1 -> AutomationPage(
                        state = state,
                        names = channelNames,
                        busy = busy,
                        api = api,
                        scope = scope,
                        onRefresh = { runTask() },
                        onError = { error = it }
                    )
                    2 -> WifiPage(
                        api = api,
                        initialBase = base,
                        onBase = {
                            base = it
                            api = NoviaApi(it)
                            saveBase(it)
                            runTask()
                        },
                        onError = { error = it }
                    )
                    else -> SystemPage(
                        api = api,
                        selectedTheme = selectedTheme,
                        onThemeChange = onThemeChange,
                        channelNames = channelNames,
                        onSaveChannelNames = onSaveChannelNames,
                        onError = { error = it }
                    )
                }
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
private fun PremiumBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val items = listOf(
        Pair("Home", Icons.Outlined.Home),
        Pair("Otomasi", Icons.Outlined.Schedule),
        Pair("WiFi", Icons.Outlined.Wifi),
        Pair("Sistem", Icons.Outlined.Settings)
    )
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, (label, icon) ->
                val selected = selectedTab == index
                val bgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                    animationSpec = tween(200),
                    label = "navBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "navContent"
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(bgColor)
                        .clickable { onSelectTab(index) }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    if (selected) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor
                        )
                    }
                }
            }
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
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .animateContentSize(animationSpec = tween(200)),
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
    onRelay: (Int, Boolean) -> Unit,
    onMode: (String) -> Unit
) {
    val channels = state?.intArray("channels") ?: List(4) { 0 }
    val timers = state?.intArray("timers") ?: List(4) { 0 }
    val usageSeconds = state?.intArray("usageSeconds") ?: List(4) { 0 }
    val activeCount = channels.count { it == 1 }
    val currentMode = state?.optString("mode", "MANUAL") ?: "MANUAL"
    val timeSynced = state?.optBoolean("timeSynced", false) == true

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(13.dp),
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
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SMART RELAY CONTROLLER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$activeCount dari 4 Channel Menyala",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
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
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(pillBg)
                                            .clickable { onMode(modeItem) }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniStatChip(
                                modifier = Modifier.weight(1f),
                                label = "WIFI STA",
                                value = if (state?.optBoolean("wifi") == true) "Terhubung" else "AP Lokal"
                            )
                            MiniStatChip(
                                modifier = Modifier.weight(1f),
                                label = "BLYNK",
                                value = if (state?.optBoolean("blynk") == true) "Online" else "Offline"
                            )
                            MiniStatChip(
                                modifier = Modifier.weight(1f),
                                label = "NTP / RSSI",
                                value = "${if (timeSynced) "Sync" else "NoNTP"} · ${state?.optInt("rssi", health?.optInt("rssi", 0) ?: 0) ?: 0}dBm"
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "PERANGKAT UTAMA",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        item {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "TELEMETRI JARINGAN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                KeyValueRow("IP Perangkat", state?.optString("ip", "-") ?: "-")
                KeyValueRow("Access Point", "${state?.optString("apSSID", "-") ?: "-"} (${state?.optString("apIP", "192.168.4.1") ?: "-"})")
                KeyValueRow("Uptime", formatDuration(health?.optLong("uptimeSeconds", 0) ?: 0))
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
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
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
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "tileScale"
    )
    val cardBg by animateColorAsState(
        targetValue = if (isOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
        else MaterialTheme.colorScheme.surface,
        animationSpec = tween(220),
        label = "tileBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.outline,
        animationSpec = tween(220),
        label = "tileBorder"
    )

    val deviceIcon = when {
        name.contains("kipas", true) || name.contains("ac", true) || channelIndex == 4 -> Icons.Outlined.AcUnit
        else -> Icons.Outlined.Lightbulb
    }

    val subStatus = when {
        timerSeconds > 0 -> "Timer · ${formatDuration(timerSeconds.toLong())}"
        usageSeconds > 0 -> "CH $channelIndex · ${formatDuration(usageSeconds.toLong())}"
        else -> "CH $channelIndex · ${if (isOn) "Aktif" else "Siaga"}"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onToggle
            ),
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            if (isOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = deviceIcon,
                        contentDescription = null,
                        tint = if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isOn) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isOn) "ON" else "OFF",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isOn) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Tune, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("PILIH CHANNEL TARGET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            ChannelPicker(channel, names) {
                channel = it
                enabled = enabledList[it - 1]
                onTime = minuteText(onList[it - 1])
                offTime = minuteText(offList[it - 1])
            }
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AccessTime, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("TIMER HITUNG MUNDUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            CompactTextField(
                value = minutes,
                onValueChange = { minutes = it.filter(Char::isDigit).take(4) },
                label = "Durasi (menit, 0 = batal)",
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
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Sisa: ${formatDuration((state?.intArray("timers")?.getOrNull(channel - 1) ?: 0).toLong())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("JADWAL HARIAN OTOMATIS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    modifier = Modifier.scale(0.78f),
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary)
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactTextField(
                    value = onTime,
                    onValueChange = { onTime = it },
                    label = "Jam ON (HH:mm)",
                    modifier = Modifier.weight(1f)
                )
                CompactTextField(
                    value = offTime,
                    onValueChange = { offTime = it },
                    label = "Jam OFF (HH:mm)",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${if (enabledList[channel - 1]) "Aktif" else "Off"} · ${minuteText(onList[channel - 1])}–${minuteText(offList[channel - 1])}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = "Mode AUTO menjalankan jadwal berdasarkan waktu NTP internal ESP32.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun ChannelPicker(value: Int, names: List<String>, onChange: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                text = "CH $value · ${names[value - 1]}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Outlined.KeyboardArrowDown, null, modifier = Modifier.size(15.dp))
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PremiumCard {
            Text("ENDPOINT CONTROLLER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            CompactTextField(value = base, onValueChange = { base = it }, label = "Alamat IP/URL (contoh http://192.168.4.1)")
            Spacer(Modifier.height(8.dp))
            CompactButton(text = "Terapkan Alamat", onClick = { onBase(base) })
        }

        PremiumCard {
            Text("WIFI ROUTER (MODE STA)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            CompactTextField(value = ssid, onValueChange = { ssid = it }, label = "Nama WiFi / SSID")
            Spacer(Modifier.height(6.dp))
            CompactSecretField(
                value = pass,
                onValueChange = { pass = it },
                label = "Password Router",
                visible = showWifiPass,
                onToggleVisible = { showWifiPass = !showWifiPass }
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactButton(
                    text = "Simpan WiFi",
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
                Icon(Icons.Outlined.WifiFind, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("PEMINDAI JARINGAN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            CompactButton(
                text = "Pindai WiFi Sekitar",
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
                                if (arr == null || arr.length() == 0) append("Tidak ada jaringan ditemukan")
                                else for (i in 0 until arr.length()) {
                                    val n = arr.getJSONObject(i)
                                    appendLine("${n.optString("ssid", "(hidden)")} · ${n.optInt("rssi")} dBm · CH ${n.optInt("channel")}")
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
            Text("ACCESS POINT ESP32", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            CompactTextField(value = apSsid, onValueChange = { apSsid = it }, label = "SSID Access Point Baru")
            Spacer(Modifier.height(6.dp))
            CompactSecretField(
                value = apPass,
                onValueChange = { apPass = it },
                label = "Password AP (8–63 karakter)",
                visible = showApPass,
                onToggleVisible = { showApPass = !showApPass }
            )
            Spacer(Modifier.height(8.dp))
            CompactButton(
                text = "Simpan & Restart AP",
                onClick = {
                    scope.launch {
                        runCatching { api.saveAp(apSsid, apPass).optString("message", "AP diperbarui") }
                            .onSuccess { info = "$it · Sambungkan ulang WiFi HP." }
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
    selectedTheme: String,
    onThemeChange: (String) -> Unit,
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PremiumCard {
            Text("TEMA ANTARMUKA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Midnight", "Ocean Light", "Nature", "Champagne").forEach { theme ->
                    val active = selectedTheme == theme
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onThemeChange(theme) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = theme.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Edit, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("LABEL CHANNEL RELAY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                CompactOutlinedButton(text = "Ubah Nama", onClick = { showRenameDialog = true })
            }
            Spacer(Modifier.height(6.dp))
            channelNames.forEachIndexed { idx, label ->
                KeyValueRow("Channel ${idx + 1}", label)
            }
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.DeveloperBoard, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("IDENTITAS & DIAGNOSTIK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            CompactTextField(value = deviceName, onValueChange = { deviceName = it }, label = "Nama Perangkat")
            Spacer(Modifier.height(8.dp))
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
            Spacer(Modifier.height(10.dp))
            KeyValueRow("MAC Address", mac)
            KeyValueRow("Chip Model", health?.optString("chipModel", "-") ?: "-")
            KeyValueRow("IP Address", health?.optString("ip", "-") ?: "-")
            KeyValueRow("RSSI / Klien AP", "${health?.optInt("rssi", 0) ?: 0} dBm · ${health?.optInt("apClients", 0) ?: 0} klien")
            KeyValueRow("Free Heap", "${health?.optInt("freeHeap", 0) ?: 0} bytes")
            KeyValueRow("Uptime", formatDuration(health?.optLong("uptimeSeconds", 0) ?: 0))
        }

        PremiumCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Bolt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("INTEGRASI BLYNK CLOUD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Status: ${if (blynk?.optBoolean("connected") == true) "Terhubung" else "Offline"} · ${if (blynk?.optBoolean("configured") == true) "Terkonfigurasi" else "Belum diset"}",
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
                label = "Device Auth Token",
                visible = showToken,
                onToggleVisible = { showToken = !showToken }
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactButton(
                    text = "Simpan Blynk",
                    onClick = {
                        scope.launch {
                            runCatching {
                                api.saveBlynk(templateId, templateName, token)
                                msg = "Konfigurasi Blynk disimpan"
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
                                msg = "Konfigurasi Blynk dihapus"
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
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.Memory, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = "NOVIA HOME Native · v1.0.0 · Compact Premium UI",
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
                    text = "Ubah Nama Channel",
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
                        msg = "Label channel diperbarui"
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
            .padding(vertical = 2.dp),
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
            color = MaterialTheme.colorScheme.onSurface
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
            IconButton(onClick = onToggleVisible, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (visible) "Sembunyikan" else "Tampilkan",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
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
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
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
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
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
