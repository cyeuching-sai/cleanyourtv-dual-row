**繁體中文** · [English](./build.md) · [回專案首頁](../README.zh-TW.md)

# 從原始碼建置

安裝 JDK 17、Android SDK Platform 34、Build Tools 34.0.0 及 Platform-Tools。用 `java -version` 確認 JDK，並讓 Gradle 能找到 Android SDK。第一次建置需要下載 Gradle 和 Android 相依套件。在 Windows 建議把原始碼放在簡短的英文路徑。

以下指令以規劃中的公開目錄為準，在專案的 `launcher/` 資料夾執行。現有本機工作區的對應位置為 `custom/launcher/`。 [Android 命令列建置文件](https://developer.android.com/build/building-cmdline)

| 模組 | Windows PowerShell | macOS／Linux |
| --- | --- | --- |
| 雙列桌面 | `.\gradlew.bat :app:assembleDebug` | `./gradlew :app:assembleDebug` |
| 附加網頁 App，在 `addon/web-app` 分支 | `.\gradlew.bat :aigmtv:assembleDebug` | `./gradlew :aigmtv:assembleDebug` |

桌面 APK 位於 `app/build/outputs/apk/debug/app-debug.apk`。網頁 App 位於 `aigmtv/build/outputs/apk/debug/aigmtv-debug.apk`。測試安裝步驟請見[電視安裝指南](./install-and-restore.zh-TW.md)。

## 手動或請 AI 修改

| 想改的項目 | 從這裡查 |
| --- | --- |
| 雙列卡片與編排 | `launcher/app/src/main/java/com/gathin/tvhome/TwoRowHome.java` |
| 按 Home 回客製桌面 | 同一目錄的 `MainActivity.java` 和 `HomeKeyService.java` |
| 飛利浦待機倒數 | 同一目錄的 `PhilipsTimers.java` 和 `StandbyCountdownOverlay.java` |
| 網頁 App 的焦點和播放控制 | 附加分支的 `launcher/aigmtv/src/main/java/tw/local/aigmtv/MainActivity.java` |

建議先建置一次原始版本，確認可啟動，再用獨立分支修改。安裝測試版前，確認它和電視上現有版本的套件名稱與簽章是否相容。公開版本應使用固定的發布簽章，測試 APK 則在自己的電視上驗收。 [AI 輔助操作指南](./ai-assisted-customization.zh-TW.md)
