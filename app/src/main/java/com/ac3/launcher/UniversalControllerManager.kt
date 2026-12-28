package com.ac3.launcher

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs

enum class ControllerKind(val label: String) {
    XBOX("Xbox"),
    PLAYSTATION("PlayStation"),
    NINTENDO("Nintendo"),
    GENERIC_HID("HID Manette"),
    KEYBOARD_MOUSE("Keyboard & Mouse"),
    TOUCH("On-Screen Touch")
}

data class ConnectedController(
    val id: Int,
    val name: String,
    val kind: ControllerKind,
    val vendorId: Int = 0,
    val productId: Int = 0
)

data class GamepadState(
    val buttons: Int = 0,
    val leftX: Float = 0f,
    val leftY: Float = 0f,
    val rightX: Float = 0f,
    val rightY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
    val lastInputLabel: String = "Waiting for input..."
) {
    fun isPressed(bit: Int): Boolean = (buttons and bit) != 0
}

object XInputButtons {
    const val DPAD_UP = 0x0001
    const val DPAD_DOWN = 0x0002
    const val DPAD_LEFT = 0x0004
    const val DPAD_RIGHT = 0x0008
    const val START = 0x0010
    const val BACK = 0x0020
    const val LEFT_THUMB = 0x0040
    const val RIGHT_THUMB = 0x0080
    const val LEFT_SHOULDER = 0x0100
    const val RIGHT_SHOULDER = 0x0200
    const val A = 0x1000
    const val B = 0x2000
    const val X = 0x4000
    const val Y = 0x8000
}

