package com.ac3.launcher

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LauncherUiState(
    val profile: LaunchProfile,
    val controllers: List<ConnectedController> = emptyList(),
    val gamepadState: GamepadState = GamepadState(),
    val selectedFpsCap: Int = 30,
    val safeMode: Boolean = false,
    val showTouchOverlay: Boolean = false,
    val gameFolderUri: String? = null,
    val gameFolderName: String = "Not selected",
    val gameExeFound: Boolean = false,
    val detectedRuntime: String? = null,
    val showMissingRuntimeDialog: Boolean = false,
    val statusMessage: String = "Ready"
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("ac3_launcher_prefs", Context.MODE_PRIVATE)
    private val recommended = HardwareOptimizer.buildRecommendedProfile(application)

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            profile = recommended,
            selectedFpsCap = recommended.fpsCap,
            detectedRuntime = RuntimeLauncher.detectInstalledRuntime(application)?.displayName,
            statusMessage = "Auto-tuned for ${recommended.family.label}"
        )
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        val savedUri = prefs.getString("game_folder_uri", null)
        if (!savedUri.isNullOrBlank()) {
            inspectFolder(Uri.parse(savedUri), persist = false)
        }
    }

    fun refreshRuntime() {
        val runtime = RuntimeLauncher.detectInstalledRuntime(getApplication())
        _uiState.update { it.copy(detectedRuntime = runtime?.displayName) }
    }

    fun onGameFolderSelected(uri: Uri?) {
        uri ?: return
        inspectFolder(uri, persist = true)
    }

    private fun inspectFolder(uri: Uri, persist: Boolean) {
        val app = getApplication<Application>()
        if (persist) {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            prefs.edit().putString("game_folder_uri", uri.toString()).apply()
        }

        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrDefault(uri.lastPathSegment ?: "Game Folder")
        val displayName = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Game Folder" }

        val exeFound = runCatching {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                uri,
                DocumentsContract.getTreeDocumentId(uri)
            )
            app.contentResolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                var found = false
                while (cursor.moveToNext()) {
                    val name = cursor.getString(0)?.lowercase() ?: continue
                    if (name == "ac3sp.exe" || name == "ac3mp.exe" || name == "assassinscreedi.exe") {
                        found = true
                        break
                    }
                }
                found
            } ?: false
        }.getOrDefault(false)

        _uiState.update {
            it.copy(
                gameFolderUri = uri.toString(),
                gameFolderName = displayName,
                gameExeFound = exeFound,
                statusMessage = if (exeFound) {
                    "Game verified in $displayName (AC3SP.exe found)"
                } else {
                    "Folder set to $displayName — AC3SP.exe not found yet"
                }
            )
        }
    }

    fun updateControllers(list: List<ConnectedController>) {
        _uiState.update { it.copy(controllers = list) }
    }

    fun updateGamepadState(state: GamepadState) {
        _uiState.update { it.copy(gamepadState = state) }
    }

    fun setFpsCap(fps: Int) {
        _uiState.update {
            it.copy(
                selectedFpsCap = fps,
                profile = it.profile.copy(fpsCap = fps),
                statusMessage = "FPS cap set to $fps FPS"
            )
        }
    }

    fun toggleSafeMode() {
        _uiState.update {
            val next = !it.safeMode
            it.copy(
                safeMode = next,
                statusMessage = if (next) "Safe Mode enabled (VirGL • 800×600)" else "Auto profile restored (${it.profile.driver.uppercase()})"
            )
        }
    }

    fun toggleTouchOverlay(enabled: Boolean) {
        _uiState.update { it.copy(showTouchOverlay = enabled) }
    }

    fun dismissMissingRuntimeDialog() {
        _uiState.update { it.copy(showMissingRuntimeDialog = false) }
    }

    fun openWinlatorDownload() {
        _uiState.update { it.copy(showMissingRuntimeDialog = false) }
        RuntimeLauncher.openDownloadPage(getApplication())
    }

    fun prepareAndLaunch() {
        val state = _uiState.value
        val result = RuntimeLauncher.launch(
            context = getApplication(),
            profile = state.profile,
            safeMode = state.safeMode,
            gameFolderUri = state.gameFolderUri,
            gameFolderName = state.gameFolderName
        )
        when (result) {
            is LaunchResult.Launched -> _uiState.update {
                it.copy(
                    detectedRuntime = result.runtimeName,
                    statusMessage = "Launching ${result.runtimeName} (${if (state.safeMode) "VIRGL" else state.profile.driver.uppercase()} • ${state.selectedFpsCap} FPS)..."
                )
            }
            is LaunchResult.MissingRuntime -> _uiState.update {
                it.copy(
                    detectedRuntime = null,
                    showMissingRuntimeDialog = true,
                    statusMessage = "Config saved — install Winlator to boot AC3SP.exe"
                )
            }
            is LaunchResult.Failed -> _uiState.update {
                it.copy(statusMessage = "Launch error: ${result.reason}")
            }
        }
    }
}
