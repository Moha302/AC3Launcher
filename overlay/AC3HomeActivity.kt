package app.gamenative

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.input.InputManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.InputDevice
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import app.gamenative.data.GameSource
import app.gamenative.service.ubisoft.UbisoftAuthManager
import app.gamenative.ui.screen.auth.UbisoftOAuthActivity
import app.gamenative.utils.BestConfigService
import app.gamenative.utils.ContainerUtils
import app.gamenative.utils.CustomGameScanner
import com.winlator.core.GPUInformation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AC3HomeActivity : Activity(), InputManager.InputDeviceListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var prefs: android.content.SharedPreferences
    private var inputManager: InputManager? = null

    private lateinit var tvFolderStatus: TextView
    private lateinit var tvUbisoftStatus: TextView
    private lateinit var tvConfigStatus: TextView
    private lateinit var tvControllerStatus: TextView
    private lateinit var switchSafeMode: Switch
    private lateinit var btnPlay: Button
    private lateinit var btnUbisoft: Button

    @Volatile
    private var launching = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        inputManager = getSystemService(Context.INPUT_SERVICE) as? InputManager

        buildLandscapeUi()
        refreshAllStatuses()
    }

    private fun dp(v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

    private fun roundedBg(fillHex: String, radiusDp: Float, strokeHex: String? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeHex != null) setStroke(dp(1f), Color.parseColor(strokeHex))
        }

    private fun buildLandscapeUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0B0F14"))
            setPadding(dp(18f), dp(14f), dp(18f), dp(14f))
        }

        val leftCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val banner = ImageView(this).apply {
            val resId = resources.getIdentifier("ac3_banner", "drawable", packageName)
            if (resId != 0) setImageResource(resId)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = roundedBg("#161D26", 14f, "#2A3646")
            clipToOutline = true
        }
        leftCol.addView(
            banner,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        root.addView(
            leftCol,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.0f).apply {
                rightMargin = dp(16f)
            }
        )

        val rightCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "ASSASSIN'S CREED III"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTypeface(Typeface.DEFAULT_BOLD)
        }
        rightCol.addView(title)

        val subtitle = TextView(this).apply {
            text = deviceSummary()
            setTextColor(Color.parseColor("#9FB0C4"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
        }
        rightCol.addView(
            subtitle,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10f)
            }
        )

        btnPlay = Button(this).apply {
            text = "PLAY"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(Typeface.DEFAULT_BOLD)
            background = roundedBg("#B31B1B", 12f, "#E04848")
            setOnClickListener { onPlayClicked() }
        }
        rightCol.addView(
            btnPlay,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48f)).apply {
                bottomMargin = dp(10f)
            }
        )

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg("#131A23", 12f, "#243142")
            setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
        }
        tvFolderStatus = addInfoRow(card, "GAME FOLDER", "Not selected")
        tvUbisoftStatus = addInfoRow(card, "UBISOFT CONNECT", "Not signed in")
        tvConfigStatus = addInfoRow(card, "GRAPHICS CONFIG", "Pending (BestConfigService)")
        tvControllerStatus = addInfoRow(card, "CONTROLLER", "Checking...")
        rightCol.addView(
            card,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10f)
            }
        )

        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        val btnFolder = secondaryButton("Select Folder").apply {
            setOnClickListener { requestStorageAndPickFolder() }
        }
        actionRow.addView(
            btnFolder,
            LinearLayout.LayoutParams(0, dp(42f), 1f).apply { rightMargin = dp(6f) }
        )

        btnUbisoft = secondaryButton("Ubisoft Sign-In").apply {
            setOnClickListener { openUbisoftSignIn() }
        }
        actionRow.addView(
            btnUbisoft,
            LinearLayout.LayoutParams(0, dp(42f), 1f).apply { leftMargin = dp(6f) }
        )
        rightCol.addView(
            actionRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8f)
            }
        )

        val safeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBg("#131A23", 10f, "#243142")
            setPadding(dp(12f), dp(6f), dp(12f), dp(6f))
        }
        val safeLabel = TextView(this).apply {
            text = "Safe mode (1280x720, 30 FPS cap, defaults)"
            setTextColor(Color.parseColor("#D6E0EC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        }
        safeRow.addView(safeLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        switchSafeMode = Switch(this).apply {
            isChecked = prefs.getBoolean(KEY_SAFE_MODE, false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(KEY_SAFE_MODE, checked).apply()
                refreshConfigStatus()
            }
        }
        safeRow.addView(switchSafeMode)
        rightCol.addView(safeRow)

        root.addView(rightCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f))
        setContentView(root)
    }

    private fun addInfoRow(parent: LinearLayout, label: String, value: String): TextView {
        val lbl = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#6F89A6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            setTypeface(Typeface.DEFAULT_BOLD)
        }
        parent.addView(lbl)
        val valView = TextView(this).apply {
            text = value
            setTextColor(Color.parseColor("#EAF0F7"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setSingleLine(false)
            maxLines = 2
        }
        parent.addView(
            valView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(4f)
            }
        )
        return valView
    }

    private fun secondaryButton(label: String): Button = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(Color.parseColor("#EAF0F7"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
        background = roundedBg("#1C2633", 10f, "#2F4054")
    }

    private fun deviceSummary(): String {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val ramGb = Math.max(1L, Math.round(mi.totalMem / (1024.0 * 1024.0 * 1024.0)))
        val gpu = runCatching { GPUInformation.getRenderer(this) }.getOrNull().orEmpty().ifBlank { "GPU unknown" }
        return "$gpu  •  ${ramGb} GB RAM  •  Android ${Build.VERSION.RELEASE}"
    }

    private fun hasAllFilesAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

    private fun requestStorageAndPickFolder() {
        if (!hasAllFilesAccess()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                AlertDialog.Builder(this)
                    .setTitle("All files access required")
                    .setMessage("To launch AC3SP.exe directly without copying the game files, allow All files access for AC3 Launcher.")
                    .setPositiveButton("Open Settings") { _, _ ->
                        val intent = Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                        startActivityForResult(intent, REQ_ALL_FILES)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            } else {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE),
                    REQ_READ_STORAGE
                )
            }
            return
        }
        openFolderPicker()
    }

    private fun openFolderPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
        runCatching { startActivityForResult(intent, REQ_PICK_FOLDER) }
            .onFailure { toast("Folder picker unavailable: ${it.message}") }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_ALL_FILES -> {
                if (hasAllFilesAccess()) openFolderPicker()
                else toast("All files access is required to read your AC3 folder directly.")
            }
            REQ_PICK_FOLDER -> {
                if (resultCode != RESULT_OK || data?.data == null) return
                val treeUri = data.data!!
                runCatching {
                    contentResolver.takePersistableUriPermission(
                        treeUri,
                        data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val realPath = resolveRealFolderPath(treeUri)
                if (realPath == null) {
                    AlertDialog.Builder(this)
                        .setTitle("Unsupported folder location")
                        .setMessage("This location does not expose a real filesystem path that the game engine can read directly. Move or select the AC3 folder on internal storage or a standard SD card volume.")
                        .setPositiveButton("OK", null)
                        .show()
                    return
                }
                val dir = File(realPath)
                if (!dir.isDirectory || !dir.canRead()) {
                    toast("Folder is not readable. Check All files access permission.")
                    return
                }
                val exe = findAc3Exe(dir)
                if (exe == null) {
                    AlertDialog.Builder(this)
                        .setTitle("AC3SP.exe not found")
                        .setMessage("Selected folder:\n$realPath\n\nNo AC3SP.exe was found inside this folder.")
                        .setPositiveButton("OK", null)
                        .show()
                    return
                }
                registerCustomFolder(dir)
            }
            REQ_UBISOFT_AUTH -> refreshUbisoftStatus()
        }
    }

    private fun resolveRealFolderPath(treeUri: Uri): String? {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri) ?: return null
            val parts = docId.split(":", limit = 2)
            val volume = parts[0]
            val rel = if (parts.size > 1) parts[1] else ""
            when {
                volume.equals("primary", ignoreCase = true) ->
                    File(Environment.getExternalStorageDirectory(), rel).absolutePath
                else -> {
                    val candidate = File("/storage/$volume", rel)
                    if (candidate.exists()) candidate.absolutePath else null
                }
            }
        }.getOrNull()
    }

    private fun findAc3Exe(dir: File): File? {
        val direct = dir.listFiles()?.firstOrNull { it.isFile && it.name.equals("AC3SP.exe", ignoreCase = true) }
        if (direct != null) return direct
        return dir.listFiles()
            ?.filter { it.isDirectory }
            ?.firstNotNullOfOrNull { sub ->
                sub.listFiles()?.firstOrNull { it.isFile && it.name.equals("AC3SP.exe", ignoreCase = true) }
            }
    }

    private fun registerCustomFolder(dir: File) {
        val current = PrefManager.customGameManualFolders.toMutableSet()
        current.add(dir.absolutePath)
        PrefManager.customGameManualFolders = current
        val item = CustomGameScanner.createLibraryItemFromFolder(dir.absolutePath)
        val appIdInt = item?.appId
            ?.removePrefix("${GameSource.CUSTOM_GAME.name}_")
            ?.toIntOrNull()
            ?: kotlin.math.abs(dir.absolutePath.hashCode()).let { if (it == 0) 1 else it }
        prefs.edit()
            .putString(KEY_FOLDER_PATH, dir.absolutePath)
            .putInt(KEY_CUSTOM_APP_ID, appIdInt)
            .apply()
        refreshFolderStatus()
        refreshConfigStatus()
    }

    private fun openUbisoftSignIn() {
        runCatching {
            startActivityForResult(Intent(this, UbisoftOAuthActivity::class.java), REQ_UBISOFT_AUTH)
        }.onFailure {
            toast("Ubisoft sign-in unavailable: ${it.message}")
        }
    }

    private fun hasUbisoftLoaderDll(dir: File): Boolean {
        val names = setOf(
            "upc_r1_loader.dll", "upc_r1_loader64.dll",
            "uplay_r1_loader.dll", "uplay_r1_loader64.dll",
            "upc_r2_loader.dll", "upc_r2_loader64.dll",
            "ubiorbitapi_r2_loader.dll"
        )
        fun scan(f: File): Boolean =
            f.listFiles()?.any { it.isFile && it.name.lowercase() in names } == true

        if (scan(dir)) return true
        return dir.listFiles()?.any { it.isDirectory && scan(it) } == true
    }

    private fun onPlayClicked() {
        if (launching) return
        val folderPath = prefs.getString(KEY_FOLDER_PATH, null)
        val savedAppId = prefs.getInt(KEY_CUSTOM_APP_ID, -1)
        val ubisoftSignedIn = UbisoftAuthManager.load(this) != null

        if (folderPath.isNullOrBlank() || savedAppId <= 0) {
            if (ubisoftSignedIn) {
                launchUbisoftOrWarn()
            } else {
                toast("Select your AC3 folder (containing AC3SP.exe) or sign in to Ubisoft Connect first.")
            }
            return
        }

        val dir = File(folderPath)
        if (!dir.isDirectory || findAc3Exe(dir) == null) {
            toast("Saved AC3 folder is missing or AC3SP.exe is inaccessible. Please re-select the folder.")
            return
        }

        if (hasUbisoftLoaderDll(dir) && !ubisoftSignedIn) {
            AlertDialog.Builder(this)
                .setTitle("Ubisoft Connect required")
                .setMessage("This AC3 build includes Ubisoft Connect loader DLLs. Sign in with Ubisoft Connect to launch an owned copy, or continue only if this build runs standalone.")
                .setPositiveButton("Ubisoft Sign-In") { _, _ -> openUbisoftSignIn() }
                .setNegativeButton("Try Launch") { _, _ -> prepareAndLaunch(GameSource.CUSTOM_GAME, savedAppId, dir) }
                .show()
            return
        }

        prepareAndLaunch(GameSource.CUSTOM_GAME, savedAppId, dir)
    }

    private fun launchUbisoftOrWarn() {
        AlertDialog.Builder(this)
            .setTitle("Ubisoft AC3 launch")
            .setMessage("You are signed in to Ubisoft Connect, but no local AC3 folder is registered. Select your installed AC3 folder to verify its executable and launch via GameNative.")
            .setPositiveButton("Select Folder") { _, _ -> requestStorageAndPickFolder() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun prepareAndLaunch(source: GameSource, appIdInt: Int, dir: File) {
        launching = true
        btnPlay.isEnabled = false
        btnPlay.text = "PREPARING..."

        val fullAppId = "${source.name}_$appIdInt"
        val safeMode = switchSafeMode.isChecked

        scope.launch {
            try {
                val configStatus = withContext(Dispatchers.IO) {
                    applyConfigToContainer(fullAppId, safeMode)
                }
                tvConfigStatus.text = configStatus

                val intent = Intent(this@AC3HomeActivity, MainActivity::class.java).apply {
                    action = ACTION_LAUNCH_GAME
                    putExtra(EXTRA_APP_ID, appIdInt)
                    putExtra(EXTRA_GAME_SOURCE, source.name)
                }
                startActivity(intent)
            } catch (e: Exception) {
                toast("Launch failed: ${e.message}")
            } finally {
                launching = false
                btnPlay.isEnabled = true
                btnPlay.text = "PLAY"
            }
        }
    }

    private suspend fun applyConfigToContainer(fullAppId: String, safeMode: Boolean): String {
        val container = ContainerUtils.getOrCreateContainer(this, fullAppId)
        if (safeMode) {
            container.screenSize = "1280x720"
            container.envVars = setFpsCap(container.envVars, 30)
            container.saveData()
            return "Safe mode: 1280x720, 30 FPS cap"
        }

        val gpu = runCatching { GPUInformation.getRenderer(this) }.getOrNull().orEmpty()
        val best = runCatching {
            BestConfigService.fetchBestConfig(this, "Assassin's Creed III", gpu, "custom")
        }.getOrNull()

        if (best != null && best.matchType != "no_match") {
            val parsed = runCatching {
                BestConfigService.parseConfigToContainerData(
                    context = this,
                    configJson = best.bestConfig,
                    matchType = best.matchType,
                    applyKnownConfig = true,
                    storeMatch = true,
                    matchedGpu = best.matchedGpu
                )
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) {
                applyParsedMap(container, parsed)
                container.saveData()
                return "Matched (${best.matchType}): ${best.matchedGpu.ifBlank { gpu }}"
            }
        }

        container.screenSize = "1280x720"
        container.envVars = setFpsCap(container.envVars, 30)
        container.saveData()
        return "Fallback defaults: 1280x720, 30 FPS cap"
    }

    private fun setFpsCap(envVars: String, fps: Int): String {
        val cleaned = envVars
            .replace(Regex("""(^|\s+)DXVK_FRAME_RATE=[0-9]+"""), " ")
            .trim()
        return if (cleaned.isEmpty()) "DXVK_FRAME_RATE=$fps" else "$cleaned DXVK_FRAME_RATE=$fps"
    }

    private fun applyParsedMap(container: Any, parsed: Map<String, Any?>) {
        val methods = container.javaClass.methods
        for ((key, value) in parsed) {
            if (value == null) continue
            val setterName = "set" + key.replaceFirstChar { it.uppercaseChar() }
            val method = methods.firstOrNull { m ->
                m.name == setterName && m.parameterTypes.size == 1
            } ?: continue
            runCatching {
                val pType = method.parameterTypes[0]
                when {
                    pType.isInstance(value) -> method.invoke(container, value)
                    pType == Int::class.javaPrimitiveType && value is Number -> method.invoke(container, value.toInt())
                    pType == Boolean::class.javaPrimitiveType && value is Boolean -> method.invoke(container, value)
                    pType == String::class.java -> method.invoke(container, value.toString())
                }
            }
        }
    }

    private fun refreshAllStatuses() {
        refreshFolderStatus()
        refreshUbisoftStatus()
        refreshConfigStatus()
        refreshControllerStatus()
    }

    private fun refreshFolderStatus() {
        val path = prefs.getString(KEY_FOLDER_PATH, null)
        if (path.isNullOrBlank()) {
            tvFolderStatus.text = "Not selected"
            tvFolderStatus.setTextColor(Color.parseColor("#E8B968"))
            return
        }
        val dir = File(path)
        if (!dir.isDirectory || !dir.canRead()) {
            tvFolderStatus.text = "Unreadable: $path"
            tvFolderStatus.setTextColor(Color.parseColor("#F08A6C"))
            return
        }
        val exe = findAc3Exe(dir)
        if (exe != null) {
            val tag = if (hasUbisoftLoaderDll(dir)) " (Ubisoft DLLs detected)" else ""
            tvFolderStatus.text = "Ready: ${dir.name}$tag"
            tvFolderStatus.setTextColor(Color.parseColor("#5ED38A"))
        } else {
            tvFolderStatus.text = "AC3SP.exe missing in ${dir.name}"
            tvFolderStatus.setTextColor(Color.parseColor("#F08A6C"))
        }
    }

    private fun refreshUbisoftStatus() {
        val name = runCatching { UbisoftAuthManager.displayName(this) }.getOrNull()
        if (!name.isNullOrBlank()) {
            tvUbisoftStatus.text = "Signed in as $name"
            tvUbisoftStatus.setTextColor(Color.parseColor("#5ED38A"))
            btnUbisoft.text = "Ubisoft Account"
        } else {
            tvUbisoftStatus.text = "Not signed in (required for Ubisoft Connect builds)"
            tvUbisoftStatus.setTextColor(Color.parseColor("#B8C7D9"))
            btnUbisoft.text = "Ubisoft Sign-In"
        }
    }

    private fun refreshConfigStatus() {
        tvConfigStatus.text = if (switchSafeMode.isChecked) {
            "Safe mode: 1280x720, 30 FPS cap"
        } else {
            "Auto via BestConfigService (fallback: 1280x720, 30 FPS)"
        }
    }

    private fun refreshControllerStatus() {
        val names = InputDevice.getDeviceIds().toList().mapNotNull { id ->
            val dev = InputDevice.getDevice(id) ?: return@mapNotNull null
            val src = dev.sources
            val isPad = (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (isPad && !dev.isVirtual) dev.name else null
        }
        if (names.isEmpty()) {
            tvControllerStatus.text = "None detected (touch controls available in-game)"
            tvControllerStatus.setTextColor(Color.parseColor("#B8C7D9"))
        } else {
            tvControllerStatus.text = "Connected: ${names.first()}"
            tvControllerStatus.setTextColor(Color.parseColor("#5ED38A"))
        }
    }

    private fun toast(msg: String) {
        runOnUiThread {
            if (!isFinishing && !isDestroyed) {
                AlertDialog.Builder(this)
                    .setMessage(msg)
                    .setPositiveButton("OK", null)
                    .show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        inputManager?.registerInputDeviceListener(this, null)
        refreshAllStatuses()
    }

    override fun onPause() {
        super.onPause()
        inputManager?.unregisterInputDeviceListener(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    override fun onInputDeviceAdded(deviceId: Int) = runOnUiThread { refreshControllerStatus() }
    override fun onInputDeviceRemoved(deviceId: Int) = runOnUiThread { refreshControllerStatus() }
    override fun onInputDeviceChanged(deviceId: Int) = runOnUiThread { refreshControllerStatus() }

    companion object {
        private const val ACTION_LAUNCH_GAME = "app.gamenative.LAUNCH_GAME"
        private const val EXTRA_APP_ID = "app_id"
        private const val EXTRA_GAME_SOURCE = "game_source"
        private const val PREFS_NAME = "ac3_launcher_prefs"
        private const val KEY_FOLDER_PATH = "folder_path"
        private const val KEY_CUSTOM_APP_ID = "custom_app_id"
        private const val KEY_SAFE_MODE = "safe_mode"
        private const val REQ_ALL_FILES = 4001
        private const val REQ_READ_STORAGE = 4002
        private const val REQ_PICK_FOLDER = 4003
        private const val REQ_UBISOFT_AUTH = 4004
    }
}
