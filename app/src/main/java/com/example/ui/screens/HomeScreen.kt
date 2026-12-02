package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameAssetSlot
import com.example.data.StorageMode
import com.example.ui.components.EmulatorActionCluster
import com.example.ui.components.EmulatorAnalogJoystick
import com.example.ui.components.EmulatorDPad
import com.example.ui.components.GameHubVirtualGamepadOverlay
import com.example.ui.viewmodel.MainViewModel

@Composable
fun HomeScreen(viewModel: MainViewModel) {
    val storageState by viewModel.storageState.collectAsState()
    val touchHudConfig by viewModel.touchHudConfig.collectAsState()
    val isLinked by viewModel.isGameLinked.collectAsState()
    val gamePath by viewModel.gameDirectoryPath.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val fps by viewModel.currentFps.collectAsState()

    var pendingSlot by remember { mutableStateOf<GameAssetSlot?>(null) }

    val rootFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.linkSafRootDirectory(uri)
        }
    }

    val slotFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        val slot = pendingSlot
        if (uri != null && slot != null) {
            viewModel.linkSlotFolder(slot, uri)
        }
        pendingSlot = null
    }

    val zipModPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importZipMod(uri)
        }
    }

    if (isPlaying) {
        BackHandler {
            viewModel.toggleGamePlay()
        }

        // Game Runtime Container Screen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF141824), Color(0xFF0E111A), Color.Black)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = "Game Running",
                        tint = touchHudConfig.theme.accent.copy(alpha = 0.85f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "GT SA PC ENGINE RUNNING",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = storageState.verifiedSummary,
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
            }

            // Discreet Top-Center Floating Telemetry + Mini Exit Pill (no giant Exit button)
            Surface(
                color = Color.Black.copy(alpha = 0.48f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                ) {
                    Text(
                        text = "$fps FPS",
                        color = Color(0xFF81C784),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { viewModel.toggleGamePlay() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("exit_game_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Salir del juego",
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            var hudInputLabel by remember {
                mutableStateOf(
                    if (touchHudConfig.isGameHubLayout) "${touchHudConfig.theme.displayName} listo" else "Joystick listo"
                )
            }

            // Touch Controls Overlay (GameHub XInput or Classic Emulator Style)
            if (touchHudConfig.isGameHubLayout) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                ) {
                    GameHubVirtualGamepadOverlay(
                        config = touchHudConfig,
                        interactive = true,
                        showTopTriggers = true,
                        onInputFeedback = { feedback -> hudInputLabel = feedback }
                    )

                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 44.dp)
                    ) {
                        Text(
                            text = hudInputLabel,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = hudInputLabel,
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (touchHudConfig.showDPadCross) {
                                EmulatorDPad(
                                    size = (92f * touchHudConfig.scale).dp,
                                    opacity = touchHudConfig.opacity,
                                    theme = touchHudConfig.theme,
                                    accentColor = touchHudConfig.theme.accent,
                                    hapticEnabled = touchHudConfig.hapticFeedback,
                                    interactive = true,
                                    onDirectionTap = { dir -> hudInputLabel = "D-Pad: $dir" }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            EmulatorAnalogJoystick(
                                size = (132f * touchHudConfig.scale).dp,
                                stickLabel = "L",
                                opacity = touchHudConfig.opacity,
                                theme = touchHudConfig.theme,
                                accentColor = touchHudConfig.theme.accent,
                                hapticEnabled = touchHudConfig.hapticFeedback,
                                interactive = true,
                                onMove = { x, y ->
                                    hudInputLabel = if (x == 0f && y == 0f) {
                                        "Joystick listo"
                                    } else {
                                        String.format("Stick X:%.2f Y:%.2f", x, -y)
                                    }
                                }
                            )
                        }

                        EmulatorActionCluster(
                            scale = touchHudConfig.scale,
                            opacity = touchHudConfig.opacity,
                            theme = touchHudConfig.theme,
                            hapticEnabled = touchHudConfig.hapticFeedback,
                            interactive = true,
                            onActionPressed = { action -> hudInputLabel = action }
                        )
                    }
                }
            }
        }
    } else {
        // Launcher Dashboard
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFE65100), Color(0xFF6A1B9A), Color(0xFF1A237E))
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column {
                        Badge { Text("Native PC Port • Android 12-17 SAF Ready") }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Grand Theft Auto: SA",
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Carga los archivos originales de PC desde Android/data, una carpeta en la raíz del sistema o mapeando carpeta por carpeta.",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = { viewModel.toggleGamePlay() },
                            enabled = isLinked && !storageState.isSyncing,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("launch_game_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isLinked) "INICIAR GT SA" else "ASIGNA LOS ARCHIVOS DE PC PRIMERO",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }

            // Storage & Directory Mapper Card (GDroid / Source Port Style)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.FolderSpecial,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Rutas de Juego (Android 12–17+)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                Text(
                                    text = "Elige cómo leer las carpetas sin bloqueos del sistema",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.rescanStorage() },
                            modifier = Modifier.testTag("rescan_storage_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Re-escanear carpetas")
                        }
                    }

                    // Mode Selector Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = storageState.mode == StorageMode.APP_DATA,
                            onClick = { viewModel.selectStorageMode(StorageMode.APP_DATA) },
                            label = { Text("Android/data") },
                            leadingIcon = {
                                Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("mode_app_data_chip")
                        )
                        FilterChip(
                            selected = storageState.mode == StorageMode.ROOT_SAF,
                            onClick = { viewModel.selectStorageMode(StorageMode.ROOT_SAF) },
                            label = { Text("Carpeta en raíz") },
                            leadingIcon = {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("mode_root_saf_chip")
                        )
                        FilterChip(
                            selected = storageState.mode == StorageMode.PER_FOLDER,
                            onClick = { viewModel.selectStorageMode(StorageMode.PER_FOLDER) },
                            label = { Text("Carpeta por carpeta") },
                            leadingIcon = {
                                Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("mode_per_folder_chip")
                        )
                    }

                    // Mode-specific actions
                    when (storageState.mode) {
                        StorageMode.APP_DATA -> {
                            Text(
                                text = "Carpeta privada en Android/data ya inicializada. Copia aquí tus carpetas de PC (models, audio, data, text) y pon mods .zip en Mods/:",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${storageState.appDataRootPath}\nMods (.zip): ${storageState.modsDirPath}",
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(10.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.initAppDataDirectory() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("init_appdata_button")
                                ) {
                                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Crear carpetas", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        zipModPickerLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_import_zip_button")
                                ) {
                                    Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cargar Mod .zip", fontSize = 12.sp)
                                }
                            }
                        }

                        StorageMode.ROOT_SAF -> {
                            Text(
                                text = "Crea una carpeta en la raíz de tu almacenamiento (ej. /GT_SA) con los archivos de PC y selecciónala aquí con permiso persistente para Android 12–17:",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { rootFolderPickerLauncher.launch(null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("select_folder_button")
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (storageState.safRootUri != null) "Cambiar carpeta raíz" else "Elegir carpeta en raíz (SAF)"
                                )
                            }
                            if (storageState.safRootUri != null) {
                                Button(
                                    onClick = { viewModel.syncMappedFilesToAppData() },
                                    enabled = !storageState.isSyncing,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sync_to_appdata_button")
                                ) {
                                    Icon(Icons.Default.Sync, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Importar a Android/data (Modo GDroid)")
                                }
                            }
                        }

                        StorageMode.PER_FOLDER -> {
                            Text(
                                text = "Asigna manualmente cada carpeta del juego una por una (ideal si tienes tus archivos o mods repartidos en distintas carpetas):",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (storageState.slotMappings.any { it.isMapped }) {
                                Button(
                                    onClick = { viewModel.syncMappedFilesToAppData() },
                                    enabled = !storageState.isSyncing,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sync_slots_to_appdata_button")
                                ) {
                                    Icon(Icons.Default.Sync, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Unificar todo en Android/data (Modo GDroid)")
                                }
                            }
                        }
                    }

                    if (storageState.isSyncing) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (storageState.syncProgressMessage.isNotBlank()) {
                        Text(
                            text = storageState.syncProgressMessage,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Verification Summary Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (isLinked) Color(0xFF1B5E20).copy(alpha = 0.2f) else MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isLinked) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isLinked) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isLinked) "Rutas vinculadas (Listo)" else "Faltan carpetas del juego",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = gamePath,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // Per-Slot Status & Manual Assignment Rows
                    Text(
                        text = "Estado por carpeta de activos",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )

                    storageState.slotMappings.forEach { slotStatus ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            slotStatus.hasKeyFiles -> Icons.Default.CheckCircle
                                            slotStatus.isMapped && slotStatus.detectedFilesCount > 0 -> Icons.Default.Folder
                                            else -> Icons.Default.FolderOff
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            slotStatus.hasKeyFiles -> Color(0xFF4CAF50)
                                            slotStatus.isMapped && slotStatus.detectedFilesCount > 0 -> Color(0xFFFFB300)
                                            else -> Color.Gray
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = slotStatus.slot.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = if (slotStatus.detectedFilesCount > 0) {
                                                "${slotStatus.detectedFilesCount} elementos • ${slotStatus.mappedDisplay}"
                                            } else {
                                                slotStatus.slot.expectedHint
                                            },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (storageState.mode == StorageMode.PER_FOLDER) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (slotStatus.isMapped) {
                                            IconButton(
                                                onClick = { viewModel.clearSlotFolder(slotStatus.slot) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Quitar ${slotStatus.slot.key}",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        TextButton(
                                            onClick = {
                                                pendingSlot = slotStatus.slot
                                                slotFolderPickerLauncher.launch(null)
                                            },
                                            modifier = Modifier.testTag("pick_slot_${slotStatus.slot.key}")
                                        ) {
                                            Text(if (slotStatus.isMapped) "Cambiar" else "Elegir", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Status Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Vulkan Backend", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Hardware Acceleration Active", fontSize = 11.sp, color = Color.Gray)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.Gamepad, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Touch & Gamepad", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Fully Customizable Layouts", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}
