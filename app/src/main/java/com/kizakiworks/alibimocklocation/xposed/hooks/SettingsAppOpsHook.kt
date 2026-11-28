package com.kizakiworks.alibimocklocation.xposed.hooks

import android.app.AppOpsManager
import android.provider.Settings
import com.kizakiworks.alibimocklocation.config.ModuleConfig
import com.kizakiworks.alibimocklocation.xposed.ConfigReader
import com.kizakiworks.alibimocklocation.xposed.HookLogger
import com.kizakiworks.alibimocklocation.xposed.HookUtil
import io.github.libxposed.api.XposedInterface

/**
 * Hides legacy Settings.Secure.ALLOW_MOCK_LOCATION ("mock_location") and AppOpsManager
 * mock-location op states from inspected target apps.
 */
object SettingsAppOpsHook {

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

    private val APPOPS_CHECK_METHODS = listOf(
        "checkOp",
        "checkOpNoThrow",
        "unsafeCheckOp",
        "unsafeCheckOpNoThrow",
        "noteOp",
        "noteOpNoThrow",
        "checkOpRaw",
        "checkOpRawNoThrow"
    )

    fun install(module: XposedInterface, classLoader: ClassLoader, packageName: String) {
        val secureCount = hookSettingsSecure(module, classLoader, packageName)
        val appOpsCount = hookAppOpsManager(module, classLoader, packageName)
        HookLogger.info("[$packageName] SettingsAppOpsHook installed (secure=$secureCount, appOps=$appOpsCount)")
    }

    private fun hookSettingsSecure(
        module: XposedInterface,
        classLoader: ClassLoader,
        packageName: String
    ): Int {
        val secureClass = HookUtil.findClassOrNull("android.provider.Settings\$Secure", classLoader)
            ?: Settings.Secure::class.java
        var count = 0
        for (methodName in SETTING_GETTERS) {
            count += HookUtil.hookAllMethods(module, secureClass, methodName) { chain ->
                if (ConfigReader.hideMockSettings() && chain.args.size >= 2) {
                    val key = chain.args[1] as? String
                    if (ModuleConfig.isMockSettingKey(key)) {
                        val spoofed = HookUtil.zeroValueForSettingReturn(chain.executable)
                        HookLogger.debug("[$packageName] Settings.Secure.$methodName($key) -> $spoofed")
                        return@hookAllMethods spoofed
                    }
                }
                chain.proceed()
            }
        }
        return count
    }

    private fun hookAppOpsManager(
        module: XposedInterface,
        classLoader: ClassLoader,
        packageName: String
    ): Int {
        val appOpsClass = HookUtil.findClassOrNull("android.app.AppOpsManager", classLoader)
            ?: AppOpsManager::class.java
        var count = 0

        for (methodName in APPOPS_CHECK_METHODS) {
            count += HookUtil.hookAllMethods(module, appOpsClass, methodName) { chain ->
                if (ConfigReader.hideMockSettings() && chain.args.isNotEmpty()) {
                    if (ModuleConfig.isMockAppOp(chain.args[0])) {
                        HookLogger.debug("[$packageName] AppOpsManager.$methodName(mock_location) -> MODE_ERRORED")
                        return@hookAllMethods AppOpsManager.MODE_ERRORED
                    }
                }
                chain.proceed()
            }
        }

        count += HookUtil.hookAllMethods(module, appOpsClass, "getPackagesForOps") { chain ->
            if (ConfigReader.hideMockSettings() && chain.args.isNotEmpty()) {
                when (val ops = chain.args[0]) {
                    is IntArray -> {
                        if (ops.isNotEmpty() && ops.all { it == ModuleConfig.OP_CODE_MOCK_LOCATION }) {
                            HookLogger.debug("[$packageName] AppOpsManager.getPackagesForOps(OP_MOCK_LOCATION) -> emptyList")
                            return@hookAllMethods emptyList<Any>()
                        }
                    }

                    is Array<*> -> {
                        if (ops.isNotEmpty() && ops.all { it == ModuleConfig.OPSTR_MOCK_LOCATION }) {
                            HookLogger.debug("[$packageName] AppOpsManager.getPackagesForOps(OPSTR_MOCK_LOCATION) -> emptyList")
                            return@hookAllMethods emptyList<Any>()
                        }
                    }
                }
            }
            chain.proceed()
        }

        return count
    }
}
