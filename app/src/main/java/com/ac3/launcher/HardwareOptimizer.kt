package com.ac3.launcher

import android.app.ActivityManager
import android.content.Context
import android.os.Build

object VulkanProbe {
    private val loaded: Boolean = try {
        System.loadLibrary("ac3_vulkan_probe")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    external fun nativeGetGpuInfo(): String

    fun query(): GpuInfo {
        if (!loaded) return GpuInfo("Unknown GPU", 0, 0, "N/A")
        val raw = runCatching { nativeGetGpuInfo() }.getOrDefault("UNKNOWN|0|0|0")
        val parts = raw.split("|")
        return GpuInfo(
            name = parts.getOrNull(0).takeUnless { it.isNullOrBlank() || it == "UNKNOWN" }
                ?: Build.HARDWARE,
            vendorId = parts.getOrNull(1)?.toLongOrNull() ?: 0L,
            deviceId = parts.getOrNull(2)?.toLongOrNull() ?: 0L,
            vulkanVersion = parts.getOrNull(3) ?: "N/A"
        )
    }
}

data class GpuInfo(
    val name: String,
    val vendorId: Long,
    val deviceId: Long,
    val vulkanVersion: String
)

enum class GpuFamily(val label: String) {
    ADRENO("Snapdragon / Adreno"),
    MALI_IMMORTALIS("MediaTek / Mali-Immortalis"),
    OTHER("Generic / Fallback")
}

data class LaunchProfile(
    val family: GpuFamily,
    val gpuInfo: GpuInfo,
    val socLabel: String,
    val ramGb: Int,
    val driver: String,
    val dxvkVersion: String,
    val width: Int,
    val height: Int,
    val fpsCap: Int,
    val cpuCores: String,
    val box64Env: Map<String, String>
)

object HardwareOptimizer {

    fun detectGpuFamily(gpuInfo: GpuInfo): GpuFamily {
        val name = gpuInfo.name.lowercase()
        return when {
            // Qualcomm Adreno vendor ID is 0x5143 (20803)
            gpuInfo.vendorId == 0x5143L || "adreno" in name -> GpuFamily.ADRENO
            // ARM Mali / Immortalis vendor ID is 0x13B5 (5045)
            gpuInfo.vendorId == 0x13B5L || "mali" in name || "immortalis" in name -> GpuFamily.MALI_IMMORTALIS
            else -> GpuFamily.OTHER
        }
    }

    fun getTotalRamGb(context: Context): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return ((info.totalMem / (1024L * 1024L * 1024L)).toInt()).coerceAtLeast(1)
    }

    fun detectSocLabel(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}".trim()
        } else {
            Build.HARDWARE
        }
    }

    fun buildRecommendedProfile(context: Context): LaunchProfile {
        val gpuInfo = VulkanProbe.query()
        val family = detectGpuFamily(gpuInfo)
        val ramGb = getTotalRamGb(context)
        val highMem = ramGb >= 8
        val coreCount = Runtime.getRuntime().availableProcessors()
        val perfAffinity = if (coreCount >= 8) "4,5,6,7" else (0 until coreCount).joinToString(",")

        return when (family) {
            GpuFamily.ADRENO -> LaunchProfile(
                family = family,
                gpuInfo = gpuInfo,
                socLabel = detectSocLabel(),
                ramGb = ramGb,
                driver = "turnip",
                dxvkVersion = if (highMem) "2.4" else "1.10.3-async",
                width = if (highMem) 1280 else 960,
                height = if (highMem) 720 else 540,
                fpsCap = if (highMem) 60 else 30,
                cpuCores = perfAffinity,
                box64Env = mapOf(
                    "BOX64_DYNAREC_BIGBLOCK" to "3",
                    "BOX64_DYNAREC_STRONGMEM" to "0",
                    "BOX64_DYNAREC_FASTROUND" to "1",
                    "BOX64_DYNAREC_SAFEFLAGS" to "1",
                    "BOX64_DYNAREC_WAIT" to "1",
                    "DXVK_ASYNC" to "1"
                )
            )

            GpuFamily.MALI_IMMORTALIS -> LaunchProfile(
                family = family,
                gpuInfo = gpuInfo,
                socLabel = detectSocLabel(),
                ramGb = ramGb,
                driver = "vortek",
                dxvkVersion = "1.10.3-async",
                width = 960,
                height = 540,
                fpsCap = 30,
                cpuCores = perfAffinity,
                box64Env = mapOf(
                    "BOX64_DYNAREC_BIGBLOCK" to "1",
                    "BOX64_DYNAREC_STRONGMEM" to "1",
                    "BOX64_DYNAREC_FASTROUND" to "1",
                    "BOX64_DYNAREC_SAFEFLAGS" to "2",
                    "DXVK_ASYNC" to "1"
                )
            )

            GpuFamily.OTHER -> LaunchProfile(
                family = family,
                gpuInfo = gpuInfo,
                socLabel = detectSocLabel(),
                ramGb = ramGb,
                driver = "virgl",
                dxvkVersion = "wined3d",
                width = 800,
                height = 600,
                fpsCap = 30,
                cpuCores = (0 until coreCount).joinToString(","),
                box64Env = mapOf(
                    "BOX64_DYNAREC_SAFEFLAGS" to "2",
                    "BOX64_DYNAREC_STRONGMEM" to "2"
                )
            )
        }
    }
}
