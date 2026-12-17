<h1 align="center">
  <img src="website/assets/icon.webp" alt="" width="128" height="128"><br>
  Little Bloom
</h1>
<p align="center"><strong>An offline journal for parents of newborns with laryngomalacia.</strong></p>
<p align="center">
  <a href="https://github.com/smellouk/LittleBloom/releases"><img src="https://img.shields.io/github/v/release/smellouk/LittleBloom" alt="Release status"></a>
  <a href="https://github.com/smellouk/LittleBloom/releases"><img src="https://img.shields.io/github/downloads/smellouk/LittleBloom/total" alt="Release downloads"></a>
  <a href="https://github.com/smellouk/LittleBloom/stargazers"><img src="https://img.shields.io/github/stars/smellouk/LittleBloom" alt="GitHub stars"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-784978" alt="Apache 2.0 license"></a>
  <a href="https://github.com/smellouk/LittleBloom/actions/workflows/ci.yml"><img src="https://github.com/smellouk/LittleBloom/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI status"></a>
</p>

<p align="center">
  <a href="https://github.com/smellouk/LittleBloom/releases"><img src="docs/badges/get_github.png" width="31%" alt="Little Bloom on GitHub Releases"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%257B%2522id%2522%253A%2522io.github.smellouk.littlebloom%2522%252C%2522url%2522%253A%2522https%253A%252F%252Fgithub.com%252Fsmellouk%252FLittleBloom%2522%252C%2522author%2522%253A%2522smellouk%2522%252C%2522name%2522%253A%2522Little%2520Bloom%2522%257D"><img src="docs/badges/get_obtainium.png" width="31%" alt="Add Little Bloom to Obtainium"></a>
  <a href="https://smellouk.github.io/LittleBloom/#iphone"><img src="docs/badges/get_altstore.png" width="31%" alt="Download Little Bloom on AltStore Classic"></a>
</p>
<p align="center">Download the signed Android APK from GitHub Releases or follow updates in Obtainium. iPhone testers can add the Little Bloom source in AltStore Classic.</p>

<h3 align="center">Signing certificate fingerprints</h3>

Little Bloom’s Android release signing certificate has these public fingerprints.

```text
SHA-256  AA:C1:74:D1:CC:3C:AE:E5:00:7E:BA:52:F2:C3:EE:61:14:CB:B3:1B:58:86:09:BD:64:49:C5:C9:B8:C9:BE:AD
SHA-1    F8:F5:86:4D:0C:02:8F:DE:B6:83:EA:13:22:2D:B0:05:5D:C4:C1:13
```

To verify a downloaded APK, run this command from the Android SDK Build Tools.

```sh
apksigner verify --print-certs LittleBloom.apk
```

Replace `LittleBloom.apk` with the downloaded filename. Compare the signer’s SHA-256 certificate digest with the published fingerprint.

<p align="center">Android &amp; iOS · Offline baby journal · English, Deutsch, Français, العربية</p>
<p align="center"><a href="https://smellouk.github.io/LittleBloom/">Website</a> · <a href="#get-little-bloom">Get Little Bloom</a> · <a href="#inside-the-app">Screenshots</a> · <a href="CHANGELOG.md">Changelog</a> · <a href="LICENSE">Apache 2.0</a></p>

When your baby has **laryngomalacia**, it can be hard to recall the details of a feed or a sound you heard days before an appointment. Little Bloom helps you save observations as they happen, find resources from children’s hospitals, and bring your notes to your care team. It’s free, open source, and works without an account.

## Inside the app

<p align="center">
  <img src="website/assets/home.webp" width="38%" alt="Home in the Otter Tide light theme with the baby's daily overview">
  <img src="website/assets/feeding.webp" width="38%" alt="Active feeding in dark mode with elapsed time and side-switch controls">
</p>
<p align="center">
  <img src="website/assets/widget.webp" width="42%" alt="iPhone widget with today's feeds, diapers, sleep and last feed above Left, Right and Sleep buttons">
  <img src="website/assets/notification.webp" width="36%" alt="Android notification with a running feeding timer and buttons to switch sides, pause and stop">
</p>

| When you want to… | What you can do |
| --- | --- |
| Remember the last feed | Time each side, pause and resume, or look up a past feed. Set a reminder for a fixed time or an interval. |
| Start a timer without opening the app | Add the Home Screen widget on Android or iPhone and tap Left, Right or Sleep. Switch sides, pause or stop from the widget, the notification or the iPhone Lock Screen. |
| See how the day went | Review sleep, wet and dirty diapers, and growth measurements for each baby. Each profile remembers its own theme. |
| Prepare for an appointment | Save observations with photos, audio or video. Export a PDF or CSV to share with your care team. |
| Learn about laryngomalacia | Browse clinic resources and family experiences with source-language labels. |

> Little Bloom cannot monitor breathing, detect an emergency, or replace medical care. If your baby has serious difficulty breathing, pauses in breathing, or blue or grey lips or skin, call local emergency services immediately (112 in the EU). [Full disclaimer](docs/legal/en/disclaimer.md)

## Get Little Bloom

- **Android 8 or later.** Download the signed APK from the [latest GitHub release](https://github.com/smellouk/LittleBloom/releases/latest).
- **iPhone.** Install AltStore Classic, then open the [iPhone download page](https://smellouk.github.io/LittleBloom/#get) or add the [source URL](https://smellouk.github.io/LittleBloom/altstore.json) in Browse → Sources. Requires iOS 17 or later. The first IPA is awaiting a physical-device test. Free Apple Accounts need a refresh with AltServer every seven days. [Build from source](iosApp/README.md)

## Privacy and backups

Care records are encrypted on your device. The GitHub Android edition has no internet permission or crash reporting. The Play and iOS variants support optional crash reporting, off by default. You choose where to save encrypted backups and who receives an export. PDF and CSV exports are unencrypted. [Privacy notice](docs/legal/en/privacy.md) · [Security model](docs/SECURITY_MODEL.md)

## Build from source

With JDK 21, the Android SDK and a connected device or emulator, run the following from the repository root.

```sh
./gradlew :androidApp:installFossDebug
```

The app shares its Kotlin and Compose Multiplatform UI across Android and iOS. [Contributor setup](CONTRIBUTING.md) · [Architecture](docs/ARCHITECTURE.md) · [Design system](docs/design/DESIGN_SYSTEM.md) · [Testing](docs/TESTING.md)

## Project links

[Roadmap](docs/ROADMAP.md) · [Release guide](docs/RELEASING.md) · [Report a security issue privately](SECURITY.md) · [Terms](docs/legal/en/terms.md)

[Apache License 2.0](LICENSE) © 2026 smellouk and contributors.
