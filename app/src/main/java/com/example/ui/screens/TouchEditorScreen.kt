package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

@Composable
fun TouchEditorScreen(viewModel: MainViewModel) {
    val savedConfig by viewModel.touchHudConfig.collectAsState()

    var opacity by remember(savedConfig) { mutableStateOf(savedConfig.opacity) }
    var scale by remember(savedConfig) { mutableStateOf(savedConfig.scale) }
    var haptic by remember(savedConfig) { mutableStateOf(savedConfig.hapticFeedback) }
    var showDPadCross by remember(savedConfig) { mutableStateOf(savedConfig.showDPadCross) }
    var isGameHubLayout by remember(savedConfig) { mutableStateOf(savedConfig.isGameHubLayout) }
    var selectedTheme by remember(savedConfig) { mutableStateOf(savedConfig.theme) }

    var isTestMode by remember { mutableStateOf(true) }
    var savedToast by remember { mutableStateOf(false) }
    var lastTestFeedback by remember { mutableStateOf("Toca botones o mueve los sticks L / R") }

    val density = LocalDensity.current
    // Offsets stored in pixels relative to BoxWithConstraints (Classic GTA mode)
    var stickOffsetPx by remember { mutableStateOf<Offset?>(null) }
    var clusterOffsetPx by remember { mutableStateOf<Offset?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Controles GameHub / HUD",
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp
                )
                Text(
                    text = if (isGameHubLayout) {
                        "Overlay virtual XInput estilo GameHub (LT/LB/RB/RT, L/R, ABXY)"
                    } else {
                        "Joystick analógico 3D y botones clásicos de GTA"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = {
                    viewModel.updateTouchHudConfig(
                        TouchHudConfig(
                            opacity = opacity,
                            scale = scale,
                            hapticFeedback = haptic,
                            showDPadCross = showDPadCross,
                            isGameHubLayout = isGameHubLayout,
                            theme = selectedTheme
                        )
                    )
                    savedToast = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_touch_layout_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Guardar")
            }
        }

        // Mode Toggle: Probar Controles vs Mover Posición
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = isTestMode,
                onClick = { isTestMode = true },
                label = { Text("Probar Controles") },
                leadingIcon = { Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("touch_test_mode_chip")
            )
            FilterChip(
                selected = !isTestMode,
                onClick = { isTestMode = false },
                enabled = !isGameHubLayout,
                label = { Text("Mover HUD") },
                leadingIcon = { Icon(Icons.Default.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("touch_move_mode_chip")
            )
            Spacer(modifier = Modifier.weight(1f))
            if (!isTestMode && !isGameHubLayout) {
                TextButton(
                    onClick = {
                        stickOffsetPx = null
                        clusterOffsetPx = null
                    }
                ) {
                    Text("Centrar", fontSize = 12.sp)
                }
            }
        }

        // Interactive Emulator Viewport Canvas
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF131824),
                            Color(0xFF1A1F2E),
                            Color(0xFF0C0F17)
                        )
                    )
                )
                .border(1.dp, selectedTheme.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            // Subtle alignment grid in background
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 48.dp.toPx()
                val gridColor = Color.White.copy(alpha = 0.04f)
                var x = step
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }

            if (isGameHubLayout) {
                GameHubVirtualGamepadOverlay(
                    config = TouchHudConfig(
                        opacity = opacity,
                        scale = scale,
                        hapticFeedback = haptic,
                        showDPadCross = showDPadCross,
                        isGameHubLayout = true,
                        theme = selectedTheme
                    ),
                    interactive = true,
                    showTopTriggers = true,
                    onInputFeedback = { feedback ->
                        savedToast = false
                        lastTestFeedback = feedback
                    }
                )
            } else {
                val stickSizeDp = (128f * scale).dp
                val stickSizePx = with(density) { stickSizeDp.toPx() }
                val clusterWidthPx = with(density) { (176f * scale).dp.toPx() }
                val clusterHeightPx = with(density) { (152f * scale).dp.toPx() }
                val padPx = with(density) { 16.dp.toPx() }

                val activeStickOffset = stickOffsetPx ?: Offset(
                    x = padPx,
                    y = (heightPx - stickSizePx - padPx).coerceAtLeast(padPx)
                )
                val activeClusterOffset = clusterOffsetPx ?: Offset(
                    x = (widthPx - clusterWidthPx - padPx).coerceAtLeast(padPx),
                    y = (heightPx - clusterHeightPx - padPx).coerceAtLeast(padPx)
                )

                // Left Side: Analog Stick (and optional Cross D-Pad above it)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(activeStickOffset.x.roundToInt(), activeStickOffset.y.roundToInt())
                        }
                        .then(
                            if (!isTestMode) {
                                Modifier.pointerInput(widthPx, heightPx, stickSizePx) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val base = stickOffsetPx ?: activeStickOffset
                                        stickOffsetPx = Offset(
                                            x = (base.x + dragAmount.x).coerceIn(0f, (widthPx - stickSizePx).coerceAtLeast(0f)),
                                            y = (base.y + dragAmount.y).coerceIn(0f, (heightPx - stickSizePx).coerceAtLeast(0f))
                                        )
                                    }
                                }
                            } else Modifier
                        )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (showDPadCross) {
                            EmulatorDPad(
                                size = (88f * scale).dp,
                                opacity = opacity,
                                theme = selectedTheme,
                                accentColor = selectedTheme.accent,
                                hapticEnabled = haptic,
                                interactive = isTestMode,
                                onDirectionTap = { dir ->
                                    lastTestFeedback = "Cruceta D-Pad: $dir"
                                }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        EmulatorAnalogJoystick(
                            size = stickSizeDp,
                            stickLabel = "L",
                            opacity = opacity,
                            theme = selectedTheme,
                            accentColor = selectedTheme.accent,
                            hapticEnabled = haptic,
                            interactive = isTestMode,
                            onMove = { x, y ->
                                savedToast = false
                                lastTestFeedback = if (x == 0f && y == 0f) {
                                    "Joystick centrado"
                                } else {
                                    String.format("Eje Analógico X: %.2f  Y: %.2f", x, -y)
                                }
                            }
                        )
                    }
                }

                // Right Side: Emulator Action Cluster
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(activeClusterOffset.x.roundToInt(), activeClusterOffset.y.roundToInt())
                        }
                        .then(
                            if (!isTestMode) {
                                Modifier.pointerInput(widthPx, heightPx, clusterWidthPx, clusterHeightPx) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val base = clusterOffsetPx ?: activeClusterOffset
                                        clusterOffsetPx = Offset(
                                            x = (base.x + dragAmount.x).coerceIn(0f, (widthPx - clusterWidthPx).coerceAtLeast(0f)),
                                            y = (base.y + dragAmount.y).coerceIn(0f, (heightPx - clusterHeightPx).coerceAtLeast(0f))
                                        )
                                    }
                                }
                            } else Modifier
                        )
                ) {
                    EmulatorActionCluster(
                        scale = scale,
                        opacity = opacity,
                        theme = selectedTheme,
                        hapticEnabled = haptic,
                        interactive = isTestMode,
                        onActionPressed = { action ->
                            savedToast = false
                            lastTestFeedback = "Botón: $action"
                        }
                    )
                }
            }

            // Live status pill (positioned cleanly below shoulder triggers in GameHub mode)
            Surface(
                color = Color.Black.copy(alpha = 0.62f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isGameHubLayout) 42.dp else 10.dp)
            ) {
                Text(
                    text = if (savedToast) {
                        "Configuración guardada"
                    } else if (isTestMode || isGameHubLayout) {
                        lastTestFeedback
                    } else {
                        "Arrastra los controles para reubicarlos"
                    },
                    color = if (savedToast) Color(0xFF81C784) else Color.White.copy(alpha = 0.88f),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        // Settings Panel
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Layout Preset Chips (GameHub XInput vs Classic GTA)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Diseño:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    FilterChip(
                        selected = isGameHubLayout,
                        onClick = {
                            isGameHubLayout = true
                            isTestMode = true
                        },
                        label = { Text("GameHub XInput", fontSize = 11.sp) },
                        modifier = Modifier.testTag("layout_gamehub_chip")
                    )
                    FilterChip(
                        selected = !isGameHubLayout,
                        onClick = { isGameHubLayout = false },
                        label = { Text("GTA Clásico", fontSize = 11.sp) },
                        modifier = Modifier.testTag("layout_classic_chip")
                    )
                }

                // Theme Chips with Hardware Color Swatches
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Estilo:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    EmulatorControlTheme.entries.forEach { themeOption ->
                        FilterChip(
                            selected = selectedTheme == themeOption,
                            onClick = { selectedTheme = themeOption },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(themeOption.swatchColor)
                                        .border(1.5.dp, themeOption.accent, CircleShape)
                                )
                            },
                            label = { Text(themeOption.displayName, fontSize = 11.sp) },
                            modifier = Modifier.testTag("theme_chip_${themeOption.name.lowercase()}")
                        )
                    }
                }

                // Opacity Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Opacidad (${(opacity * 100).toInt()}%)", fontSize = 13.sp)
                    Slider(
                        value = opacity,
                        onValueChange = { opacity = it },
                        valueRange = 0.25f..1.0f,
                        modifier = Modifier.width(180.dp)
                    )
                }

                // Scale Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tamaño (${String.format("%.1f", scale)}x)", fontSize = 13.sp)
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 0.65f..1.35f,
                        modifier = Modifier.width(180.dp)
                    )
                }

                // D-Pad + Haptic switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Añadir cruceta D-Pad", fontSize = 13.sp)
                    Switch(
                        checked = showDPadCross,
                        onCheckedChange = { showDPadCross = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibración háptica", fontSize = 13.sp)
                    Switch(
                        checked = haptic,
                        onCheckedChange = { haptic = it },
                        modifier = Modifier.testTag("haptic_switch")
                    )
                }
            }
        }
    }
}
