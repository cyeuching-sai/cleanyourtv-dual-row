[繁體中文](./install-and-restore.zh-TW.md) · **English** · [Launcher overview](../README.md)

# Install, try, and restore the factory launcher

To try the launcher, download its APK from GitHub Releases. You need a computer with ADB from Android SDK Platform-Tools and access to the TV remote. Check the tested devices on the project homepage. You can open CleanYourTV as an ordinary app before choosing whether to route the Home button to it. [Download Platform-Tools](https://developer.android.com/tools/releases/platform-tools)

The release uses the package ID `io.github.cyeuching_sai.cleanyourtv.dualrow`. The upstream app and earlier local test builds can remain installed and store their settings separately.

## First install

1. Download the launcher APK from Releases. If the release includes a SHA-256 checksum, check the downloaded file against it.
2. Open Developer options on the TV. Put the TV and computer on the same local network. Use the network debugging option your TV provides. Some models offer **Wireless debugging** with a pairing code. Others expose a network connection after **USB debugging** is enabled.
3. Open a terminal and check that `adb version` works. Replace the address, port and APK name below with your values. For a pairing-code setup, run `adb pair TV_IP:PAIR_PORT` first, enter the code shown on the TV, then use the TV's connection port with `adb connect`. Pairing and connection may use different ports. [ADB connection guide](https://developer.android.com/tools/adb)

   ```text
   adb connect TV_IP:PORT
   adb devices -l
   adb -s TV_IP:PORT shell getprop ro.product.model
   adb -s TV_IP:PORT install "CleanYourTV-Dual-Row.apk"
   ```

   Approve debugging on the TV. Before installing, verify that the device status is `device` and the model matches your TV. A successful install reports `Success`.

4. Open **CleanYourTV** from the TV's apps list. Use the directional keys to move between rows and OK to launch an app.
5. If you want the physical Home button to open CleanYourTV, enable the **Home Key** accessibility service on a supported TV and test Home. The location and wording of the TV's accessibility settings vary by model.

## Quick acceptance check

| Try | Expected result |
| --- | --- |
| Move focus | Left, right, wraparound and vertical navigation keep the focus outline visible. |
| Arrange the lower row | Select a lower-row app that is farther back, then move it directly to the first position. |
| Hide and restore | Hide a card, confirm the change, then use the restore option to show it again. |
| Return Home | Open an app and press the physical Home button. You should return to the launcher you chose. |
| Keep your layout | At a convenient time, restart the TV and verify that app order and visibility persisted. |

After acceptance, turn off USB debugging on the TV. Daily use can continue with it off.

## Update or restore

- **Update**: An APK with the same package name and signing key can be installed over the current one with `adb -s TV_IP:PORT install -r "CleanYourTV-Dual-Row.apk"`, retaining app data. Public and locally built APKs may use different signing keys.
- **Restore factory Home**: If the Home Key service routes Home to CleanYourTV, turn that service off and press Home. Keeping CleanYourTV installed also keeps its saved layout.
- **Remove the launcher**: After verifying that the factory launcher is back, uninstall CleanYourTV from the system apps menu. Uninstalling removes its local settings.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| `unauthorized` | Approve debugging on the TV and run `adb devices -l` again. |
| Pairing works but ADB cannot connect | Check the current IP and connection port on the TV, then run `adb connect` again. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The signing keys may differ. Keep the existing installation and find an APK signed with the matching key. |
| The app opens but Home still goes to the factory launcher | Check the Home Key service on a supported TV. You can still open CleanYourTV from the apps list. |
| Philips timers are missing | The timer integration is specific to the verified Philips model and firmware. Other TVs can use the launcher features. |

For development, see [Build from source](./build.md) or the [AI-assisted customization guide](./ai-assisted-customization.md).
