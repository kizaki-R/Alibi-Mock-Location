package com.kizakiworks.alibimocklocation.xposed.hooks

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import com.kizakiworks.alibimocklocation.config.ModuleConfig
import com.kizakiworks.alibimocklocation.xposed.ConfigReader
import com.kizakiworks.alibimocklocation.xposed.HookLogger
import com.kizakiworks.alibimocklocation.xposed.HookUtil
import io.github.libxposed.api.XposedInterface

/**
 * Strips android.permission.ACCESS_MOCK_LOCATION from PackageManager queries so target apps
 * cannot enumerate installed mock location apps.
 */
object PackageManagerHook {

    fun install(module: XposedInterface, classLoader: ClassLoader, packageName: String) {
        val pmClass = HookUtil.findClassOrNull("android.app.ApplicationPackageManager", classLoader)
            ?: PackageManager::class.java

        var hooked = 0

        for (methodName in listOf("getPackageInfo", "getPackageInfoAsUser")) {
            hooked += HookUtil.hookAllMethods(module, pmClass, methodName) { chain ->
                val result = chain.proceed() as? PackageInfo ?: return@hookAllMethods null
                if (ConfigReader.hideMockPackages()) {
                    sanitizePackageInfo(result, packageName, methodName)
                }
                result
            }
        }

        for (methodName in listOf("getInstalledPackages", "getInstalledPackagesAsUser")) {
            hooked += HookUtil.hookAllMethods(module, pmClass, methodName) { chain ->
                val result = chain.proceed()
                if (ConfigReader.hideMockPackages() && result is List<*>) {
                    var strippedCount = 0
                    for (item in result) {
                        if (item is PackageInfo && sanitizePackageInfo(item, packageName, null)) {
                            strippedCount++
                        }
                    }
                    if (strippedCount > 0) {
                        HookLogger.debug("[$packageName] PM.$methodName stripped ACCESS_MOCK_LOCATION from $strippedCount packages")
                    }
                }
                result
            }
        }

        hooked += HookUtil.hookAllMethods(module, pmClass, "checkPermission") { chain ->
            if (ConfigReader.hideMockPackages() && chain.args.isNotEmpty()) {
                val perm = chain.args[0] as? String
                if (ModuleConfig.isMockPermission(perm)) {
                    HookLogger.debug("[$packageName] PM.checkPermission(ACCESS_MOCK_LOCATION) -> PERMISSION_DENIED")
                    return@hookAllMethods PackageManager.PERMISSION_DENIED
                }
            }
            chain.proceed()
        }

        HookLogger.info("[$packageName] PackageManagerHook installed ($hooked methods on ${pmClass.simpleName})")
    }

    private fun sanitizePackageInfo(
        info: PackageInfo,
        callerPackage: String,
        logMethod: String?
    ): Boolean {
        val filtered = ModuleConfig.filterMockPermission(
            info.requestedPermissions,
            info.requestedPermissionsFlags
        ) ?: return false

        info.requestedPermissions = filtered.first
        info.requestedPermissionsFlags = filtered.second
        if (logMethod != null) {
            HookLogger.debug("[$callerPackage] PM.$logMethod(${info.packageName}) stripped ACCESS_MOCK_LOCATION")
        }
        return true
    }
}
