[繁體中文](./build.zh-TW.md) · **English** · [Launcher overview](../README.md)

# Build from source

Install JDK 17, Android SDK Platform 34, Build Tools 34.0.0, and Platform-Tools. Check `java -version` and make sure Gradle can find your Android SDK. The first build downloads Gradle and Android dependencies. On Windows, a short ASCII-only checkout path is recommended.

Run these commands from `launcher/` in the proposed public layout. In the existing local workspace, the corresponding directory is `custom/launcher/`. [Android command-line build guide](https://developer.android.com/build/building-cmdline)

| Module | Windows PowerShell | macOS / Linux |
| --- | --- | --- |
| Two-row launcher | `.\gradlew.bat :app:assembleDebug` | `./gradlew :app:assembleDebug` |
| Optional web app on `addon/web-app` | `.\gradlew.bat :aigmtv:assembleDebug` | `./gradlew :aigmtv:assembleDebug` |

The launcher APK is at `app/build/outputs/apk/debug/app-debug.apk`. The web app APK is at `aigmtv/build/outputs/apk/debug/aigmtv-debug.apk`. See the [TV installation guide](./install-and-restore.md) to install a test build.

## Where to make changes

| Change | Starting point |
| --- | --- |
| Two-row cards and arrangement | `launcher/app/src/main/java/com/gathin/tvhome/TwoRowHome.java` |
| Home button routing | `MainActivity.java` and `HomeKeyService.java` in the same directory |
| Philips standby timers | `PhilipsTimers.java` and `StandbyCountdownOverlay.java` in the same directory |
| Web app focus and playback controls | `launcher/aigmtv/src/main/java/tw/local/aigmtv/MainActivity.java` on the optional branch |

Build and launch the current version first, then make changes in a separate branch. Before installing a test APK over an existing app, check the package name and signing key. Use a consistent signing key for public releases and validate development builds on your own TV. [AI-assisted customization guide](./ai-assisted-customization.md)
