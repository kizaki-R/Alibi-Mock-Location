package com.kizakiworks.alibimocklocation.config

object ModuleConfig {
    const val MODULE_PACKAGE = "com.kizakiworks.alibimocklocation"
    const val PREFS_NAME = "alibi_mock_location_prefs"
    const val LOG_TAG = "AlibiML"

    const val KEY_HIDE_MOCK_LOCATION = "hide_mock_location"
    const val KEY_HIDE_MOCK_SETTINGS = "hide_mock_settings"
    const val KEY_HIDE_MOCK_PACKAGES = "hide_mock_packages"
    const val KEY_HIDE_DEV_OPTIONS = "hide_dev_options"
    const val KEY_VERBOSE_LOGGING = "verbose_logging"

    const val DEFAULT_HIDE_MOCK_LOCATION = true
    const val DEFAULT_HIDE_MOCK_SETTINGS = true
    const val DEFAULT_HIDE_MOCK_PACKAGES = true
    const val DEFAULT_HIDE_DEV_OPTIONS = false
    const val DEFAULT_VERBOSE_LOGGING = false

    const val PERMISSION_ACCESS_MOCK_LOCATION = "android.permission.ACCESS_MOCK_LOCATION"
    const val OPSTR_MOCK_LOCATION = "android:mock_location"
    const val OP_CODE_MOCK_LOCATION = 58

    const val SETTING_ALLOW_MOCK_LOCATION = "mock_location"

    val DEV_OPTION_SETTING_KEYS: Set<String> = setOf(
        "development_settings_enabled",
        "adb_enabled",
        "adb_wifi_enabled"
    )

    val MOCK_EXTRA_KEYS: Set<String> = setOf(
        "mockLocation",
        "isMock",
        "mock"
    )

    fun isMockSettingKey(key: String?): Boolean {
        return key != null && key == SETTING_ALLOW_MOCK_LOCATION
    }

    fun isDevOptionSettingKey(key: String?): Boolean {
        return key != null && key in DEV_OPTION_SETTING_KEYS
    }

    fun isMockAppOp(op: Any?): Boolean = when (op) {
        is String -> op == OPSTR_MOCK_LOCATION
        is Int -> op == OP_CODE_MOCK_LOCATION
        else -> false
    }

    fun isMockPermission(permission: String?): Boolean {
        return permission != null && permission == PERMISSION_ACCESS_MOCK_LOCATION
    }

    /**
     * Filters out [PERMISSION_ACCESS_MOCK_LOCATION] from [permissions] and keeps
     * [flags] aligned by index when present. Returns null if no mock permission was found.
     */
    fun filterMockPermission(
        permissions: Array<String>?,
        flags: IntArray?
    ): Pair<Array<String>, IntArray?>? {
        if (permissions == null || permissions.none { isMockPermission(it) }) {
            return null
        }

        val keptPerms = ArrayList<String>(permissions.size)
        val alignFlags = flags != null && flags.size == permissions.size
        val keptFlags = if (alignFlags) ArrayList<Int>(permissions.size) else null

        for (i in permissions.indices) {
            if (isMockPermission(permissions[i])) continue
            keptPerms.add(permissions[i])
            if (keptFlags != null) {
                keptFlags.add(flags!![i])
            }
        }

        val newFlags = keptFlags?.toIntArray() ?: flags
        return keptPerms.toTypedArray() to newFlags
    }
}
