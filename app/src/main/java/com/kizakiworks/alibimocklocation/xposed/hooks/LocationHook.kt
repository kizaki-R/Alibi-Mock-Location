package com.kizakiworks.alibimocklocation.xposed.hooks

import android.location.Location
import android.os.Bundle
import com.kizakiworks.alibimocklocation.config.ModuleConfig
import com.kizakiworks.alibimocklocation.xposed.ConfigReader
import com.kizakiworks.alibimocklocation.xposed.HookLogger
import com.kizakiworks.alibimocklocation.xposed.HookUtil
import io.github.libxposed.api.XposedInterface

/**
 * Strips mock location flags and mock-related extras from [android.location.Location].
 */
object LocationHook {

    fun install(module: XposedInterface, classLoader: ClassLoader, packageName: String) {
        val locationClass = HookUtil.findClassOrNull("android.location.Location", classLoader)
            ?: Location::class.java

        var hooked = 0

        for (getter in listOf("isMock", "isFromMockProvider")) {
            hooked += HookUtil.hookAllMethods(module, locationClass, getter) { chain ->
                if (ConfigReader.hideMockLocation()) {
                    HookLogger.debug("[$packageName] Location.$getter() -> false")
                    return@hookAllMethods false
                }
                chain.proceed()
            }
        }

        for (setter in listOf("setMock", "setIsFromMockProvider")) {
            hooked += HookUtil.hookAllMethods(module, locationClass, setter) { chain ->
                if (ConfigReader.hideMockLocation() && chain.args.isNotEmpty() && chain.args[0] == true) {
                    HookLogger.debug("[$packageName] Location.$setter(true) -> coerced to false")
                    return@hookAllMethods chain.proceed(arrayOf<Any?>(false))
                }
                chain.proceed()
            }
        }

        hooked += HookUtil.hookAllMethods(module, locationClass, "getExtras") { chain ->
            val result = chain.proceed() as? Bundle ?: return@hookAllMethods null
            if (!ConfigReader.hideMockLocation()) {
                return@hookAllMethods result
            }
            val hasMockKey = ModuleConfig.MOCK_EXTRA_KEYS.any { result.containsKey(it) }
            if (!hasMockKey) {
                return@hookAllMethods result
            }
            val sanitized = Bundle(result)
            for (key in ModuleConfig.MOCK_EXTRA_KEYS) {
                sanitized.remove(key)
            }
            HookLogger.debug("[$packageName] Location.getExtras() stripped mock keys")
            sanitized
        }

        HookLogger.info("[$packageName] LocationHook installed ($hooked methods)")
    }
}
