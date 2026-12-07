package com.noviahome.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.UUID

/**
 * Tombol Hamburger Buka/Tutup Sidebar untuk dipasang di TopBar MainActivity.kt
 */
@Composable
fun SidebarToggleButton(
    isOpen: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isOpen) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isOpen) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        IconButton(
            onClick = onToggle,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = if (isOpen) Icons.Outlined.Close else Icons.Outlined.Menu,
                contentDescription = if (isOpen) "Tutup Sidebar" else "Buka Sidebar",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Sidebar Responsif (Bisa Buka/Tutup dengan animasi mulus + Switch Perangkat Lokal/HTTPS Remote)
 */
@Composable
fun ResponsiveNavigationSidebar(
    isOpen: Boolean,
    routes: List<Triple<String, String, ImageVector>>, // key, label, icon
    activeRouteKey: String,
    devices: List<EspDevice>,
    activeDevice: EspDevice,
    isConnected: Boolean,
    onSelectRoute: (String) -> Unit,
    onSelectDevice: (EspDevice) -> Unit,
    onSaveDevices: (List<EspDevice>) -> Unit,
    onCloseSidebar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeviceDialog by remember { mutableStateOf(false) }
    var editingDevice by remember { mutableStateOf<EspDevice?>(null) }

    val sidebarWidth by animateDpAsState(
        targetValue = if (isOpen) 210.dp else 0.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "sidebarWidth"
    )

    AnimatedVisibility(
        modifier = modifier,
        visible = isOpen,
        enter = expandHorizontally(
            animationSpec = tween(240, easing = FastOutSlowInEasing),
            expandFrom = Alignment.Start
        ) + fadeIn(tween(200)),
        exit = shrinkHorizontally(
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            shrinkTowards = Alignment.Start
        ) + fadeOut(tween(150))
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .width(sidebarWidth)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Header Sidebar + Info Mode Koneksi
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "MENU NAVIGASI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (activeDevice.isRemoteHttps)
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (activeDevice.isRemoteHttps) Icons.Outlined.Public else Icons.Outlined.Router,
                                    contentDescription = null,
                                    modifier = Modifier.size(11.dp),
                                    tint = if (activeDevice.isRemoteHttps) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        activeRouteKey == "CLOUD" -> "CLOUD"
                                        activeDevice.isRemoteHttps -> "HTTPS"
                                        else -> "LOKAL"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeRouteKey == "CLOUD" || activeDevice.isRemoteHttps)
                                        MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Daftar Menu Utama
                    routes.forEach { (key, title, icon) ->
                        val active = key == activeRouteKey
                        val bg by animateColorAsState(
                            targetValue = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                            animationSpec = tween(160),
                            label = "navItemBg"
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectRoute(key)
                                    onCloseSidebar() // Otomatis menutup sidebar setelah memilih menu di HP
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(4.dp))

                    // Bagian Perangkat (Lokal & Remote HTTPS/API)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "PERANGKAT & REMOTE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = {
                                editingDevice = null
                                showDeviceDialog = true
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Tambah Perangkat",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    devices.forEach { dev ->
                        val selected = dev.id == activeDevice.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectDevice(dev)
                                    onCloseSidebar()
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                selected && isConnected -> Color(0xFF10B981)
                                                selected -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                            }
                                        )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = dev.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (dev.apiKey.isNotBlank()) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Outlined.Lock,
                                                contentDescription = "API Key Aktif",
                                                modifier = Modifier.size(10.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Text(
                                        text = dev.baseUrl.removePrefix("https://").removePrefix("http://"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingDevice = dev
                                        showDeviceDialog = true
                                    },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit Perangkat",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Footer Status Tunnel / API
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                activeRouteKey == "CLOUD" -> "Mode Cloud Remote Aktif"
                                activeDevice.isRemoteHttps -> "Mode HTTPS Remote Aktif"
                                else -> "Mode Jaringan Lokal"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )
        }
    }

    if (showDeviceDialog) {
        RemoteDeviceDialog(
            initial = editingDevice,
            canDelete = editingDevice != null && devices.size > 1,
            onDismiss = { showDeviceDialog = false },
            onDelete = { target ->
                val updated = devices.filterNot { it.id == target.id }
                onSaveDevices(updated)
                if (activeDevice.id == target.id && updated.isNotEmpty()) {
                    onSelectDevice(updated.first())
                }
                showDeviceDialog = false
            },
            onSave = { saved ->
                val updated = if (editingDevice == null) {
                    devices + saved
                } else {
                    devices.map { if (it.id == saved.id) saved else it }
                }
                onSaveDevices(updated)
                onSelectDevice(saved)
                showDeviceDialog = false
            }
        )
    }
}

@Composable
private fun RemoteDeviceDialog(
    initial: EspDevice?,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onDelete: (EspDevice) -> Unit,
    onSave: (EspDevice) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var baseUrl by remember { mutableStateOf(initial?.baseUrl ?: "https://") }
    var apiKey by remember { mutableStateOf(initial?.apiKey ?: "") }
    var showKey by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah perangkat" else "Edit perangkat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = "" },
                    label = { Text("Nama perangkat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it; validationError = "" },
                    label = { Text("URL lokal / HTTPS") },
                    placeholder = { Text("192.168.4.1 atau https://rumah.example.com") },
                    supportingText = { Text("IP lokal memakai HTTP; domain publik otomatis HTTPS") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key (opsional)") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Outlined.Close else Icons.Outlined.Lock,
                                contentDescription = if (showKey) "Sembunyikan API Key" else "Tampilkan API Key"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError.isNotBlank()) {
                    Text(validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "Catatan: API Key hanya melindungi akses jika server, proxy, atau firmware juga memvalidasi header autentikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val cleanName = name.trim()
                val normalized = runCatching { NoviaApi.normalizeBaseUrl(baseUrl) }
                    .getOrElse {
                        validationError = it.message ?: "URL tidak valid"
                        return@Button
                    }
                if (cleanName.isBlank()) {
                    validationError = "Nama perangkat wajib diisi"
                    return@Button
                }
                onSave(
                    EspDevice(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        name = cleanName,
                        baseUrl = normalized,
                        apiKey = apiKey.trim(),
                        protocol = initial?.protocol ?: "NOVIA_REST",
                        isDefault = initial?.isDefault ?: false
                    )
                )
            }) { Text("Simpan") }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canDelete && initial != null) {
                    TextButton(onClick = { onDelete(initial) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                        Text("Hapus")
                    }
                }
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        }
    )
}
