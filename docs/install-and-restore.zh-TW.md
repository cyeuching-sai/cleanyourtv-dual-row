**繁體中文** · [English](./install-and-restore.md) · [回專案首頁](../README.zh-TW.md)

# 安裝、試用與切回原廠桌面

只想體驗的人，從 GitHub Releases 下載桌面 APK 即可，開發用的 JDK 和 Android SDK 可略過。首次安裝需要一台電腦、Android SDK Platform-Tools 內的 ADB，以及能在電視端操作的遙控器。請先查專案首頁的實測機型。你也可以先把 CleanYourTV 當一般 App 開啟，確認喜歡再設定 Home 鍵。 [下載 Platform-Tools](https://developer.android.com/tools/releases/platform-tools)

正式發布版使用獨立套件識別 `io.github.cyeuching_sai.cleanyourtv.dualrow`。上游版或先前的本機測試版可另外保留，各版本的本機設定各自儲存。

## 第一次安裝

1. 從專案的 Releases 下載桌面 APK。若有 SHA-256 資訊，核對下載檔與版本頁的值。
2. 打開電視的開發人員選項。電腦與電視放在同一個區域網路。依電視提供的選項啟用 ADB 網路連線。有的機型提供「無線偵錯」與配對碼，有的機型在開啟 USB 偵錯後才提供區網連線。
3. 在電腦開啟終端機並確認 `adb version` 能執行。以下指令中的位址、連接埠和 APK 檔名要換成你的實際值。使用配對碼的電視，先執行 `adb pair TV_IP:PAIR_PORT`，輸入電視上的配對碼，再用連線頁顯示的連接埠執行 `adb connect`。配對和連線的連接埠可能不同。 [ADB 連線說明](https://developer.android.com/tools/adb)

   ```text
   adb connect TV_IP:PORT
   adb devices -l
   adb -s TV_IP:PORT shell getprop ro.product.model
   adb -s TV_IP:PORT install "CleanYourTV-Dual-Row.apk"
   ```

   在電視上確認授權。安裝前確認裝置狀態為 `device`，而且列出的型號是你的電視。安裝成功時 ADB 會顯示 `Success`。

4. 回到電視的 App 清單，開啟 **CleanYourTV**。用方向鍵切換兩排和確認開啟任一 App。
5. 若希望實體 Home 鍵回到客製桌面，在支援的電視進入「設定 → 無障礙設定」，啟用 **主畫面鍵**，然後按 Home 驗證。實際選單名稱會隨機型變動。

## 一分鐘操作驗收

| 想試什麼 | 怎麼確認 |
| --- | --- |
| 遙控器選片 | 左右切換、首尾循環與上下換列，焦點框應始終可見。 |
| 調整下排 | 開啟「編排」，選下排非第一個 App，再選「移到下排第一個」。 |
| 隱藏與恢復 | 在「編排」試隱藏一張卡片並確認，再用「恢復顯示」找回。 |
| Home 返回 | 開啟任一 App，按實體 Home，確認回到你選擇使用的桌面。 |
| 設定保存 | 要確認保存時，安排方便的時段重開電視，核對排序和隱藏設定。 |

完成驗收後，可在電視關閉 USB 偵錯。日常使用可以維持關閉。

## 更新與回復

- **更新**：同套件名稱、同簽章的 APK 可用 `adb -s TV_IP:PORT install -r "CleanYourTV-Dual-Row.apk"` 覆蓋，以保留 App 資料。發布版本與自行建置版本可能用不同金鑰。
- **切回原廠桌面**：如果是透過「主畫面鍵」服務導向客製桌面，關閉該服務，再按實體 Home。讓 CleanYourTV 留在電視上，可保留原本的編排。
- **完全移除**：確認已回到原廠桌面，再從系統 App 清單解除安裝 CleanYourTV。解除安裝會移除桌面的本機設定。

## 常見卡關

| 畫面或錯誤 | 處理方式 |
| --- | --- |
| `unauthorized` | 看電視是否正在等待「允許 USB 偵錯」，按允許後再執行 `adb devices -l`。 |
| 配對成功但 ADB 找不到裝置 | 核對電視目前的 IP 和連線連接埠，重新執行 `adb connect`。 |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | 新舊 APK 的簽章可能不同。先保留原有安裝，改用與裝置上版本同簽章的 APK。 |
| App 可開，但 Home 仍回原廠 | 若機型支援，確認「主畫面鍵」服務已啟用。也可以繼續從 App 清單開啟客製桌面。 |
| 飛利浦計時功能找不到 | 計時入口限定已驗證的飛利浦機型與韌體。其他機型可使用桌面核心功能。 |

想自己修改時，接著看[建置說明](./build.zh-TW.md)或[AI 輔助客製化指南](./ai-assisted-customization.zh-TW.md)。
