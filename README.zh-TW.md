![Alibi Mock Location](images/readme-banner-dark-zh-TW-1280x400.png)

# Alibi Mock Location

> *每一次模擬定位，全都無懈可擊般隱匿。*

[English](README.md) | 繁體中文

**Alibi Mock Location** 是 **Kizaki Works** 開發的純 **Modern Xposed API 101+** LSPosed 模組，專門對勾選的目標 App 隱藏模擬定位痕跡與反偵測訊號，不更動系統框架，也不影響模擬定位 App 本身的運作。

## 姊妹產品 — Kizaki Works 定位防護組合

Alibi Mock Location 與姊妹專案 **[Placebo Location Accuracy](https://github.com/kizaki-R/Placebo-Location-Accuracy)** 分工互補，建議搭配使用：

| 模組 | 分工定位 | LSPosed 作用範圍 |
|---|---|---|
| **[Placebo Location Accuracy](https://github.com/kizaki-R/Placebo-Location-Accuracy)** | 架空 Google 定位精確度（Wi-Fi／基地台／BLE 網路定位），僅保留純 GPS 衛星定位，防止座標被網路定位拉回真實位置。 | `system`、`com.google.android.gms` 等 |
| **Alibi Mock Location** *（本專案）* | 對勾選的目標 App 隱藏模擬定位標記（`Location.isMock`）、系統模擬設定與 AppOps、模擬權限掃描，以及可選的開發者選項隱藏。 | 僅勾選目標 App |

兩者同時啟用即可兼顧「純 GPS 座標不被拉回」與「目標 App 無法偵測模擬定位」。

## 環境需求

- Android 9–17+（API 28–37+，實測支援 Android 16 與 Android 17）
- 已 Root，且安裝支援 **libxposed API 101+** 的 Modern Xposed 框架（實測環境：LSPosed 2.2.1 / API 102）

## 攔截項目與開關說明

App 內每個開關皆獨立運作，透過 `RemotePreferences` 即時同步，切換開關免重開機：

| 開關項目 | 預設 | 實際作用 |
|---|---|---|
| **隱藏模擬定位標記** | 開啟 | 強制 `Location.isMock()` 與 `Location.isFromMockProvider()` 回傳 `false`，攔截 `setMock(true)`／`setIsFromMockProvider(true)`，並移除 `Location.getExtras()` 中的模擬鍵值。 |
| **隱藏系統模擬設定與 AppOps** | 開啟 | 將 `Settings.Secure` 的 `mock_location` 偽裝為 `0`／`"0"`，將 `AppOpsManager` 對 `android:mock_location`（及舊版 op `58`）的檢查回傳 `MODE_ERRORED`，並清空僅查模擬定位的 `getPackagesForOps`。 |
| **隱藏模擬權限套件掃描** | 開啟 | 從 `PackageManager` 的 `getPackageInfo`／`getInstalledPackages` 移除 `android.permission.ACCESS_MOCK_LOCATION`（同步對齊 `requestedPermissionsFlags`），並將 `checkPermission` 回傳 `PERMISSION_DENIED`。 |
| **隱藏開發者選項與 ADB** | 關閉 | 可選。對嚴格偵測的 App 將 `Settings.Global` 與 `Settings.Secure` 的 `development_settings_enabled`、`adb_enabled`、`adb_wifi_enabled` 偽裝為 `0`／`"0"`。 |
| **詳細除錯日誌** | 關閉 | 以標籤 `AlibiML` 輸出攔截紀錄，方便透過 `adb logcat` 驗證。 |

## 安裝方式

1. 前往 [Releases 最新版本](https://github.com/kizaki-R/Alibi-Mock-Location/releases/latest) 直接下載已簽章的 APK（`Alibi-Mock-Location-v*.apk`）並安裝（`com.kizakiworks.alibimocklocation`）。
2. 開啟 LSPosed Manager，啟用 **Alibi Mock Location**。
3. **只勾選需要隱藏模擬定位痕跡的目標 App**：
   - **不要**勾選模擬定位 App 本身。
   - **不需要**勾選系統框架（`system`）或 Google Play 服務（`com.google.android.gms`）。
4. 強制停止並重新開啟已勾選的目標 App。
5. 開啟 **Alibi Mock Location**，頂部狀態卡會透過 `XposedService` 動態顯示框架名稱與 API 版本。

## 驗證方式

1. **內建自檢狀態卡**：開啟 App 即可即時檢視：
   - **LSPosed 作用範圍**：顯示目前受保護的目標 App 數量與包名清單。
   - **當前模擬定位 App**：自動偵測具 `ACCESS_MOCK_LOCATION` 權限的模擬定位工具，交叉檢查三大核心開關與是否誤勾模擬器，並支援點擊該列直接開啟系統「開發人員選項」。
   - **系統設定／AppOps／開發者選項**：顯示本機原始系統狀態供對照。
2. **LSPosed 日誌與 ADB Logcat**：在 App 內打開「詳細除錯日誌」，攔截紀錄會同步寫入 LSPosed Manager 日誌與 `adb logcat`（標籤 `AlibiML`）：
   ```bash
   adb logcat -s AlibiML
   ```
3. 驗證完成後關閉「詳細除錯日誌」。

## 從原始碼建置

需要 JDK 17+ 與 Android SDK 36。

```bash
./gradlew testDebugUnitTest assembleDebug
```

產出的 APK 位於 `app/build/outputs/apk/debug/app-debug.apk`。

## 授權條款

本專案採用 [Apache License 2.0](LICENSE) 授權。
依據授權條款第 4(d) 條，任何衍生專案與 Fork 必須保留 [NOTICE](NOTICE) 中的原始設計與架構歸屬聲明。
