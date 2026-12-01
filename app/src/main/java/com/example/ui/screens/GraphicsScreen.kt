package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GraphicsSettingsEntity
import com.example.ui.viewmodel.MainViewModel

@Composable
fun GraphicsScreen(viewModel: MainViewModel) {
    val settings by viewModel.graphicsSettings.collectAsState()

    var resolutionScale by remember(settings) { mutableStateOf(settings?.resolutionScale ?: 100) }
    var fpsLimit by remember(settings) { mutableStateOf(settings?.fpsLimit ?: 60) }
    var drawDistance by remember(settings) { mutableStateOf(settings?.drawDistance ?: 1.0f) }
    var shadowQuality by remember(settings) { mutableStateOf(settings?.shadowsQuality ?: "Medium") }
    var antiAliasing by remember(settings) { mutableStateOf(settings?.antiAliasing ?: "MSAA 2x") }
    var postProcessing by remember(settings) { mutableStateOf(settings?.postProcessing ?: true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Graphics & Performance",
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                )
                Text(
                    text = "Configure rendering options for your mobile GPU",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = {
                    viewModel.updateGraphics(
                        GraphicsSettingsEntity(
                            id = 1,
                            resolutionScale = resolutionScale,
                            fpsLimit = fpsLimit,
                            drawDistance = drawDistance,
                            shadowsQuality = shadowQuality,
                            antiAliasing = antiAliasing,
                            postProcessing = postProcessing
                        )
                    )
                },
                modifier = Modifier.testTag("save_graphics_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Apply")
            }
        }

        // Performance Presets
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Quick Performance Presets", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            resolutionScale = 75
                            fpsLimit = 30
                            drawDistance = 0.8f
                            shadowQuality = "Low"
                            antiAliasing = "None"
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Potato")
                    }
                    OutlinedButton(
                        onClick = {
                            resolutionScale = 100
                            fpsLimit = 60
                            drawDistance = 1.0f
                            shadowQuality = "Medium"
                            antiAliasing = "MSAA 2x"
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Balanced")
                    }
                    Button(
                        onClick = {
                            resolutionScale = 150
                            fpsLimit = 120
                            drawDistance = 1.5f
                            shadowQuality = "Ultra"
                            antiAliasing = "MSAA 4x"
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ultra")
                    }
                }
            }
        }

        // Detailed Settings Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Resolution Scale
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Resolution Scale", fontWeight = FontWeight.Bold)
                        Text("$resolutionScale%", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = resolutionScale.toFloat(),
                        onValueChange = { resolutionScale = it.toInt() },
                        valueRange = 50f..200f,
                        steps = 14
                    )
                }

                // FPS Limit
                Column {
                    Text("FPS Cap Target", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(30, 60, 90, 120).forEach { cap ->
                            FilterChip(
                                selected = fpsLimit == cap,
                                onClick = { fpsLimit = cap },
                                label = { Text("$cap FPS") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Draw Distance
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Draw Distance Horizon", fontWeight = FontWeight.Bold)
                        Text(String.format("%.1fx", drawDistance), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = drawDistance,
                        onValueChange = { drawDistance = it },
                        valueRange = 0.5f..2.0f
                    )
                }

                // Shadows Quality
                Column {
                    Text("Shadows Quality", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Low", "Medium", "High", "Ultra").forEach { qual ->
                            FilterChip(
                                selected = shadowQuality == qual,
                                onClick = { shadowQuality = qual },
                                label = { Text(qual) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Anti-Aliasing
                Column {
                    Text("Anti-Aliasing (MSAA)", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("None", "MSAA 2x", "MSAA 4x").forEach { aa ->
                            FilterChip(
                                selected = antiAliasing == aa,
                                onClick = { antiAliasing = aa },
                                label = { Text(aa) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Post-Processing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Post-Processing Bloom & Color FX", fontWeight = FontWeight.Bold)
                        Text("Cinematic tone mapping & lens flare", fontSize = 12.sp, color = Color.Gray)
                    }
                    Switch(
                        checked = postProcessing,
                        onCheckedChange = { postProcessing = it }
                    )
                }
            }
        }
    }
}
