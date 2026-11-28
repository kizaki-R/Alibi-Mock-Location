package com.kizakiworks.alibimocklocation.xposed.hooks

import android.provider.Settings
import com.kizakiworks.alibimocklocation.config.ModuleConfig
import com.kizakiworks.alibimocklocation.xposed.ConfigReader
import com.kizakiworks.alibimocklocation.xposed.HookLogger
import com.kizakiworks.alibimocklocation.xposed.HookUtil
import io.github.libxposed.api.XposedInterface

/**
 * Optional hook that hides Developer Options and USB/Wireless ADB debugging flags
 * from target apps that treat Developer Options as a proxy for mock location usage.
 */
object DevOptionsHook {

    private val SETTING_GETTERS = listOf(
        "getString",
        "getStringForUser",
        "getInt",
        "getIntForUser",
        "getLong",
        "getLongForUser",
        "getFloat",
        "getFloatForUser"
    )

    fun install(module: XposedInterface, classLoader: ClassLoader, packageName: String) {
        val globalClass = HookUtil.findClassOrNull("android.provider.Settings\$Global", classLoader)
            ?: Settings.Global::class.java
        val secureClass = HookUtil.findClassOrNull("android.provider.Settings\$Secure", classLoader)
            ?: Settings.Secure::class.java

        val globalCount = hookSettingsClass(module, globalClass, "Global", packageName)
        val secureCount = hookSettingsClass(module, secureClass, "Secure", packageName)
        HookLogger.info("[$packageName] DevOptionsHook installed (global=$globalCount, secure=$secureCount)")
    }

    private fun hookSettingsClass(
        module: XposedInterface,
        clazz: Class<*>,
        label: String,
        packageName: String
    ): Int {
        var count = 0
        for (methodName in SETTING_GETTERS) {
            count += HookUtil.hookAllMethods(module, clazz, methodName) { chain ->
                if (ConfigReader.hideDevOptions() && chain.args.size >= 2) {
                    val key = chain.args[1] as? String
                    if (ModuleConfig.isDevOptionSettingKey(key)) {
                        val spoofed = HookUtil.zeroValueForSettingReturn(chain.executable)
                        HookLogger.debug("[$packageName] Settings.$label.$methodName($key) -> $spoofed")
                        return@hookAllMethods spoofed
                    }
                }
                chain.proceed()
            }
        }
        return count
    }
}
