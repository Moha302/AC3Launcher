package com.ac3.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ac3.launcher.LauncherUiState

@Composable
fun LauncherScreen(
    state: LauncherUiState,
    onPickGameFolder: () -> Unit,
    onSelectFps: (Int) -> Unit,
    onToggleSafeMode: () -> Unit,
    onOpenTouchTest: () -> Unit,
    onTouchButtonChange: (Int, Boolean, String) -> Unit,
    onTouchStickChange: (Boolean, Float, Float) -> Unit,
    onTouchTriggerChange: (Boolean, Float) -> Unit,
    onCloseTouchTest: () -> Unit,
    onDismissRuntimeDialog: () -> Unit,
    onInstallWinlator: () -> Unit,
    onLaunch: () -> Unit
) {
    val bgBrush = Brush.verticalGradient(
        listOf(Color(0xFF0A0E14), Color(0xFF101620), Color(0xFF181016))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // TOP HEADER BAR
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFD62828))
                    )
                    Column {
                        Text(
                            text = "ASSASSIN'S CREED III",
                            color = Color(0xFFE6EDF3),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = state.statusMessage,
                            color = Color(0xFF8B949E),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        label = state.detectedRuntime ?: "Install Winlator",
                        accent = if (state.detectedRuntime != null) Color(0xFF2EC4B6) else Color(0xFFE9C46A)
                    )
                    StatusPill(
                        label = "${state.profile.gpuInfo.name} · ${if (state.safeMode) "VIRGL" else state.profile.driver.uppercase()}",
                        accent = Color(0xFF3A86FF)
                    )
                    StatusPill(
                        label = if (state.controllers.isEmpty()) "No Manette" else "${state.controllers.size} Pad Ready",
                        accent = if (state.controllers.isEmpty()) Color(0xFF8B949E) else Color(0xFF2EC4B6)
                    )
                }
            }

            // MAIN TWO-COLUMN BODY (Scrollable so nothing EVER clips on short screens)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // LEFT COLUMN: Game Folder + Performance Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Game Folder Picker Card
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.gameExeFound) Icons.Default.CheckCircle else Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = if (state.gameExeFound) Color(0xFF2EC4B6) else Color(0xFFE9C46A),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text("GAME DIRECTORY", color = Color(0xFF8B949E), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = state.gameFolderName,
                                        color = Color(0xFFE6EDF3),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onPickGameFolder,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Browse", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Hardware Optimization Card
                    GlassCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Memory, contentDescription = null, tint = Color(0xFF3A86FF), modifier = Modifier.size(16.dp))
                            Text("HARDWARE & OPTIMIZATION", color = Color(0xFF3A86FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        CompactInfoRow("GPU / Vulkan", "${state.profile.gpuInfo.name} (v${state.profile.gpuInfo.vulkanVersion})")
                        CompactInfoRow("RAM / Res", "${state.profile.ramGb} GB · ${if (state.safeMode) "800×600" else "${state.profile.width}×${state.profile.height}"}")
                        CompactInfoRow("Backend", "${if (state.safeMode) "VIRGL / WineD3D" else "${state.profile.driver.uppercase()} / DXVK ${state.profile.dxvkVersion}"}")
                    }
                }

                // RIGHT COLUMN: FPS / Safe Mode + Live Manette Input Monitor
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("FRAME RATE CAP", color = Color(0xFF2EC4B6), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(30, 45, 60).forEach { fps ->
                                    FilterChip(
                                        selected = state.selectedFpsCap == fps,
                                        onClick = { onSelectFps(fps) },
                                        label = { Text("$fps", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF2EC4B6).copy(alpha = 0.25f),
                                            selectedLabelColor = Color(0xFF2EC4B6)
                                        ),
                                        modifier = Modifier.height(30.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Safe Mode (VirGL fallback)", color = Color(0xFFE6EDF3), fontSize = 12.sp)
                            Switch(
                                checked = state.safeMode,
                                onCheckedChange = { onToggleSafeMode() },
                                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFFD62828))
                            )
                        }
                    }

                    // Live Physical Controller (Manette) Monitor
                    GlassCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.SportsEsports, contentDescription = null, tint = Color(0xFFE9C46A), modifier = Modifier.size(16.dp))
                            Text("CONTROLLERS / MANETTES", color = Color(0xFFE9C46A), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        if (state.controllers.isEmpty()) {
                            Text(
                                "Connect any Xbox, PS4/PS5, Switch, or USB-C/BT manette — detected automatically.",
                                color = Color(0xFF8B949E),
                                fontSize = 11.sp
                            )
                        } else {
                            state.controllers.forEach { ctrl ->
                                Text("● ${ctrl.name} (${ctrl.kind.label})", color = Color(0xFF2EC4B6), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "LS (${"%.2f".format(state.gamepadState.leftX)}, ${"%.2f".format(state.gamepadState.leftY)})  RS (${"%.2f".format(state.gamepadState.rightX)}, ${"%.2f".format(state.gamepadState.rightY)})",
                                color = Color(0xFF8B949E),
                                fontSize = 10.sp
                            )
                            Text(
                                "LT ${"%.1f".format(state.gamepadState.leftTrigger)} · RT ${"%.1f".format(state.gamepadState.rightTrigger)}",
                                color = Color(0xFF8B949E),
                                fontSize = 10.sp
                            )
                        }
                        Text(
                            state.gamepadState.lastInputLabel,
                            color = Color(0xFFE6EDF3),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // BOTTOM ACTION BAR — FIXED HEIGHT, NEVER CLIPPED
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onLaunch,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD62828))
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("APPLY & LAUNCH", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, letterSpacing = 1.sp)
                }

                OutlinedButton(
                    onClick = onOpenTouchTest,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Gamepad, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Controls", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }

        if (state.showMissingRuntimeDialog) {
            AlertDialog(
                onDismissRequest = onDismissRuntimeDialog,
                containerColor = Color(0xFF161B22),
                titleContentColor = Color(0xFFE6EDF3),
                textContentColor = Color(0xFF8B949E),
                title = { Text("Winlator Required to Run AC3", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Android can't run Windows AC3SP.exe directly. Your optimized Assassin3.ini and container.env are saved — install Winlator (recommended for Snapdragon & MediaTek) so the PLAY button can launch the game automatically."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onInstallWinlator,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD62828))
                    ) {
                        Text("Get Winlator")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissRuntimeDialog) {
                        Text("Close", color = Color(0xFF8B949E))
                    }
                }
            )
        }

        if (state.showTouchOverlay) {
            TouchOverlay(
                gamepadState = state.gamepadState,
                onButtonChange = onTouchButtonChange,
                onStickChange = onTouchStickChange,
                onTriggerChange = onTouchTriggerChange,
                onClose = onCloseTouchTest
            )
        }
    }
}

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xD9161B22))
            .border(1.dp, Color(0xFF21262D), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        content()
    }
}

@Composable
private fun StatusPill(label: String, accent: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
        Text(label, color = Color(0xFFE6EDF3), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun CompactInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 11.sp, color = Color(0xFF8B949E))
        Spacer(Modifier.width(8.dp))
        Text(value, fontSize = 11.sp, color = Color(0xFFE6EDF3), fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
