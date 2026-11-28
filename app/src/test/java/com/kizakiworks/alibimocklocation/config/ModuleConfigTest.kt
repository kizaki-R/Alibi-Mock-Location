package com.kizakiworks.alibimocklocation.config

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleConfigTest {

    @Test
    fun mockSettingKeyIsMatchedStrictly() {
        assertTrue(ModuleConfig.isMockSettingKey("mock_location"))
        assertFalse(ModuleConfig.isMockSettingKey("development_settings_enabled"))
        assertFalse(ModuleConfig.isMockSettingKey(""))
        assertFalse(ModuleConfig.isMockSettingKey(null))
    }

    @Test
    fun devOptionSettingKeysAreMatched() {
        assertTrue(ModuleConfig.isDevOptionSettingKey("development_settings_enabled"))
        assertTrue(ModuleConfig.isDevOptionSettingKey("adb_enabled"))
        assertTrue(ModuleConfig.isDevOptionSettingKey("adb_wifi_enabled"))
        assertFalse(ModuleConfig.isDevOptionSettingKey("mock_location"))
        assertFalse(ModuleConfig.isDevOptionSettingKey(null))
    }

    @Test
    fun mockAppOpMatchesStringAndLegacyCode() {
        assertTrue(ModuleConfig.isMockAppOp("android:mock_location"))
        assertTrue(ModuleConfig.isMockAppOp(58))
        assertFalse(ModuleConfig.isMockAppOp("android:fine_location"))
        assertFalse(ModuleConfig.isMockAppOp(1))
        assertFalse(ModuleConfig.isMockAppOp(null))
    }

    @Test
    fun filterMockPermissionStripsEntryAndKeepsFlagsAligned() {
        val perms = arrayOf(
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_MOCK_LOCATION",
            "android.permission.INTERNET"
        )
        val flags = intArrayOf(10, 20, 30)

        val result = ModuleConfig.filterMockPermission(perms, flags)
        assertNotNull(result)
        assertArrayEquals(
            arrayOf(
                "android.permission.ACCESS_FINE_LOCATION",
                "android.permission.INTERNET"
            ),
            result!!.first
        )
        assertArrayEquals(intArrayOf(10, 30), result.second)
    }

    @Test
    fun filterMockPermissionReturnsNullWhenAbsent() {
        val perms = arrayOf("android.permission.ACCESS_FINE_LOCATION")
        val flags = intArrayOf(10)
        assertNull(ModuleConfig.filterMockPermission(perms, flags))
        assertNull(ModuleConfig.filterMockPermission(null, null))
    }

    @Test
    fun defaultsProtectMockTracesWithoutEnablingOptionalDevHideOrVerboseLog() {
        assertTrue(ModuleConfig.DEFAULT_HIDE_MOCK_LOCATION)
        assertTrue(ModuleConfig.DEFAULT_HIDE_MOCK_SETTINGS)
        assertTrue(ModuleConfig.DEFAULT_HIDE_MOCK_PACKAGES)
        assertFalse(ModuleConfig.DEFAULT_HIDE_DEV_OPTIONS)
        assertFalse(ModuleConfig.DEFAULT_VERBOSE_LOGGING)
    }
}
