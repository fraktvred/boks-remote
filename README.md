<div align="center">

<h1><img src="docs/logo.svg" width="112" alt="Boks Remote icon"><br>Boks Remote</h1>

**Your SOUNDBOKS and Lightboks, from your phone. No account, no cloud.**

An independent Android controller over Bluetooth LE: EQ and room tuning for the speakers, palettes, scenes and a DMX bridge for the light.

[![Release](https://img.shields.io/github/v/release/fraktvred/boks-remote?style=flat-square&color=470ff4)](https://github.com/fraktvred/boks-remote/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/fraktvred/boks-remote/total?style=flat-square&color=8a6cff)](https://github.com/fraktvred/boks-remote/releases)
[![License: GPL v3](https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square)](LICENSE)
[![Android 13+](https://img.shields.io/badge/Android-13%2B-555?style=flat-square&logo=android&logoColor=white)](#-install)
[![Kotlin](https://img.shields.io/badge/kotlin-Jetpack%20Compose-470ff4?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Build](https://img.shields.io/github/actions/workflow/status/fraktvred/boks-remote/android.yml?branch=main&style=flat-square&label=build)](https://github.com/fraktvred/boks-remote/actions/workflows/android.yml)

[**Download**](https://github.com/fraktvred/boks-remote/releases/latest) · [Features](#-features) · [DMX bridge](#%EF%B8%8F-dmx-bridge-lightboks) · [Build](#%EF%B8%8F-build-from-source) · [Measure your speaker](#-help-measure-your-speaker)

</div>

> [!NOTE]
> **Not affiliated with SOUNDBOKS.** Boks Remote is an unofficial community project, not made, endorsed or supported by SOUNDBOKS ApS. "SOUNDBOKS" and "Lightboks" are trademarks of their owner and are used here only to say which devices the app works with. Use it at your own risk.

<table>
<tr>
<td width="20%" align="center"><img src="docs/screenshots/devices.png" alt="Device list with quick settings under a Lightboks and a speaker"><br><sub>Devices</sub></td>
<td width="20%" align="center"><img src="docs/screenshots/custom-eq.png" alt="Speaker screen with volume, sound profiles and a custom six-band EQ"><br><sub>Speaker</sub></td>
<td width="20%" align="center"><img src="docs/screenshots/room-tuning.png" alt="Room tuning wizard"><br><sub>Room tuning</sub></td>
<td width="20%" align="center"><img src="docs/screenshots/lightboks.png" alt="Lightboks screen with brightness in the light's colours, light mode, the scene in use and its palette"><br><sub>Lightboks</sub></td>
<td width="20%" align="center"><img src="docs/screenshots/palette-editor.png" alt="Palette editor with a live preview on the light"><br><sub>Palette editor</sub></td>
</tr>
</table>

## 📦 Install

Boks Remote needs Android 13 or newer and a phone with Bluetooth LE.

1. Download `boks-remote-vX.Y.Z.apk` from the [latest release](https://github.com/fraktvred/boks-remote/releases/latest).
2. Open it on the phone. If Android asks, allow your browser or file manager to install unknown apps.
3. Start Boks Remote and allow **Nearby devices**. It then lists the speakers and lights in range.

Every release is signed with the same key, so a newer APK installs over the old one and keeps your settings. To get updates automatically, add the repository to [Obtainium](https://github.com/ImranR98/Obtainium):

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/fraktvred/boks-remote"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" height="54" alt="Get it on Obtainium"></a>

## ✨ Features

Speakers and the Lightboks each get a screen with the controls their hardware has, and **quick settings** right on the device list: volume and sound profiles for a speaker, brightness, light mode and palette for a Lightboks. **Demo mode** (⋮ on the device list) shows both without the hardware.

### 🔊 SOUNDBOKS speakers

| | Gen 3 / Gen 4 / Go | Mix / Rider (and newer) | Official app |
|---|---|---|---|
| **Room tuning by microphone** | approx. | Mix; others approx. | **–** |
| Volume and mute, battery, active inputs | ✓ | ✓ | ✓ |
| Sound profiles (per-model names, e.g. Bass+ / Outdoor / Indoor) | ✓ | ✓ (RPC) | ✓ |
| Custom 6-band EQ, saved presets | ✓ | ✓ (RPC) | ✓ |
| Team-up solo / host / join, stereo channel | ✓ | ✓ | ✓ |
| Rename, auto power-off | – | ✓ (RPC) | ✓ |
| Owner pincode | firmware ≥ 3 | ✓ | ✓ |
| Power off | ✓ | ✓ | ✓ |
| Firmware updates, registration, anti-theft lock | – | – | ✓ |

<sub>**Bold rows** are only in Boks Remote; the last column compares with the official SOUNDBOKS app. **RPC:** on these models the feature goes through the protobuf command channel of newer firmware. **approx.:** this model's EQ bands haven't been [measured](#-help-measure-your-speaker) yet, so room tuning uses the Mix's. **firmware ≥ 3:** older Gen 3 firmware has no command channel for the pincode, so it has to be entered in the official app.</sub>

- **Custom EQ:** drag six bands (±10 dB), hear it live, and save curves on the phone.
- **Room tuning:** measure a few listening spots with the phone or a USB microphone and get a suggested EQ.

### 💡 Lightboks

| | Boks Remote | Official app |
|---|---|---|
| **DMX bridge (Art-Net / sACN)** | ✓ | **–** |
| **Cycle: rotate through chosen palettes on a timer** | ✓ | **–** |
| **Scenes: brightness, light mode, colours and Cycle in one tap** | ✓ | **–** |
| **Sleep fade to dark, then off** | ✓ | **–** |
| **Palettes from a photo or a colour harmony** | ✓ | **–** |
| Brightness, light mode, colour palettes, held effects | ✓ | ✓ |
| Battery, team-up | ✓ | ✓ |
| Rename | ✓ | ✓ |
| Owner pincode | ✓ | ✓ |
| Power off | ✓ | ✓ |
| Firmware updates, registration, anti-theft lock | – | ✓ |

<sub>**Bold rows** are only in Boks Remote. The [DMX bridge](#%EF%B8%8F-dmx-bridge-lightboks) has its own section below.</sub>

- **Cycle:** rotate the Lightboks through chosen palettes every 30 s to 30 min, in order or shuffled, with the screen off too. Pause, Skip, or tap a palette to jump to it.
- **Palette editor:** sliders, colour codes and recent colours, with a live preview on the light.
- **Colour harmonies:** build all four colours from one: Analogous, Complement, Split, Triadic, Square or Mono.
- **Palette from a photo:** its most vivid colours become the palette.
- **Scenes:** brightness, light mode, palette and Cycle back with one tap. The scene in use saves your changes by itself.
- **Sleep fade:** dim to dark over 15, 30 or 60 minutes, then switch off.
- **Effects pad:** hold an effect or slide up to lock it. **Drop** blacks out while held and strobes on release.
- **Notification remote:** volume and mute for the open speaker, brightness and Cycle for the light, from the shade or the lock screen.
- **Quick Settings tile** for Cycle, and a Stop action in the notification while anything runs with the screen off.

Firmware updates, registration and anti-theft lock need SOUNDBOKS's servers, so they stay in the official app. Saved EQs stay on the phone rather than syncing to a SOUNDBOKS account.

## 📏 Help measure your speaker

Room tuning is most accurate on models whose six EQ bands have been measured, and so far that's only the Mix. If you own another SOUNDBOKS, [here's how to measure yours](docs/MEASURING.md) in about 4 minutes.

## 🎛️ DMX bridge (Lightboks)

Open the Lightboks and use **DMX bridge**: the phone receives one Art-Net or sACN universe over Wi-Fi or its hotspot and drives the light over Bluetooth. It runs with the screen off, answers ArtPoll and reconnects by itself. The channel map and setup are in [docs/DMX.md](docs/DMX.md).

## 🛠️ Build from source

Needs JDK 17 and the Android SDK. Point Gradle at the SDK with `ANDROID_HOME`, or with a `local.properties` file containing `sdk.dir=/path/to/Android/sdk`.

```sh
./gradlew testReleaseUnitTest assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

A local release build is signed with the debug key, so it can be sideloaded as-is but won't install over a published release without uninstalling first. How releases are tagged and signed is described in [docs/RELEASING.md](docs/RELEASING.md).

## 🔒 Privacy

Boks Remote has no account, analytics or cloud connection. Owner pincodes, palettes, scenes and EQs stay on the phone and are excluded from Android backups.

| Permission | Used for |
| --- | --- |
| Nearby devices (Bluetooth scan and connect) | Finding and controlling speakers. The scan is declared as not used for location, so no location permission is asked for. |
| Microphone | Room tuning only, while a measurement runs. |
| Notifications | The remote notification while a device is open, and its Stop action while the DMX bridge, Cycle or Sleep fade runs. Asked for once, the first time a device is opened. |
| Network, Wi-Fi multicast, foreground service, wake lock | Receiving Art-Net/sACN for the DMX bridge, and keeping it, Cycle and Sleep fade running with the screen off. |

## 🧪 Status

Tested on hardware with a SOUNDBOKS Mix (firmware 1.1.1) and a Lightboks (firmware 1.1.1). Not every model and firmware has been tried, so if something doesn't respond, run `adb logcat -s SpeakerController GattConnection` and open an issue with the log and your speaker model and firmware.

## 🐞 Known issues

- **Lightboks keeps the previous palette:** now and then, a palette you pick doesn't show on the Lightboks, which stays on the one before even though the app shows the new one. Switching the light mode (Chill, Dance, Rave or Uplight) makes it show the palette you picked.

## 📄 Licence

[GPL-3.0](LICENSE).

<div align="center"><sub>Made for our own nights by <a href="https://fraktvred.com">Fraktvred</a>.</sub></div>
