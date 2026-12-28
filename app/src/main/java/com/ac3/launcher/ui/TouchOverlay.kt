package com.ac3.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ac3.launcher.GamepadState
import com.ac3.launcher.XInputButtons
import kotlin.math.hypot

@Composable
fun TouchOverlay(
    gamepadState: GamepadState,
    onButtonChange: (Int, Boolean, String) -> Unit,
    onStickChange: (Boolean, Float, Float) -> Unit,
    onTriggerChange: (Boolean, Float) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC070A0F))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // TOP ROW: Triggers (LT/LB), Center Menu/Start/Close, Triggers (RB/RT)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShoulderButton(
                    label = "LT",
                    active = gamepadState.leftTrigger > 0.1f,
                    accent = Color(0xFF3A86FF),
                    onPress = { onTriggerChange(true, 1f) },
                    onRelease = { onTriggerChange(true, 0f) }
                )
                ShoulderButton(
                    label = "LB",
                    active = gamepadState.isPressed(XInputButtons.LEFT_SHOULDER),
                    accent = Color(0xFF8B949E),
                    onPress = { onButtonChange(XInputButtons.LEFT_SHOULDER, true, "LB") },
                    onRelease = { onButtonChange(XInputButtons.LEFT_SHOULDER, false, "LB") }
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniSystemButton("SELECT", gamepadState.isPressed(XInputButtons.BACK)) { down ->
                    onButtonChange(XInputButtons.BACK, down, "SELECT")
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFD62828))
                        .pointerInput(Unit) { detectTapGestures(onTap = { onClose() }) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("DONE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                MiniSystemButton("START", gamepadState.isPressed(XInputButtons.START)) { down ->
                    onButtonChange(XInputButtons.START, down, "START")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShoulderButton(
                    label = "RB",
                    active = gamepadState.isPressed(XInputButtons.RIGHT_SHOULDER),
                    accent = Color(0xFF8B949E),
                    onPress = { onButtonChange(XInputButtons.RIGHT_SHOULDER, true, "RB") },
                    onRelease = { onButtonChange(XInputButtons.RIGHT_SHOULDER, false, "RB") }
                )
                ShoulderButton(
                    label = "RT",
                    active = gamepadState.rightTrigger > 0.1f,
                    accent = Color(0xFFD62828),
                    onPress = { onTriggerChange(false, 1f) },
                    onRelease = { onTriggerChange(false, 0f) }
                )
            }
        }

        // LEFT CLUSTER: Left Analog Stick + D-Pad + L3
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnalogStick(
                    label = "LS",
                    extX = gamepadState.leftX,
                    extY = gamepadState.leftY,
                    accent = Color(0xFF3A86FF),
                    onMove = { x, y -> onStickChange(true, x, y) }
                )
                Spacer(Modifier.height(6.dp))
                MiniSystemButton("L3", gamepadState.isPressed(XInputButtons.LEFT_THUMB)) { down ->
                    onButtonChange(XInputButtons.LEFT_THUMB, down, "L3")
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PadButton("▲", XInputButtons.DPAD_UP, gamepadState.isPressed(XInputButtons.DPAD_UP), Color(0xFF8B949E), 40.dp) { d ->
                    onButtonChange(XInputButtons.DPAD_UP, d, "UP")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    PadButton("◀", XInputButtons.DPAD_LEFT, gamepadState.isPressed(XInputButtons.DPAD_LEFT), Color(0xFF8B949E), 40.dp) { d ->
                        onButtonChange(XInputButtons.DPAD_LEFT, d, "LEFT")
                    }
                    PadButton("▶", XInputButtons.DPAD_RIGHT, gamepadState.isPressed(XInputButtons.DPAD_RIGHT), Color(0xFF8B949E), 40.dp) { d ->
                        onButtonChange(XInputButtons.DPAD_RIGHT, d, "RIGHT")
                    }
                }
                PadButton("▼", XInputButtons.DPAD_DOWN, gamepadState.isPressed(XInputButtons.DPAD_DOWN), Color(0xFF8B949E), 40.dp) { d ->
                    onButtonChange(XInputButtons.DPAD_DOWN, d, "DOWN")
                }
            }
        }

        // RIGHT CLUSTER: Right Analog Stick + R3 + Face Buttons (A/B/X/Y)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnalogStick(
                    label = "RS",
                    extX = gamepadState.rightX,
                    extY = gamepadState.rightY,
                    accent = Color(0xFF2EC4B6),
                    onMove = { x, y -> onStickChange(false, x, y) }
                )
                Spacer(Modifier.height(6.dp))
                MiniSystemButton("R3", gamepadState.isPressed(XInputButtons.RIGHT_THUMB)) { down ->
                    onButtonChange(XInputButtons.RIGHT_THUMB, down, "R3")
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PadButton("Y", XInputButtons.Y, gamepadState.isPressed(XInputButtons.Y), Color(0xFFE9C46A), 46.dp) { d ->
                    onButtonChange(XInputButtons.Y, d, "Y")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(38.dp)) {
                    PadButton("X", XInputButtons.X, gamepadState.isPressed(XInputButtons.X), Color(0xFF3A86FF), 46.dp) { d ->
                        onButtonChange(XInputButtons.X, d, "X")
                    }
                    PadButton("B", XInputButtons.B, gamepadState.isPressed(XInputButtons.B), Color(0xFFD62828), 46.dp) { d ->
                        onButtonChange(XInputButtons.B, d, "B")
                    }
                }
                PadButton("A", XInputButtons.A, gamepadState.isPressed(XInputButtons.A), Color(0xFF2EC4B6), 46.dp) { d ->
                    onButtonChange(XInputButtons.A, d, "A")
                }
            }
        }
    }
}

