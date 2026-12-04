[繁體中文](./README.zh-TW.md) · **English**

# CleanYourTV Dual Row

A remote-friendly Android TV launcher based on [Gathin23/CleanYourTV](https://github.com/Gathin23/cleanyourtv). Put your frequently used apps on a row of large cards and keep the rest in a second row. Arrange both rows using the TV remote.

![CleanYourTV on a Philips Android TV, with three large app cards above a second row and an animated mountain background](./docs/images/launcher-home.png)

*Captured on a Philips 50PUH8507.*

[Download signed APKs](https://github.com/cyeuching-sai/cleanyourtv-dual-row/releases/latest)

## Start here

| I want to… | Where to start |
| --- | --- |
| Try the launcher on my TV | [Install, try, and restore the factory launcher](./docs/install-and-restore.md) |
| Build or change the launcher | [Build from source](./docs/build.md) |
| Customize with a coding assistant | [AI-assisted customization guide](./docs/ai-assisted-customization.md) |
| Try the separate web app | [Optional web app guide](./docs/web-app.md) |

## Features

- **Two rows with app names.** Use the directional keys to move between cards and wrap around either end of a row.
- **Arrange apps with the remote.** Reorder cards, move apps between rows, and hide or restore cards. A lower-row app can be moved directly to the first position. Your layout is saved on the TV.
- **Animated wallpaper.** The mist moves independently of app selection.
- **Keep the factory launcher available.** Where supported, the optional Home Key accessibility service routes the Home button to the custom launcher. Turning the service off restores the factory Home behavior.
- **Philips extras.** The tested model has a 24-hour clock, countdown and one-time standby timers, a countdown overlay, and access to the factory Sunrise Alarm.

## Screenshots

| Arrange apps | Schedule standby on Philips |
| --- | --- |
| ![Arrange menu showing options to add, hide and restore apps](./docs/images/launcher-arrange.png) | ![24-hour time picker with hour and minute wheels](./docs/images/philips-timer.png) |

## Tested devices

| Device | Verified features |
| --- | --- |
| Philips 50PUH8507 · Android 11 | Two-row layout, app arrangement, Home navigation, app labels, animated wallpaper, clock, standby timers, and the optional web app |
| realme AI PONT · Android 11 | Two-row layout, Home navigation, focus recovery, app labels, and animated wallpaper |

Philips timer features depend on the TV firmware. The one-time standby timer works within the next three hours and uses the factory timer's one-minute resolution.

## Optional Android TV web app

The `addon/web-app` branch contains a separately installable app that opens a website from a launcher card. It includes widescreen and remote-control adaptations for its example site. [Web app overview](./docs/web-app.md)

## How we customized the TV with AI

The workflow uses a coding assistant to inspect source code, build the launcher, and assist with on-device testing. The TV owner authorizes the connection and checks how the physical remote behaves. [AI-assisted customization guide](./docs/ai-assisted-customization.md)

## Project layout

| Location | Contents |
| --- | --- |
| `launcher/app/` | Android TV launcher, two-row layout, and device-specific integrations |
| `launcher/gradle/wrapper/` | Gradle Wrapper for building the Android modules |
| `launcher/aigmtv/` | Optional web app module on the `addon/web-app` branch |

## License and credits

Based on [Gathin23/CleanYourTV](https://github.com/Gathin23/cleanyourtv), © 2026 Gathin, under the [MIT License](./LICENSE). See the [third-party notices](./THIRD_PARTY_NOTICES.md) for bundled fonts, icons and attribution.
