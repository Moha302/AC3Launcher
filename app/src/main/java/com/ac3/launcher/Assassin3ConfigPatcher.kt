package com.ac3.launcher

import android.content.Context
import java.io.File

object Assassin3ConfigPatcher {

    fun writeOptimizedFiles(context: Context, profile: LaunchProfile, safeMode: Boolean): File {
        val outDir = File(context.getExternalFilesDir(null), "ac3_profile").apply { mkdirs() }
        val width = if (safeMode) 800 else profile.width
        val height = if (safeMode) 600 else profile.height
        val fpsCap = if (safeMode) 30 else profile.fpsCap
        val quality = if (profile.family == GpuFamily.ADRENO && !safeMode) 2 else 1

        val iniContent = buildString {
            appendLine("[Graphics_DX11]")
            appendLine("DisplayWidth=$width")
            appendLine("DisplayHeight=$height")
            appendLine("RefreshRate=$fpsCap")
            appendLine("VSync=0")
            appendLine("MultiSampleType=0")
            appendLine("EnvironmentQuality=$quality")
            appendLine("TextureQuality=2")
            appendLine("ShadowQuality=1")
            appendLine("ReflectionQuality=0")
            appendLine("VolumetricFog=0")
        }
        File(outDir, "Assassin3.ini").writeText(iniContent)

        val envFile = File(outDir, "container.env")
        val envContent = buildString {
            appendLine("AC3_DRIVER=${if (safeMode) "virgl" else profile.driver}")
            appendLine("AC3_DXVK=${if (safeMode) "wined3d" else profile.dxvkVersion}")
            appendLine("AC3_CPU_AFFINITY=${profile.cpuCores}")
            appendLine("DXVK_FRAME_RATE=$fpsCap")
            appendLine("DXVK_STATE_CACHE_PATH=${outDir.absolutePath}/dxvk_cache")
            profile.box64Env.forEach { (k, v) -> appendLine("$k=$v") }
        }
        envFile.writeText(envContent)
        return outDir
    }
}
