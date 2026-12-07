<h1 align="center">
  <img src="website/assets/icon.webp" alt="" width="128" height="128"><br>
  Little Bloom
</h1>
<p align="center"><strong>An offline journal for parents of newborns with laryngomalacia.</strong></p>
<p align="center">Android &amp; iOS · Offline baby journal · English, Deutsch, Français, العربية</p>
<p align="center"><a href="https://smellouk.github.io/LittleBloom/">Website</a> · <a href="#get-little-bloom">Get Little Bloom</a> · <a href="#inside-the-app">Screenshots</a> · <a href="CHANGELOG.md">Changelog</a> · <a href="LICENSE">Apache 2.0</a></p>

When your baby has **laryngomalacia**, it can be hard to recall the details of a feed or a sound you heard days before an appointment. Little Bloom helps you save observations as they happen, find resources from children’s hospitals, and bring your notes to your care team. It’s free, open source, and works without an account.

## Inside the app

<p align="center">
  <img src="website/assets/home.webp" width="38%" alt="Home in the Otter Tide light theme with the baby's daily overview">
  <img src="website/assets/feeding.webp" width="38%" alt="Active feeding in dark mode with elapsed time and side-switch controls">
</p>

| When you want to… | What you can do |
| --- | --- |
| Remember the last feed | Time each side, pause and resume, or look up a past feed. Set a reminder for a fixed time or an interval. |
| See how the day went | Review sleep, wet and dirty diapers, and growth measurements for each baby. Each profile remembers its own theme. |
| Prepare for an appointment | Save observations with photos, audio or video. Export a PDF or CSV to share with your care team. |
| Learn about laryngomalacia | Browse clinic resources and family experiences with source-language labels. |

> Little Bloom cannot monitor breathing, detect an emergency, or replace medical care. If your baby has serious difficulty breathing, pauses in breathing, or blue or grey lips or skin, call local emergency services immediately (112 in the EU). [Full disclaimer](docs/legal/en/disclaimer.md)

## Get Little Bloom

- **Android 8 or later.** The signed APK is planned for [GitHub Releases](../../releases). Until the first release, you can build it locally.
- **iPhone.** Build from source using Xcode on a Mac. [iOS setup](iosApp/README.md)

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

[Apache License 2.0](LICENSE) © 2026 Sidali Mellouk and contributors.
