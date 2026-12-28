package com.ac3.launcher

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.ac3.launcher.ui.AC3LauncherTheme
import com.ac3.launcher.ui.LauncherScreen

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private lateinit var controllerManager: UniversalControllerManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        controllerManager = UniversalControllerManager(
            context = this,
            onDevicesChanged = { viewModel.updateControllers(it) },
            onStateChanged = { viewModel.updateGamepadState(it) }
        )

        setContent {
            AC3LauncherTheme {
                val state by viewModel.uiState.collectAsState()
                val folderPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    viewModel.onGameFolderSelected(uri)
                }

                LauncherScreen(
                    state = state,
                    onPickGameFolder = { folderPicker.launch(null) },
                    onSelectFps = viewModel::setFpsCap,
                    onToggleSafeMode = viewModel::toggleSafeMode,
                    onOpenTouchTest = { viewModel.toggleTouchOverlay(true) },
                    onTouchButtonChange = { bit, down, label ->
                        controllerManager.applyTouchButton(bit, down, label)
                    },
                    onTouchStickChange = { isLeft, x, y ->
                        controllerManager.applyTouchStick(isLeft, x, y)
                    },
                    onTouchTriggerChange = { isLeft, value ->
                        controllerManager.applyTouchTrigger(isLeft, value)
                    },
                    onCloseTouchTest = { viewModel.toggleTouchOverlay(false) },
                    onDismissRuntimeDialog = viewModel::dismissMissingRuntimeDialog,
                    onInstallWinlator = viewModel::openWinlatorDownload,
                    onLaunch = viewModel::prepareAndLaunch
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        controllerManager.start()
        viewModel.refreshRuntime()
    }

    override fun onPause() {
        controllerManager.stop()
        super.onPause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (::controllerManager.isInitialized && controllerManager.handleKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (::controllerManager.isInitialized && controllerManager.handleMotionEvent(event)) {
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}
