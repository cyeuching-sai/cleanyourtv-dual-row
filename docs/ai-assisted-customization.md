[繁體中文](./ai-assisted-customization.zh-TW.md) · **English** · [Launcher overview](../README.md)

# AI-assisted Android TV launcher customization

This workflow builds and installs a custom CleanYourTV APK on a TV you own, preserves access to the factory launcher, and verifies how the result works on the device. Use a computer with JDK 17, Android SDK API 34, and ADB (Android Debug Bridge). You need access to the TV to approve the connection.

First try the [installation and restore workflow](./install-and-restore.md), then use the [build guide](./build.md) to set up a development environment.

## From the upstream launcher to on-device testing

| Stage | What to do | How to check it |
| --- | --- | --- |
| 1. Inspect the device and source | Give the assistant your TV model, Android version, and requested changes. Review the upstream license, documentation, and install scripts. Check local tool versions. | Identify the target TV and the planned install actions. Record the factory launcher and relevant settings. |
| 2. Test the upstream build | Enable debugging and approve the connection on the TV. Verify the device model through ADB, then install and launch the upstream version. | Verify that the original app opens and that you can select apps with the remote. Record how to return to the factory launcher. |
| 3. Make changes in a separate branch | Start with one change you can test, such as app labels, focus order, or a new launcher setting. | Build an APK using the Gradle Wrapper and review what changed. |
| 4. Install and verify | Use an in-place update when the package name and signing key match. Use ADB screenshots and logs, then check the same behavior with the physical remote. | Exercise the directional keys, OK, Back, and Home. Restart the TV to verify settings that should persist, such as app order and visibility. |
| 5. Accept and wrap up | Save the source, APK, version, and restore steps. Turn off USB debugging after testing with the physical remote. | Verify that you can return to the factory launcher and identify the version and signing key needed for a future update. |

On the Philips TV, the example web app originally used screen coordinates to pick the next item. This caused unexpected vertical focus jumps on the playback page. The fix defined an explicit order for the playback controls, video tools, description and comments, video details, and episodes. Reproduce issues on the TV and check the visible result before changing the code.

## Starter prompt for a coding assistant

> I want to install a customized CleanYourTV launcher on my own Android TV. The model is [model] and the Android version is [version]. Read the project documentation, licenses, and install scripts first. Check JDK, Android SDK, and ADB. Verify the target TV, record the factory settings, and test that the upstream app opens. Use a separate branch to implement [requested changes]. Preserve the factory launcher and existing data. Do not root, flash, reset, disable, or uninstall system apps. Ask me when the TV needs authorization. After installation, test the requested features, save the APK and restore instructions, and wait for my physical-remote acceptance before turning off USB debugging.

If the custom launcher uses the Home Key accessibility service, disable that service in the TV's accessibility settings and press Home to verify that the factory launcher returns. Use sanitized screenshots in public documentation. Keep device IP addresses, backups, sign-in details, and signing keys local.
