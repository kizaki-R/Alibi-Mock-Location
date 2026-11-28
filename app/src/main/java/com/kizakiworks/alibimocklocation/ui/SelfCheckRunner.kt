package com.kizakiworks.alibimocklocation.ui

import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.kizakiworks.alibimocklocation.config.ModuleConfig

data class MockAppInfo(
    val label: String,
    val packageName: String,
    val isActiveProvider: Boolean
)

data class SelfCheckResult(
    val mockApps: List<MockAppInfo>,
    val settingsMockDetected: Boolean,
    val appOpsMockAllowed: Boolean,
    val devOptionsEnabled: Boolean
)

object SelfCheckRunner {

    fun run(context: Context): SelfCheckResult {
        return SelfCheckResult(
            mockApps = probeMockProviderApps(context),
            settingsMockDetected = probeSettingsMockLocation(context),
            appOpsMockAllowed = probeAppOpsMockLocation(context),
            devOptionsEnabled = probeDevOptions(context)
        )
    }

    @Suppress("DEPRECATION")
    private fun probeMockProviderApps(context: Context): List<MockAppInfo> {
        val pm = context.packageManager
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
        val packages = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            } else {
                pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
            }
        }.getOrDefault(emptyList())

        val result = ArrayList<MockAppInfo>()
        for (info in packages) {
            val perms = info.requestedPermissions ?: continue
            if (perms.none { ModuleConfig.isMockPermission(it) }) continue
            if (info.packageName == context.packageName) continue

            val appInfo = info.applicationInfo
            val label = if (appInfo != null) {
                runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(info.packageName)
            } else {
                info.packageName
            }

            val isActive = if (appOps != null && appInfo != null) {
                runCatching {
                    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        appOps.unsafeCheckOpNoThrow(
                            ModuleConfig.OPSTR_MOCK_LOCATION,
                            appInfo.uid,
                            info.packageName
                        )
                    } else {
                        appOps.checkOpNoThrow(
                            ModuleConfig.OPSTR_MOCK_LOCATION,
                            appInfo.uid,
                            info.packageName
                        )
                    }
                    mode == AppOpsManager.MODE_ALLOWED
                }.getOrDefault(false)
            } else {
                false
            }

            result.add(MockAppInfo(label = label, packageName = info.packageName, isActiveProvider = isActive))
        }

        // Sort active mock provider first, then by label
        return result.sortedWith(
            compareByDescending<MockAppInfo> { it.isActiveProvider }.thenBy { it.label.lowercase() }
        )
    }

    private fun probeSettingsMockLocation(context: Context): Boolean {
        val raw = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                ModuleConfig.SETTING_ALLOW_MOCK_LOCATION
            )
        }.getOrNull()
        return raw != null && raw != "0" && raw.isNotBlank()
    }

    @Suppress("DEPRECATION")
    private fun probeAppOpsMockLocation(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    ModuleConfig.OPSTR_MOCK_LOCATION,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                appOps.checkOpNoThrow(
                    ModuleConfig.OPSTR_MOCK_LOCATION,
                    Process.myUid(),
                    context.packageName
                )
            }
        }.getOrDefault(AppOpsManager.MODE_ERRORED)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun probeDevOptions(context: Context): Boolean {
        val dev = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0)
        }.getOrDefault(0)
        val adb = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0)
        }.getOrDefault(0)
        return dev != 0 || adb != 0
    }
}
