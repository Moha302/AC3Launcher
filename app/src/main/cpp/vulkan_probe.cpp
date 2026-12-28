#include <jni.h>
#include <dlfcn.h>
#include <string>
#include <cstdint>
#include <cstring>
#include <vector>

// Minimal Vulkan ABI structs so we can dlopen libvulkan.so with zero external headers
typedef uint32_t VkFlags;
typedef int32_t VkResult;
typedef void* VkInstance;
typedef void* VkPhysicalDevice;

constexpr VkResult VK_SUCCESS = 0;

struct VkApplicationInfo {
    int sType;
    const void* pNext;
    const char* pApplicationName;
    uint32_t applicationVersion;
    const char* pEngineName;
    uint32_t engineVersion;
    uint32_t apiVersion;
};

struct VkInstanceCreateInfo {
    int sType;
    const void* pNext;
    VkFlags flags;
    const VkApplicationInfo* pApplicationInfo;
    uint32_t enabledLayerCount;
    const char* const* ppEnabledLayerNames;
    uint32_t enabledExtensionCount;
    const char* const* ppEnabledExtensionNames;
};

struct VkPhysicalDevicePropertiesPartial {
    uint32_t apiVersion;
    uint32_t driverVersion;
    uint32_t vendorID;
    uint32_t deviceID;
    int deviceType;
    char deviceName[256];
    uint8_t padding[1024];
};

using PFN_vkCreateInstance = VkResult (*)(const VkInstanceCreateInfo*, const void*, VkInstance*);
using PFN_vkDestroyInstance = void (*)(VkInstance, const void*);
using PFN_vkEnumeratePhysicalDevices = VkResult (*)(VkInstance, uint32_t*, VkPhysicalDevice*);
using PFN_vkGetPhysicalDeviceProperties = void (*)(VkPhysicalDevice, VkPhysicalDevicePropertiesPartial*);

extern "C" JNIEXPORT jstring JNICALL
Java_com_ac3_launcher_VulkanProbe_nativeGetGpuInfo(JNIEnv* env, jobject /* thiz */) {
    void* lib = dlopen("libvulkan.so", RTLD_NOW | RTLD_LOCAL);
    if (!lib) {
        return env->NewStringUTF("UNKNOWN|0|0|0");
    }

    auto vkCreateInstance = reinterpret_cast<PFN_vkCreateInstance>(dlsym(lib, "vkCreateInstance"));
    auto vkDestroyInstance = reinterpret_cast<PFN_vkDestroyInstance>(dlsym(lib, "vkDestroyInstance"));
    auto vkEnumeratePhysicalDevices = reinterpret_cast<PFN_vkEnumeratePhysicalDevices>(dlsym(lib, "vkEnumeratePhysicalDevices"));
    auto vkGetPhysicalDeviceProperties = reinterpret_cast<PFN_vkGetPhysicalDeviceProperties>(dlsym(lib, "vkGetPhysicalDeviceProperties"));

    if (!vkCreateInstance || !vkDestroyInstance || !vkEnumeratePhysicalDevices || !vkGetPhysicalDeviceProperties) {
        dlclose(lib);
        return env->NewStringUTF("UNKNOWN|0|0|0");
    }

    VkApplicationInfo appInfo{};
    appInfo.sType = 0; // VK_STRUCTURE_TYPE_APPLICATION_INFO
    appInfo.pApplicationName = "AC3Launcher";
    appInfo.apiVersion = (1u << 22) | (1u << 12); // Vulkan 1.1

    VkInstanceCreateInfo createInfo{};
    createInfo.sType = 1; // VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO
    createInfo.pApplicationInfo = &appInfo;

    VkInstance instance = nullptr;
    if (vkCreateInstance(&createInfo, nullptr, &instance) != VK_SUCCESS || !instance) {
        dlclose(lib);
        return env->NewStringUTF("UNKNOWN|0|0|0");
    }

    uint32_t deviceCount = 0;
    vkEnumeratePhysicalDevices(instance, &deviceCount, nullptr);
    std::string result = "UNKNOWN|0|0|0";

    if (deviceCount > 0) {
        std::vector<VkPhysicalDevice> devices(deviceCount);
        if (vkEnumeratePhysicalDevices(instance, &deviceCount, devices.data()) == VK_SUCCESS) {
            VkPhysicalDevicePropertiesPartial props{};
            vkGetPhysicalDeviceProperties(devices[0], &props);
            uint32_t major = props.apiVersion >> 22;
            uint32_t minor = (props.apiVersion >> 12) & 0x3FF;
            result = std::string(props.deviceName) + "|" +
                     std::to_string(props.vendorID) + "|" +
                     std::to_string(props.deviceID) + "|" +
                     std::to_string(major) + "." + std::to_string(minor);
        }
    }

    vkDestroyInstance(instance, nullptr);
    dlclose(lib);
    return env->NewStringUTF(result.c_str());
}
