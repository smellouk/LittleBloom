# Little Bloom 🌱

*A small companion for a very important job: taking care of your baby.*

Little Bloom is a free, open-source baby-care app for parents of a newborn with
**laryngomalacia**. It helps you track breastfeeding, get reliable feeding reminders, log diapers,
sleep and growth, and keep a symptom journal to show your paediatrician. It also works for any
newborn.

**Private by design:** fully offline, no account, no ads, no tracking. Your data never leaves your
phone unless you export it.

> ⚠️ **Little Bloom offers additional support — it is not a medical app.** It does not give
> medical advice, doesn't diagnose anything, doesn't monitor breathing, and does not replace your
> paediatrician, midwife or other healthcare professionals. See the full
> [disclaimer](docs/legal/en/disclaimer.md). If your baby has serious difficulty breathing, pauses in breathing, or blue/grey lips,
> **call emergency services immediately (112 in Germany/EU).**

## Features

- 🍼 Breastfeeding timer (left / right / both), history, daily summary
- ⏰ Feeding reminders by interval or fixed times — snooze, pause, works when the app is closed
- 🧷 Diaper log (wet / dirty / both)
- 🌬️ Laryngomalacia symptom journal with photo, audio and video
- 📈 Weight, length and head circumference with charts
- 😴 Sleep tracking
- 🔒 Encrypted storage and encrypted backup / restore
- 📄 PDF / CSV export for healthcare professionals
- 🌙 Night theme for 3 am feeds · 🇩🇪 Deutsch / 🇬🇧 English

## Download

*Coming soon:* Google Play · F-Droid · App Store · [GitHub Releases](../../releases)

| Build | Crash reporting | Internet permission |
|---|---|---|
| F-Droid / GitHub (`foss`) | none | none |
| Google Play (`play`), App Store | optional, off by default (Firebase Crashlytics) | crash reports only |

## Tech

Kotlin Multiplatform · Compose Multiplatform · SQLDelight + SQLCipher · Koin · Roborazzi · Maestro.
See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Building

See [CONTRIBUTING.md](CONTRIBUTING.md).

```bash
./gradlew :androidApp:installFossDebug
```

## Documentation

| | |
|---|---|
| [PRD](docs/PRD.md) | Product requirements |
| [Architecture](docs/ARCHITECTURE.md) · [ADRs](docs/adr/) | Technical design |
| [Reminders](docs/REMINDERS.md) | Reminder engine spec |
| [Testing](docs/TESTING.md) | Test strategy |
| [Design system](docs/design/DESIGN_SYSTEM.md) · [Screens](docs/design/SCREENS.md) | UI/UX |
| [Security model](docs/SECURITY_MODEL.md) | Data protection |
| [Disclaimer](docs/legal/en/disclaimer.md) · [Terms](docs/legal/en/terms.md) · [Privacy](docs/legal/en/privacy.md) · [Deutsch](docs/legal/de/) | Legal |
| [Changelog](CHANGELOG.md) | Release history |
| [Roadmap](docs/ROADMAP.md) · [Releasing](docs/RELEASING.md) | Planning & releases |

## License

[Apache License 2.0](LICENSE) © 2026 Sidali Mellouk and contributors.