@Composable
private fun ShoulderButton(
    label: String,
    active: Boolean,
    accent: Color,
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(68.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) accent.copy(alpha = 0.6f) else Color(0x88161B22))
            .border(1.5.dp, if (active) Color.White else accent, RoundedCornerShape(10.dp))
            .pointerInput(label) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MiniSystemButton(label: String, active: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Color(0xFF3A86FF) else Color(0x9921262D))
            .border(1.dp, if (active) Color.White else Color(0xFF484F58), RoundedCornerShape(16.dp))
            .pointerInput(label) {
                detectTapGestures(
                    onPress = {
                        onChange(true)
                        tryAwaitRelease()
                        onChange(false)
                    }
                )
            }
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PadButton(
    label: String,
    bit: Int,
    active: Boolean,
    accent: Color,
    size: Dp,
    onChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) accent.copy(alpha = 0.65f) else Color(0x77161B22))
            .border(2.dp, if (active) Color.White else accent, CircleShape)
            .pointerInput(bit) {
                detectTapGestures(
                    onPress = {
                        onChange(true)
                        tryAwaitRelease()
                        onChange(false)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun AnalogStick(
    label: String,
    extX: Float,
    extY: Float,
    accent: Color,
    onMove: (Float, Float) -> Unit
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val sizeDp = 104.dp

    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color(0x66161B22))
            .border(2.dp, accent.copy(alpha = 0.8f), CircleShape)
            .pointerInput(label) {
                val maxRadius = size.width / 2f * 0.65f
                detectDragGestures(
                    onDragEnd = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knob + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        knob = if (dist > maxRadius) raw * (maxRadius / dist) else raw
                        onMove(knob.x / maxRadius, knob.y / maxRadius)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2f * 0.65f
            val displayOffset = if (knob != Offset.Zero) knob else Offset(extX * maxR, extY * maxR)
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = accent.copy(alpha = 0.35f),
                radius = maxR * 0.45f,
                center = center + displayOffset
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = maxR * 0.30f,
                center = center + displayOffset
            )
        }
        Text(
            label,
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )
    }
}
