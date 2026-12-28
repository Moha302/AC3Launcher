package com.ac3.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File

data class InstalledRuntime(
    val packageName: String,
    val displayName: String
)

sealed class LaunchResult {
    data class Launched(val runtimeName: String) : LaunchResult()
    data class MissingRuntime(val downloadUrl: String) : LaunchResult()
    data class Failed(val reason: String) : LaunchResult()
}

object RuntimeLauncher {

    const val WINLATOR_RELEASES_URL = "https://github.com/brunodev85/winlator/releases"

    private val candidates = listOf(
        "com.winlator.cmod" to "Winlator Cmod",
        "com.winlator.frost" to "Winlator Frost",
        "com.winlator.glibc" to "Winlator Glibc",
        "com.winlator.bionic" to "Winlator Bionic",
        "com.winlator" to "Winlator",
        "com.xiaoji.egggame" to "GameHub"
    )

    fun detectInstalledRuntime(context: Context): InstalledRuntime? {
        val pm = context.packageManager
        for ((pkg, label) in candidates) {
            if (pm.getLaunchIntentForPackage(pkg) != null) {
                return InstalledRuntime(pkg, label)
            }
        }
        return null
    }

    fun writeDesktopShortcut(outDir: File, profile: LaunchProfile, safeMode: Boolean, gameFolderName: String): File {
        val driver = if (safeMode) "virgl" else profile.driver
        val dxvk = if (safeMode) "wined3d" else profile.dxvkVersion
        val width = if (safeMode) 800 else profile.width
        val height = if (safeMode) 600 else profile.height
        val desktopContent = buildString {
            appendLine("[Desktop Entry]")
            appendLine("Name=Assassin's Creed III (AC3Launcher)")
            appendLine("Exec=wine "D:/$gameFolderName/AC3SP.exe"")
            appendLine("Type=Application")
            appendLine("StartupNotify=true")
            appendLine("")
            appendLine("[Extra Data]")
            appendLine("graphicsDriver=$driver")
            appendLine("dxwrapper=${if (dxvk == "wined3d") "wined3d" else "dxvk"}")
            appendLine("screenSize=${width}x${height}")
            appendLine("envVars=DXVK_FRAME_RATE=${profile.fpsCap} DXVK_ASYNC=1 BOX64_DYNAREC_BIGBLOCK=${profile.box64Env["BOX64_DYNAREC_BIGBLOCK"] ?: "1"}")
        }
        return File(outDir, "AC3_Launcher.desktop").apply { writeText(desktopContent) }
    }

    fun copyConfigToGameFolder(context: Context, treeUri: Uri, iniContent: String): Boolean {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val targetUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                "text/plain",
                "AC3Launcher_Assassin3.ini"
            ) ?: return false
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(iniContent.toByteArray(Charsets.UTF_8))
            }
            true
        }.getOrDefault(false)
    }

    fun launch(
        context: Context,
        profile: LaunchProfile,
        safeMode: Boolean,
        gameFolderUri: String?,
        gameFolderName: String
    ): LaunchResult {
        val outDir = Assassin3ConfigPatcher.writeOptimizedFiles(context, profile, safeMode)
        writeDesktopShortcut(outDir, profile, safeMode, gameFolderName)

        if (!gameFolderUri.isNullOrBlank()) {
            val iniFile = File(outDir, "Assassin3.ini")
            if (iniFile.exists()) {
                copyConfigToGameFolder(context, Uri.parse(gameFolderUri), iniFile.readText())
            }
        }

        val runtime = detectInstalledRuntime(context)
            ?: return LaunchResult.MissingRuntime(WINLATOR_RELEASES_URL)

        val intent = context.packageManager.getLaunchIntentForPackage(runtime.packageName)
            ?: return LaunchResult.MissingRuntime(WINLATOR_RELEASES_URL)

        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            LaunchResult.Launched(runtime.displayName)
        } catch (e: Exception) {
            LaunchResult.Failed(e.message ?: "Could not open ${runtime.displayName}")
        }
    }

    fun openDownloadPage(context: Context, url: String = WINLATOR_RELEASES_URL) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
