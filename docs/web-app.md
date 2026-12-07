[繁體中文](./web-app.zh-TW.md) · **English** · [Launcher overview](../README.md)

# Android TV Web App

**Source branch** `addon/web-app`
**Module** `launcher/aigmtv/`

An optional, separately installable app that opens a website from a card on CleanYourTV Dual Row. The current implementation uses AIGM as its example site and adapts the website inside Android WebView.

```mermaid
flowchart LR
    A["Launcher card"] --> B["Browse with arrow keys"]
    B -->|"OK"| C["Playback page"]
    C -->|"Left or right"| D["Skip 10 seconds"]
    C -->|"Hold OK"| E["Toggle cursor mode"]
```

## TV remote controls

| Key | What it does |
| --- | --- |
| Direction keys | Move between cards or between playback-page sections |
| Left / Right while watching | Skip backward or forward by 10 seconds on a supported player |
| OK while watching | Play or pause a supported player |
| Down in full-screen | Return to the playback controls | Switch between directional navigation and cursor mode |
| Back | Leave full-screen or go back to the previous page |

The playback controls show the title and episode and offer Previous and Next where available. Going back to the catalog restores the selected card and its scroll position. and adapts menus and focus to a TV remote. Site layout and playback behavior depend on the example website and its player. The web app has been tested on the Philips 50PUH8507 with Android 11.

## Try it on your TV

The optional branch produces a separate APK. Get the signed APK from [Releases](https://github.com/cyeuching-sai/cleanyourtv-dual-row/releases/tag/web-app-v1.1.0) or build it from the branch. Follow the [TV installation guide](./install-and-restore.md), using the web app filename in the install command. Open it from the TV's apps list or use its lower-row card in CleanYourTV. If you hid the card, use the launcher’s restore option.

Check three things on the TV: choose a title with the directional keys, press Back from the playback page, and try skipping on a working player. If an issue only occurs with one episode or player, report the page, selected player, key pressed, and observed result.
