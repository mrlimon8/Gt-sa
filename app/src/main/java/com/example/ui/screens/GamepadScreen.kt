package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.ui.viewmodel.MainViewModel

@Composable
fun GamepadScreen(viewModel: MainViewModel) {
    val isConnected by viewModel.isGamepadConnected.collectAsState()
    val gamepadName by viewModel.connectedGamepadName.collectAsState()
    var deadzone by remember { mutableStateOf(0.15f) }
    var vibration by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Bluetooth Gamepad & Peripherals",
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
            Text(
                text = "Map Bluetooth controllers, Xbox/PS gamepads, and keyboards",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Connection Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isConnected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (isConnected) Icons.Default.Gamepad else Icons.Default.BluetoothDisabled,
                        contentDescription = null,
                        tint = if (isConnected) MaterialTheme.colorScheme.primary else Color.Gray,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = if (isConnected) "Connected Controller" else "No Controller Paired",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = gamepadName,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = { viewModel.toggleGamepadConnection() },
                    modifier = Modifier.testTag("toggle_gamepad_btn")
                ) {
                    Text(if (isConnected) "Disconnect" else "Scan Bluetooth")
                }
            }
        }

        // Calibration & Deadzone Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Analog Sticks & Trigger Calibration", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Analog Stick Deadzone", fontSize = 13.sp)
                        Text("${(deadzone * 100).toInt()}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = deadzone,
                        onValueChange = { deadzone = it },
                        valueRange = 0.05f..0.4f
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Force Feedback Vibration", fontSize = 13.sp)
                        Text("Rumble on crashes and gunshots", fontSize = 11.sp, color = Color.Gray)
                    }
                    Switch(
                        checked = vibration,
                        onCheckedChange = { vibration = it }
                    )
                }
            }
        }

        // Button Mapping List Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Button Remapping", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                val mappings = listOf(
                    "Accelerate / Drive Forward" to "Right Trigger (RT)",
                    "Brake / Reverse" to "Left Trigger (LT)",
                    "Steer Left / Right" to "Left Stick (LS)",
                    "Sprint / Run" to "Button A (Cross)",
                    "Jump / Climb" to "Button X (Square)",
                    "Weapon Fire" to "Right Bumper (RB)",
                    "Enter / Exit Vehicle" to "Button Y (Triangle)"
                )

                mappings.forEach { (action, button) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(action, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Badge { Text(button) }
                    }
                }
            }
        }
    }
}
