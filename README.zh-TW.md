**繁體中文** · [English](./README.md)

# CleanYourTV 雙列桌面

基於 [Gathin23/CleanYourTV](https://github.com/Gathin23/cleanyourtv) 的 Android TV 客製桌面。上排用大卡顯示常用 App，下排放其他 App。兩排都能用電視遙控器編排。

![飛利浦電視上的 CleanYourTV，上方三張大卡、下方第二排 App 與山景背景](./docs/images/launcher-home.png)

*畫面擷取自 Philips 50PUH8507。*

[下載正式簽章 APK](https://github.com/cyeuching-sai/cleanyourtv-dual-row/releases/latest)

## 從這裡開始

| 我想要 | 先看這裡 |
| --- | --- |
| 在電視上試用桌面 | [安裝、試用與切回原廠桌面](./docs/install-and-restore.zh-TW.md) |
| 自己建置或修改桌面 | [從原始碼建置](./docs/build.zh-TW.md) |
| 用程式助理協助客製 | [AI 輔助客製化操作指南](./docs/ai-assisted-customization.zh-TW.md) |
| 體驗獨立的網頁 App | [附加網頁 App 指南](./docs/web-app.zh-TW.md) |

## 功能

- **雙列 App 卡片。** 卡片下方顯示 App 名稱。用方向鍵移動，兩排都可首尾循環。
- **用遙控器編排。** 可排序、跨排移動、隱藏或恢復卡片，也能把下排 App 一鍵移到第一個。設定會儲存在電視上。
- **動態桌布。** 雲霧動畫會獨立播放，切換卡片焦點時背景不會跟著變色。
- **保留原廠桌面。** 支援的裝置可以啟用「主畫面鍵」無障礙服務，把 Home 鍵導向客製桌面。關閉服務即可恢復原廠 Home 行為。
- **飛利浦加值功能。** 已測機型提供 24 小時時鐘、倒數待機、單次指定時間待機、倒數浮層和原廠日出喚醒鬧鐘入口。

## 實機畫面

| 編排 App | 飛利浦指定時間待機 |
| --- | --- |
| ![編排選單可新增 App、隱藏卡片或恢復顯示](./docs/images/launcher-arrange.png) | ![使用雙欄滾輪選擇 24 小時制的時、分](./docs/images/philips-timer.png) |

## 實機驗證

| 電視 | 已驗證功能 |
| --- | --- |
| Philips 50PUH8507 · Android 11 | 雙列桌面、App 編排、Home 返回、App 名稱、動態桌布、時鐘、待機計時及附加網頁 App |
| realme AI PONT · Android 11 | 雙列桌面、Home 返回、焦點復原、App 名稱與動態桌布 |

飛利浦的計時功能取決於電視韌體。單次指定時間待機可設在接下來三小時內，沿用原廠以整分鐘計時的機制。

## 附加功能：Android TV 網頁 App

`addon/web-app` 分支提供可獨立安裝的網頁 App。點選桌面卡片即可開啟網站，範例包含橫向排版和遙控器操作調整。 [網頁 App 介紹](./docs/web-app.zh-TW.md)

## 如何用 AI 協助客製電視桌面

由程式助理檢查原始碼、建置桌面並協助實機測試。電視使用者負責授權連線，並用實體遙控器確認操作。 [AI 輔助客製化操作指南](./docs/ai-assisted-customization.zh-TW.md)

## 專案架構

| 位置 | 內容 |
| --- | --- |
| `launcher/app/` | Android TV 桌面、雙列介面與機型整合 |
| `launcher/gradle/wrapper/` | 建置 Android 模組使用的 Gradle Wrapper |
| `launcher/aigmtv/` | `addon/web-app` 分支的獨立網頁 App 模組 |

## 授權與致謝

本專案基於 [Gathin23/CleanYourTV](https://github.com/Gathin23/cleanyourtv)，© 2026 Gathin，沿用 [MIT 授權](./LICENSE)。字型、圖示及署名請見[第三方授權](./THIRD_PARTY_NOTICES.md)。
