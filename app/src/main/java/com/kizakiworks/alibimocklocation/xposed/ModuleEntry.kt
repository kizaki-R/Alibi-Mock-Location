package com.kizakiworks.alibimocklocation.xposed

import com.kizakiworks.alibimocklocation.xposed.hooks.DevOptionsHook
import com.kizakiworks.alibimocklocation.xposed.hooks.LocationHook
import com.kizakiworks.alibimocklocation.xposed.hooks.PackageManagerHook
import com.kizakiworks.alibimocklocation.xposed.hooks.SettingsAppOpsHook
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import java.util.concurrent.atomic.AtomicBoolean

class ModuleEntry : XposedModule() {

    private val hooksInstalled = AtomicBoolean(false)

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        HookLogger.init(this)
        ConfigReader.init(this)
        HookLogger.info(
            "Module loaded in ${param.processName} (framework=$frameworkName $frameworkVersion, libxposed API $apiVersion)"
        )
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!hooksInstalled.compareAndSet(false, true)) {
            return
        }
        val pkg = param.packageName
        HookLogger.info("Installing anti-detection hooks in package=$pkg")
        LocationHook.install(this, param.classLoader, pkg)
        SettingsAppOpsHook.install(this, param.classLoader, pkg)
        PackageManagerHook.install(this, param.classLoader, pkg)
        DevOptionsHook.install(this, param.classLoader, pkg)
    }
}
