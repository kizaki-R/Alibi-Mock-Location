package com.kizakiworks.alibimocklocation.xposed

import android.content.SharedPreferences
import com.kizakiworks.alibimocklocation.config.ModuleConfig
import io.github.libxposed.api.XposedInterface

object ConfigReader {

    @Volatile
    private var remotePrefs: SharedPreferences? = null

    fun init(module: XposedInterface) {
        remotePrefs = runCatching {
            module.getRemotePreferences(ModuleConfig.PREFS_NAME)
        }.onFailure {
            HookLogger.warn("RemotePreferences unavailable, using safe defaults", it)
        }.getOrNull()
    }

    private fun readBool(key: String, defaultValue: Boolean): Boolean {
        val prefs = remotePrefs ?: return defaultValue
        return runCatching { prefs.getBoolean(key, defaultValue) }.getOrDefault(defaultValue)
    }

    fun hideMockLocation(): Boolean =
        readBool(ModuleConfig.KEY_HIDE_MOCK_LOCATION, ModuleConfig.DEFAULT_HIDE_MOCK_LOCATION)

    fun hideMockSettings(): Boolean =
        readBool(ModuleConfig.KEY_HIDE_MOCK_SETTINGS, ModuleConfig.DEFAULT_HIDE_MOCK_SETTINGS)

    fun hideMockPackages(): Boolean =
        readBool(ModuleConfig.KEY_HIDE_MOCK_PACKAGES, ModuleConfig.DEFAULT_HIDE_MOCK_PACKAGES)

    fun hideDevOptions(): Boolean =
        readBool(ModuleConfig.KEY_HIDE_DEV_OPTIONS, ModuleConfig.DEFAULT_HIDE_DEV_OPTIONS)

    fun verboseLogging(): Boolean =
        readBool(ModuleConfig.KEY_VERBOSE_LOGGING, ModuleConfig.DEFAULT_VERBOSE_LOGGING)
}
