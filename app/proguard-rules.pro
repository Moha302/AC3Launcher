# Keep JNI methods for Vulkan hardware probe
-keepclasseswithmembernames class com.ac3.launcher.VulkanProbe {
    native <methods>;
}