class UniversalControllerManager(
    private val context: Context,
    private val deadzone: Float = 0.10f,
    private val onDevicesChanged: (List<ConnectedController>) -> Unit,
    private val onStateChanged: (GamepadState) -> Unit
) : InputManager.InputDeviceListener {

    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as InputManager
    private var currentState = GamepadState()

    fun start() {
        inputManager.registerInputDeviceListener(this, null)
        onDevicesChanged(listConnectedControllers())
    }

    fun stop() {
        inputManager.unregisterInputDeviceListener(this)
    }

    fun listConnectedControllers(): List<ConnectedController> {
        return InputDevice.getDeviceIds()
            .toList()
            .mapNotNull { id -> InputDevice.getDevice(id) }
            .filter { isGamepadOrJoystick(it) }
            .map { dev ->
                ConnectedController(
                    id = dev.id,
                    name = dev.name.ifBlank { "External Controller" },
                    kind = classify(dev),
                    vendorId = dev.vendorId,
                    productId = dev.productId
                )
            }
    }

    fun isGamepadOrJoystick(device: InputDevice?): Boolean {
        device ?: return false
        if (device.isVirtual) return false
        val src = device.sources
        val hasPad = (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val hasJoy = (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        val hasDpad = (src and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD
        return hasPad || hasJoy || (hasDpad && device.isExternal)
    }

    private fun classify(device: InputDevice): ControllerKind {
        val name = device.name.lowercase()
        val vid = device.vendorId
        return when {
            vid == 0x045E || "xbox" in name || "microsoft" in name -> ControllerKind.XBOX
            vid == 0x054C || "dualsense" in name || "dualshock" in name || "sony" in name || "playstation" in name || "wireless controller" in name -> ControllerKind.PLAYSTATION
            vid == 0x057E || "nintendo" in name || "switch" in name || "pro controller" in name || "joy-con" in name -> ControllerKind.NINTENDO
            else -> ControllerKind.GENERIC_HID
        }
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val dev = event.device
        if (!isGamepadOrJoystick(dev) && !isGamepadKeyCode(event.keyCode)) return false
        val bit = mapKeyCodeToXInput(event.keyCode) ?: return false
        val down = event.action == KeyEvent.ACTION_DOWN
        val updatedButtons = if (down) {
            currentState.buttons or bit
        } else {
            currentState.buttons and bit.inv()
        }
        val label = KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
        currentState = currentState.copy(
            buttons = updatedButtons,
            lastInputLabel = "${if (down) "Pressed" else "Released"} $label"
        )
        if (down && event.repeatCount == 0) rumbleShort(dev)
        onStateChanged(currentState)
        return true
    }

    fun handleMotionEvent(event: MotionEvent): Boolean {
        if (!isGamepadOrJoystick(event.device)) return false

        val lx = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_X))
        val ly = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_Y))

        // Right stick varies by vendor: Z/RZ (Xbox/DS4/DualSense/Generic) or RX/RY (some BT HID pads)
        var rx = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_Z))
        var ry = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_RZ))
        if (rx == 0f && ry == 0f) {
            val altRx = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_RX))
            val altRy = applyDeadzone(event.getAxisValue(MotionEvent.AXIS_RY))
            if (altRx != 0f || altRy != 0f) {
                rx = altRx
                ry = altRy
            }
        }

        val ltRaw = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE)
        )
        val rtRaw = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS)
        )

        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        var buttons = currentState.buttons and (
            XInputButtons.DPAD_LEFT or XInputButtons.DPAD_RIGHT or
            XInputButtons.DPAD_UP or XInputButtons.DPAD_DOWN
        ).inv()
        if (hatX < -0.5f) buttons = buttons or XInputButtons.DPAD_LEFT
        if (hatX > 0.5f) buttons = buttons or XInputButtons.DPAD_RIGHT
        if (hatY < -0.5f) buttons = buttons or XInputButtons.DPAD_UP
        if (hatY > 0.5f) buttons = buttons or XInputButtons.DPAD_DOWN

        currentState = currentState.copy(
            buttons = buttons,
            leftX = lx,
            leftY = ly,
            rightX = rx,
            rightY = ry,
            leftTrigger = ltRaw.coerceIn(0f, 1f),
            rightTrigger = rtRaw.coerceIn(0f, 1f),
            lastInputLabel = "Analog active"
        )
        onStateChanged(currentState)
        return true
    }

    fun applyTouchButton(bit: Int, pressed: Boolean, label: String = "Touch") {
        val next = if (pressed) currentState.buttons or bit else currentState.buttons and bit.inv()
        currentState = currentState.copy(
            buttons = next,
            lastInputLabel = "${if (pressed) "Touch" else "Release"} $label"
        )
        onStateChanged(currentState)
    }

    fun applyTouchStick(isLeft: Boolean, x: Float, y: Float) {
        currentState = if (isLeft) {
            currentState.copy(leftX = x.coerceIn(-1f, 1f), leftY = y.coerceIn(-1f, 1f), lastInputLabel = "Touch LS")
        } else {
            currentState.copy(rightX = x.coerceIn(-1f, 1f), rightY = y.coerceIn(-1f, 1f), lastInputLabel = "Touch RS")
        }
        onStateChanged(currentState)
    }

    fun applyTouchTrigger(isLeft: Boolean, value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        currentState = if (isLeft) {
            currentState.copy(leftTrigger = clamped, lastInputLabel = if (clamped > 0f) "Touch LT" else "Release LT")
        } else {
            currentState.copy(rightTrigger = clamped, lastInputLabel = if (clamped > 0f) "Touch RT" else "Release RT")
        }
        onStateChanged(currentState)
    }

    private fun applyDeadzone(value: Float): Float =
        if (abs(value) < deadzone) 0f else value

    private fun isGamepadKeyCode(keyCode: Int): Boolean = mapKeyCodeToXInput(keyCode) != null

    private fun mapKeyCodeToXInput(keyCode: Int): Int? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> XInputButtons.A
        KeyEvent.KEYCODE_BUTTON_B -> XInputButtons.B
        KeyEvent.KEYCODE_BUTTON_X -> XInputButtons.X
        KeyEvent.KEYCODE_BUTTON_Y -> XInputButtons.Y
        KeyEvent.KEYCODE_BUTTON_L1 -> XInputButtons.LEFT_SHOULDER
        KeyEvent.KEYCODE_BUTTON_R1 -> XInputButtons.RIGHT_SHOULDER
        KeyEvent.KEYCODE_BUTTON_L2 -> XInputButtons.LEFT_SHOULDER
        KeyEvent.KEYCODE_BUTTON_R2 -> XInputButtons.RIGHT_SHOULDER
        KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_MODE -> XInputButtons.BACK
        KeyEvent.KEYCODE_BUTTON_START -> XInputButtons.START
        KeyEvent.KEYCODE_BUTTON_THUMBL -> XInputButtons.LEFT_THUMB
        KeyEvent.KEYCODE_BUTTON_THUMBR -> XInputButtons.RIGHT_THUMB
        KeyEvent.KEYCODE_DPAD_UP -> XInputButtons.DPAD_UP
        KeyEvent.KEYCODE_DPAD_DOWN -> XInputButtons.DPAD_DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> XInputButtons.DPAD_LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> XInputButtons.DPAD_RIGHT
        else -> null
    }

    private fun rumbleShort(device: InputDevice?) {
        runCatching {
            val vib: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                device?.vibratorManager?.defaultVibrator
                    ?: (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                device?.vibrator ?: (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
            }
            vib?.vibrate(VibrationEffect.createOneShot(18L, 80))
        }
    }

    override fun onInputDeviceAdded(deviceId: Int) = onDevicesChanged(listConnectedControllers())
    override fun onInputDeviceRemoved(deviceId: Int) = onDevicesChanged(listConnectedControllers())
    override fun onInputDeviceChanged(deviceId: Int) = onDevicesChanged(listConnectedControllers())
}
