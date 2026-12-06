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
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

class MainActivity : ComponentActivity() {
    private lateinit var cm: ConnectivityManager
    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) cm.bindProcessToNetwork(network)
        }
        override fun onLost(network: Network) { bindWifi() }
    }
    private fun bindWifi() {
        val network = cm.allNetworks.firstOrNull { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true }
        if (network != null) cm.bindProcessToNetwork(network)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
        cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        runCatching { cm.registerNetworkCallback(NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), wifiCallback) }
        bindWifi()
        val repo = UniversalRepository(this)
        setContent { var theme by remember { mutableStateOf(repo.theme()) }; UniversalTheme(theme) { UniversalApp(repo, theme, { theme = it; repo.saveTheme(it) }) } }
    }
    override fun onResume() { super.onResume(); if (::cm.isInitialized) bindWifi() }
    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) { @Suppress("DEPRECATION") window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN) } }
    override fun onDestroy() { if (::cm.isInitialized) { runCatching { cm.unregisterNetworkCallback(wifiCallback) }; cm.bindProcessToNetwork(null) }; super.onDestroy() }
}

@Composable
private fun UniversalTheme(name: String, content: @Composable () -> Unit) {
    val scheme = when (name) {
        "Midnight" -> darkColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF9FC5FF), secondary = androidx.compose.ui.graphics.Color(0xFFB8C9E5), background = androidx.compose.ui.graphics.Color(0xFF101827), surface = androidx.compose.ui.graphics.Color(0xFF1B2638))
        "Nature" -> lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF52745B), secondary = androidx.compose.ui.graphics.Color(0xFF78927A), background = androidx.compose.ui.graphics.Color(0xFFF1F5EF))
        "Champagne" -> lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF8A6745), secondary = androidx.compose.ui.graphics.Color(0xFFAA8C6B), background = androidx.compose.ui.graphics.Color(0xFFF7F1E8))
        else -> lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF356B9A), secondary = androidx.compose.ui.graphics.Color(0xFF638BAE), background = androidx.compose.ui.graphics.Color(0xFFF1F6FA))
    }
    MaterialTheme(colorScheme = scheme, shapes = Shapes(small = RoundedCornerShape(16.dp), medium = RoundedCornerShape(22.dp), large = RoundedCornerShape(28.dp)), content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniversalApp(repo: UniversalRepository, theme: String, onTheme: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf(repo.devices()) }
    var selectedId by remember { mutableStateOf(devices.firstOrNull()?.id.orEmpty()) }
    val selected = devices.firstOrNull { it.id == selectedId } ?: devices.firstOrNull()
    var components by remember(selectedId) { mutableStateOf(if (selectedId.isNotBlank()) repo.components(selectedId) else emptyList()) }
    var api by remember(selectedId) { mutableStateOf(selected?.let { NoviaApi(it.baseUrl) }) }
    var state by remember(selectedId) { mutableStateOf<JSONObject?>(null) }
    var health by remember(selectedId) { mutableStateOf<JSONObject?>(null) }
    var status by remember(selectedId) { mutableStateOf("Belum terhubung") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var showAddDevice by remember { mutableStateOf(false) }
    var showAddComponent by remember { mutableStateOf(false) }

    fun refresh() { val client = api ?: return; scope.launch { try { val s = client.state(); state = s; health = runCatching { client.health() }.getOrNull(); status = "Terhubung · ${s.optString("ip", selected?.baseUrl ?: "")}"; error = "" } catch (e: Exception) { status = "Tidak terhubung"; error = e.message ?: "Gagal menghubungi perangkat" } } }
    LaunchedEffect(selectedId, api) {
        while (true) {
            val client = api
            if (client != null && !busy) {
                runCatching { val s = client.state(); state = s; health = runCatching { client.health() }.getOrNull(); status = "Terhubung · ${s.optString("ip", "")}" }.onFailure { status = "Tidak terhubung" }
            }
            delay(4500)
        }
    }
    fun persistComponents(list: List<DashboardComponent>) { components = list; selected?.let { repo.saveComponents(it.id, list) } }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val navItems = listOf("Dashboard", "Perangkat", "Otomasi", "Jaringan", "Sistem")
    val navIcons = listOf(Icons.Default.Dashboard, Icons.Default.Devices, Icons.Default.Schedule, Icons.Default.Wifi, Icons.Default.Settings)
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Icon(Icons.Default.Home, null, modifier = Modifier.padding(14.dp).size(34.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("NOVIA HOME", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("SMART HOME CONTROL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Text("MENU UTAMA", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp))
                    navItems.forEachIndexed { i, label ->
                        NavigationDrawerItem(
                            label = { Text(label, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal) },
                            selected = tab == i,
                            onClick = { tab = i; scope.launch { drawerState.close() } },
                            icon = { Icon(navIcons[i], null) },
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (selected != null) {
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Memory, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(selected.name, fontWeight = FontWeight.SemiBold)
                                Text(selected.baseUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = { IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, "Buka menu") } },
                    title = { Column { Text("NOVIA HOME", fontWeight = FontWeight.ExtraBold); Text("UNIVERSAL ESP CONTROLLER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
                    actions = { IconButton(onClick = { refresh() }) { Icon(Icons.Default.Refresh, "Refresh") } }
                )
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                if (selected != null) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(onClick = { tab = 1 }, label = { Text(selected.name, maxLines = 1) }, leadingIcon = { Icon(Icons.Default.Memory, null) })
                    Spacer(Modifier.width(8.dp)); Text(status, style = MaterialTheme.typography.labelSmall, color = if (status.startsWith("Terhubung")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, maxLines = 1)
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall)
                when (tab) {
                    0 -> DashboardScreen(selected, components, state, busy, onAdd = { showAddComponent = true }, onToggle = { component, on ->
                        val client = api
                        if (client != null && component.type == "RELAY") scope.launch { busy = true; runCatching { client.setRelay(component.channel, on); state = client.state() }.onFailure { error = it.message ?: "Kontrol gagal" }; busy = false }
                    }, onMove = { component, delta -> val idx = components.indexOfFirst { it.id == component.id }; val to = (idx + delta).coerceIn(0, components.lastIndex); if (idx >= 0 && to in components.indices) { val list = components.toMutableList(); val item = list.removeAt(idx); list.add(to, item); persistComponents(list) } }, onResize = { component -> persistComponents(components.map { if (it.id == component.id) it.copy(size = if (it.size >= 3) 1 else it.size + 1) else it }) }, onRemove = { component -> persistComponents(components.filterNot { item -> item.id == component.id }) })
                    1 -> DeviceManagerScreen(devices, selectedId, onSelect = { selectedId = it; tab = 0 }, onAdd = { showAddDevice = true }, onDelete = { id -> if (devices.size > 1) { devices = devices.filterNot { it.id == id }; repo.saveDevices(devices); if (selectedId == id) selectedId = devices.first().id } }, onEdit = { old, name, url -> devices = devices.map { if (it.id == old.id) old.copy(name = name, baseUrl = url) else it }; repo.saveDevices(devices); if (selectedId == old.id) { api = NoviaApi(url); refresh() } })
                    2 -> AutomationScreen(api, state, selected?.name ?: "", busy, { error = it }, { refresh() })
                    3 -> NetworkScreen(api, selected, onSaveAddress = { url -> selected?.let { d -> devices = devices.map { if (it.id == d.id) d.copy(baseUrl = url) else it }; repo.saveDevices(devices); repo.saveLegacyBase(url); api = NoviaApi(url); refresh() } }, onError = { error = it })
                    else -> SettingsScreen(theme, onTheme, health, selected, api, { error = it })
                }
            }
        }
    }
    if (showAddDevice) AddDeviceDialog(onDismiss = { showAddDevice = false }, onSave = { name, url -> val d = EspDevice(UUID.randomUUID().toString(), name, url); devices = devices + d; repo.saveDevices(devices); selectedId = d.id; showAddDevice = false; tab = 0 })
    if (showAddComponent && selected != null) AddComponentDialog(onDismiss = { showAddComponent = false }, onSave = { title, type, channel -> persistComponents(components + DashboardComponent(UUID.randomUUID().toString(), selected.id, title, type, channel)); showAddComponent = false })
}

@OptIn(ExperimentalLayoutApi::class)
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DashboardScreen(
    device: EspDevice?,
    components: List<DashboardComponent>,
    state: JSONObject?,
    busy: Boolean,
    onAdd: () -> Unit,
    onToggle: (DashboardComponent, Boolean) -> Unit,
    onMove: (DashboardComponent, Int) -> Unit,
    onResize: (DashboardComponent) -> Unit,
    onRemove: (DashboardComponent) -> Unit
) {
    if (device == null) {
        EmptyState("Belum ada perangkat", "Tambahkan ESP32 pertama melalui menu Perangkat")
        return
    }

    val relays = state?.intArray("channels") ?: List(4) { 0 }
    var editMode by remember(device.id) { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Dashboard", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Text(device.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(onClick = { editMode = !editMode }) {
                Icon(if (editMode) Icons.Default.Check else Icons.Default.Edit, null)
                Spacer(Modifier.width(5.dp))
                Text(if (editMode) "Selesai" else "Atur")
            }
            Spacer(Modifier.width(6.dp))
            FilledIconButton(onClick = onAdd) { Icon(Icons.Default.Add, "Tambah komponen") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryCard("KOMPONEN", "${components.count { it.enabled }}", Modifier.weight(1f))
            SummaryCard("RELAY AKTIF", "${relays.count { it == 1 }}", Modifier.weight(1f))
        }

        if (editMode) {
            Text(
                "Tekan dan tahan kartu untuk menggeser. Tombol ukuran mengubah lebar kartu.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (components.none { it.enabled }) {
            EmptyState("Dashboard masih kosong", "Tekan + untuk menambahkan kontrol atau sensor")
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val gap = 8.dp
                val cellWidth = (maxWidth - gap * 3) / 4
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 4,
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    components.filter { it.enabled }.forEach { c ->
                        var dragX by remember(c.id, editMode) { mutableFloatStateOf(0f) }
                        var dragY by remember(c.id, editMode) { mutableFloatStateOf(0f) }
                        val span = c.size.coerceIn(1, 4)
                        val cardWidth = cellWidth * span + gap * (span - 1)
                        Card(
                            modifier = Modifier
                                .width(cardWidth)
                                .animateContentSize()
                                .then(
                                    if (editMode) Modifier.pointerInput(c.id, editMode) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { dragX = 0f; dragY = 0f },
                                            onDragEnd = {
                                                val distance = if (kotlin.math.abs(dragX) > kotlin.math.abs(dragY)) dragX else dragY
                                                val steps = (distance / 72f).roundToInt()
                                                if (steps != 0) onMove(c, steps)
                                                dragX = 0f
                                                dragY = 0f
                                            },
                                            onDragCancel = { dragX = 0f; dragY = 0f },
                                            onDrag = { change, amount ->
                                                dragX += amount.x
                                                dragY += amount.y
                                                change.consume()
                                            }
                                        )
                                    } else Modifier
                                ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (editMode) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = .72f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (editMode) 1.dp else 3.dp),
                            shape = RoundedCornerShape(17.dp)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    componentIcon(c.type),
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(23.dp)
                                )
                                Text(
                                    c.title,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    minLines = 2,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    lineHeight = MaterialTheme.typography.labelSmall.lineHeight
                                )
                                if (c.type == "RELAY") {
                                    val isOn = relays.getOrNull(c.channel - 1) == 1
                                    Text(
                                        if (isOn) "ON" else "OFF",
                                        color = if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Surface(
                                        onClick = { if (!editMode && !busy) onToggle(c, !isOn) },
                                        enabled = !editMode && !busy,
                                        shape = RoundedCornerShape(50),
                                        color = if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Box(
                                            Modifier.width(38.dp).height(22.dp).padding(3.dp),
                                            contentAlignment = if (isOn) Alignment.CenterEnd else Alignment.CenterStart
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            ) {}
                                        }
                                    }
                                    Text("CH${c.channel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    Text(
                                        when (c.type) {
                                            "TEMPERATURE", "HUMIDITY", "POWER" -> "Belum ada data"
                                            else -> "Belum aktif"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (editMode) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onResize(c) },
                                            modifier = Modifier.size(30.dp)
                                        ) { Icon(Icons.Default.AspectRatio, "Ubah ukuran", modifier = Modifier.size(17.dp)) }
                                        IconButton(
                                            onClick = { onRemove(c) },
                                            modifier = Modifier.size(30.dp)
                                        ) { Icon(Icons.Default.DeleteOutline, "Hapus", modifier = Modifier.size(17.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceManagerScreen(devices: List<EspDevice>, selectedId: String, onSelect: (String) -> Unit, onAdd: () -> Unit, onDelete: (String) -> Unit, onEdit: (EspDevice, String, String) -> Unit) {
    var editing by remember { mutableStateOf<EspDevice?>(null) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("Device Manager", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Button(onClick = onAdd) { Icon(Icons.Default.Add, null); Text("Tambah") } }
        Text("Setiap ESP memiliki alamat, status, dan dashboard masing-masing.", style = MaterialTheme.typography.bodySmall)
        devices.forEach { d -> Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (d.id == selectedId) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)) { Column(Modifier.padding(14.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Memory, null); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text(d.name, fontWeight = FontWeight.Bold); Text(d.baseUrl, style = MaterialTheme.typography.bodySmall); Text(if (d.protocol == "NOVIA_REST") "NOVIA REST adapter" else d.protocol, style = MaterialTheme.typography.labelSmall) }; if (d.id == selectedId) Icon(Icons.Default.CheckCircle, "Aktif") }; Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) { TextButton(onClick = { onSelect(d.id) }) { Text("Gunakan") }; TextButton(onClick = { editing = d }) { Text("Edit") }; if (devices.size > 1) TextButton(onClick = { onDelete(d.id) }) { Text("Hapus", color = MaterialTheme.colorScheme.error) } } } } }
    }
    editing?.let { d -> AddDeviceDialog(initialName = d.name, initialUrl = d.baseUrl, title = "Edit perangkat", onDismiss = { editing = null }, onSave = { n, u -> onEdit(d, n, u); editing = null }) }
}

@Composable
private fun AddDeviceDialog(initialName: String = "", initialUrl: String = "http://192.168.4.1", title: String = "Tambah perangkat ESP", onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(initialName) }; var url by remember { mutableStateOf(initialUrl) }; var protocol by remember { mutableStateOf("NOVIA_REST") }; var invalid by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(name, { name = it }, label = { Text("Nama perangkat") }, singleLine = true); OutlinedTextField(url, { url = it }, label = { Text("Alamat dasar / URL") }, singleLine = true); Text("Adapter protokol"); Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(protocol == "NOVIA_REST", { protocol = "NOVIA_REST" }); Text("NOVIA REST") }; Text("Adapter lain akan ditambahkan pada tahap protokol modular.", style = MaterialTheme.typography.bodySmall); if (invalid) Text("Nama dan alamat URL http(s) wajib diisi.", color = MaterialTheme.colorScheme.error) } }, confirmButton = { TextButton(onClick = { val u = url.trim().trimEnd('/'); if (name.isBlank() || !(u.startsWith("http://") || u.startsWith("https://"))) invalid = true else onSave(name.trim(), u) }) { Text("Simpan") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } })
}

@Composable
private fun AddComponentDialog(onDismiss: () -> Unit, onSave: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }; var type by remember { mutableStateOf("RELAY") }; var channel by remember { mutableIntStateOf(1) }; var expanded by remember { mutableStateOf(false) }; var invalid by remember { mutableStateOf(false) }
    val types = listOf("RELAY", "TEMPERATURE", "HUMIDITY", "DIMMER", "POWER", "SERVO", "MOTOR", "GENERIC")
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Tambah komponen dashboard") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(name, { name = it }, label = { Text("Nama komponen") }, singleLine = true); Box { OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text("Jenis: ${typeLabel(type)}"); Spacer(Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }; DropdownMenu(expanded, { expanded = false }) { types.forEach { DropdownMenuItem(text = { Text(typeLabel(it)) }, onClick = { type = it; expanded = false }) } } }; if (type == "RELAY") { Text("Kanal relay firmware"); Row { (1..4).forEach { n -> FilterChip(selected = channel == n, onClick = { channel = n }, label = { Text("CH$n") }, modifier = Modifier.padding(end = 4.dp)) } } }; if (invalid) Text("Nama komponen wajib diisi.", color = MaterialTheme.colorScheme.error) } }, confirmButton = { TextButton(onClick = { if (name.isBlank()) invalid = true else onSave(name.trim(), type, channel) }) { Text("Tambahkan") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } })
}

@Composable
private fun AutomationScreen(api: NoviaApi?, state: JSONObject?, deviceName: String, busy: Boolean, onError: (String) -> Unit, onRefresh: () -> Unit) {
    val scope = rememberCoroutineScope(); var channel by remember { mutableIntStateOf(1) }; var minutes by remember { mutableStateOf("30") }; var enabled by remember { mutableStateOf(false) }; var onTime by remember { mutableStateOf("07:00") }; var offTime by remember { mutableStateOf("22:00") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Otomasi · $deviceName", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Timer relay", fontWeight = FontWeight.Bold); ChannelSelector(channel) { channel = it }; OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(4) }, label = { Text("Durasi menit (0 = batal)") }, modifier = Modifier.fillMaxWidth()); Button(enabled = api != null && !busy, onClick = { scope.launch { runCatching { api!!.timer(channel, minutes.toIntOrNull() ?: 0); onRefresh() }.onFailure { onError(it.message ?: "Timer gagal") } } }) { Text("Simpan timer") }; Text("Sisa: ${state?.intArray("timers")?.getOrNull(channel - 1) ?: 0} detik") } }
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Jadwal harian", fontWeight = FontWeight.Bold); ChannelSelector(channel) { channel = it }; Row(verticalAlignment = Alignment.CenterVertically) { Text("Jadwal aktif"); Spacer(Modifier.weight(1f)); Switch(enabled, { enabled = it }) }; OutlinedTextField(onTime, { onTime = it }, label = { Text("Jam ON (HH:mm)") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(offTime, { offTime = it }, label = { Text("Jam OFF (HH:mm)") }, modifier = Modifier.fillMaxWidth()); Button(enabled = api != null && !busy, onClick = { val a = parseMinute(onTime); val b = parseMinute(offTime); if (a == null || b == null || a == b) onError("Format jam tidak valid") else scope.launch { runCatching { api!!.schedule(channel, enabled, a, b); onRefresh() }.onFailure { onError(it.message ?: "Jadwal gagal") } } }) { Text("Simpan jadwal") }; Text("Jadwal tersimpan: ${state?.boolArray("scheduleEnabled")?.getOrNull(channel - 1) == true}") } }
        Text("Fitur timer dan jadwal memakai endpoint firmware NOVIA HOME. Adapter perangkat lain dapat menyediakan otomasi sendiri.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ChannelSelector(value: Int, onChange: (Int) -> Unit) { Row { (1..4).forEach { n -> FilterChip(selected = value == n, onClick = { onChange(n) }, label = { Text("CH$n") }, modifier = Modifier.padding(end = 5.dp)) } } }

@Composable
private fun NetworkScreen(api: NoviaApi?, device: EspDevice?, onSaveAddress: (String) -> Unit, onError: (String) -> Unit) {
    val scope = rememberCoroutineScope(); var address by remember(device?.id) { mutableStateOf(device?.baseUrl ?: "") }; var ssid by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; var apName by remember { mutableStateOf("") }; var apPassword by remember { mutableStateOf("") }; var info by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Jaringan perangkat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Alamat ESP", fontWeight = FontWeight.Bold); OutlinedTextField(address, { address = it }, label = { Text("http://alamat-esp") }, modifier = Modifier.fillMaxWidth()); Button(onClick = { if (address.startsWith("http://") || address.startsWith("https://")) onSaveAddress(address.trim().trimEnd('/')) else onError("Alamat harus diawali http:// atau https://") }) { Text("Simpan alamat") } } }
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("WiFi router (STA)", fontWeight = FontWeight.Bold); OutlinedTextField(ssid, { ssid = it }, label = { Text("SSID") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(password, { password = it }, label = { Text("Password WiFi") }, modifier = Modifier.fillMaxWidth()); Button(enabled = api != null && !busy, onClick = { scope.launch { busy = true; runCatching { api!!.saveWifi(ssid, password).optString("message", "Konfigurasi dikirim") }.onSuccess { info = it }.onFailure { onError(it.message ?: "Gagal") }; busy = false } }) { Text("Simpan WiFi") }; OutlinedButton(enabled = api != null && !busy, onClick = { scope.launch { runCatching { api!!.forgetWifi().optString("message", "Konfigurasi dihapus") }.onSuccess { info = it }.onFailure { onError(it.message ?: "Gagal") } } }) { Text("Lupakan WiFi") } } }
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Access Point ESP", fontWeight = FontWeight.Bold); OutlinedTextField(apName, { apName = it }, label = { Text("Nama AP baru") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(apPassword, { apPassword = it }, label = { Text("Password AP (8–63 karakter)") }, modifier = Modifier.fillMaxWidth()); Button(enabled = api != null && !busy, onClick = { if (apPassword.length !in 8..63) onError("Password AP harus 8–63 karakter") else scope.launch { runCatching { api!!.saveAp(apName, apPassword).optString("message", "AP disimpan") }.onSuccess { info = "$it · sambungkan ulang ke AP baru" }.onFailure { onError(it.message ?: "Gagal") } } }) { Text("Simpan AP") } } }
        if (info.isNotBlank()) Text(info, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SettingsScreen(theme: String, onTheme: (String) -> Unit, health: JSONObject?, device: EspDevice?, api: NoviaApi?, onError: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var templateId by remember { mutableStateOf("") }
    var templateName by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var blynkStatus by remember { mutableStateOf("Memuat konfigurasi…") }
    LaunchedEffect(api) {
        if (api != null) runCatching { val cfg = api.blynkConfig(); templateId = cfg.optString("templateId", ""); templateName = cfg.optString("templateName", ""); blynkStatus = if (cfg.optBoolean("connected")) "Terhubung" else if (cfg.optBoolean("configured")) "Terkonfigurasi · belum online" else "Belum dikonfigurasi" }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tampilan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(12.dp)) { listOf("Ocean Light", "Midnight", "Nature", "Champagne").forEach { Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(theme == it, { onTheme(it) }); Text(it) } } } }
        Text("Informasi perangkat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { Text("${device?.name ?: "-"}", fontWeight = FontWeight.Bold); Text("URL: ${device?.baseUrl ?: "-"}"); Text("Protokol: ${device?.protocol ?: "-"}"); Divider(); Text("Chip: ${health?.optString("chipModel", "Belum tersedia")}"); Text("IP: ${health?.optString("ip", "-")}"); Text("RSSI: ${health?.optInt("rssi", 0)} dBm"); Text("Heap bebas: ${health?.optInt("freeHeap", 0)} byte"); Text("Klien AP: ${health?.optInt("apClients", 0)}"); Text("Uptime: ${health?.optLong("uptimeSeconds", 0)} detik") } }
        Text("Blynk IoT", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Status: $blynkStatus", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(templateId, { templateId = it }, label = { Text("Blynk Template ID") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(templateName, { templateName = it }, label = { Text("Blynk Template Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(token, { token = it }, label = { Text("Device Auth Token") }, modifier = Modifier.fillMaxWidth())
            Button(enabled = api != null, onClick = { scope.launch { runCatching { api!!.saveBlynk(templateId, templateName, token); val cfg = api!!.blynkConfig(); blynkStatus = if (cfg.optBoolean("configured")) "Terkonfigurasi" else "Belum dikonfigurasi" }.onFailure { onError(it.message ?: "Gagal menyimpan Blynk") } } }) { Text("Simpan konfigurasi Blynk") }
            OutlinedButton(enabled = api != null, onClick = { scope.launch { runCatching { api!!.clearBlynk(); templateId = ""; templateName = ""; token = ""; blynkStatus = "Belum dikonfigurasi" }.onFailure { onError(it.message ?: "Gagal menghapus Blynk") } } }) { Text("Hapus konfigurasi Blynk") }
            Text("Konfigurasi disimpan pada ESP yang sedang dipilih. Setiap ESP memiliki token dan Template Blynk sendiri.", style = MaterialTheme.typography.bodySmall)
        } }
        Text("NOVIA HOME Universal · Android 10+", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier = Modifier) { Card(modifier) { Column(Modifier.padding(14.dp)) { Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); Text(label, style = MaterialTheme.typography.labelSmall) } } }
@Composable
private fun EmptyState(title: String, subtitle: String) { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.AddToHomeScreen, null, tint = MaterialTheme.colorScheme.primary); Text(title, fontWeight = FontWeight.Bold); Text(subtitle, style = MaterialTheme.typography.bodySmall) } } }
private fun componentIcon(type: String) = when (type) { "RELAY" -> Icons.Default.ToggleOn; "TEMPERATURE" -> Icons.Default.Thermostat; "HUMIDITY" -> Icons.Default.WaterDrop; "POWER" -> Icons.Default.ElectricBolt; "DIMMER" -> Icons.Default.LightMode; "SERVO" -> Icons.Default.Settings; "MOTOR" -> Icons.Default.RotateRight; else -> Icons.Default.Extension }
private fun componentSubtitle(c: DashboardComponent) = when (c.type) { "RELAY" -> "Relay · CH${c.channel}"; "TEMPERATURE" -> "Sensor suhu"; "HUMIDITY" -> "Sensor kelembapan"; "POWER" -> "Monitoring daya"; else -> typeLabel(c.type) }
private fun typeLabel(type: String) = when (type) { "RELAY" -> "Relay / Saklar"; "TEMPERATURE" -> "Suhu"; "HUMIDITY" -> "Kelembapan"; "DIMMER" -> "Dimmer"; "POWER" -> "Monitoring daya"; "SERVO" -> "Servo"; "MOTOR" -> "Motor"; else -> "Komponen umum" }
private fun parseMinute(value: String): Int? = runCatching { val p = value.split(":"); if (p.size != 2) return null; val h = p[0].toInt(); val m = p[1].toInt(); if (h !in 0..23 || m !in 0..59) null else h * 60 + m }.getOrNull()
