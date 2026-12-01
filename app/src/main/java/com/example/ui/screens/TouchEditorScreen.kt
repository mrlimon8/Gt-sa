package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.MainViewModel

@Composable
fun TouchEditorScreen(viewModel: MainViewModel) {
    var opacity by remember { mutableStateOf(0.8f) }
    var scale by remember { mutableStateOf(1.0f) }
    var haptic by remember { mutableStateOf(true) }

    // Draggable offsets for mock buttons
    var dpadOffset by remember { mutableStateOf(Offset(40f, 250f)) }
    var actionOffset by remember { mutableStateOf(Offset(320f, 220f)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Touch Controls Editor",
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                )
                Text(
                    text = "Customize HUD buttons, opacity & position",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = { /* Save layout */ },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save Layout")
            }
        }

        // Interactive Touch Layout Canvas Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF111116))
                .border(1.dp, Color.DarkGray, RoundedCornerShape(16.dp))
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Drag controls to reposition • Pinch to resize",
                    color = Color.Gray.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }

            // Draggable D-Pad
            Box(
                modifier = Modifier
                    .offset(dpadOffset.x.dp, dpadOffset.y.dp)
                    .size((110 * scale).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = opacity))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            dpadOffset += dragAmount
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.Black)
                    Text("D-PAD / ANALOG", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }

            // Draggable Action Buttons (Sprint / Jump)
            Box(
                modifier = Modifier
                    .offset(actionOffset.x.dp, actionOffset.y.dp)
                    .size((100 * scale).dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF7043).copy(alpha = opacity))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            actionOffset += dragAmount
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = Color.White)
                    Text("ACTION / JUMP", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        // Controls Customization Panel
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Layout Settings",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                // Opacity Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Button Opacity (${(opacity * 100).toInt()}%)", fontSize = 13.sp)
                    Slider(
                        value = opacity,
                        onValueChange = { opacity = it },
                        valueRange = 0.2f..1.0f,
                        modifier = Modifier.width(200.dp)
                    )
                }

                // Scale Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Button Scale (${String.format("%.1f", scale)}x)", fontSize = 13.sp)
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 0.6f..1.5f,
                        modifier = Modifier.width(200.dp)
                    )
                }

                // Haptic Feedback Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Haptic Feedback Vibration", fontSize = 13.sp)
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
