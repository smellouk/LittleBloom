# Contributing to Little Bloom

Thanks for helping! Little Bloom is a small, privacy-first app with one maintainer. Small, focused
pull requests are easiest to review.

## Ground rules

Please read the **Non-negotiable rules** in [CLAUDE.md](CLAUDE.md) — they apply to humans too:
no medical interpretation, offline-only, no tracking SDKs, encrypted health data, DE + EN strings.

Feature ideas outside [docs/PRD.md](docs/PRD.md) → open an issue first.

## Setup

| Tool | Version |
|---|---|
| JDK | 21 |
| Android Studio | latest stable, with the Kotlin Multiplatform plugin |
| Xcode | 26+ (macOS only, for iOS) |
| Maestro | latest (for E2E) |

```bash
git clone https://github.com/smellouk/littlebloom.git
cd littlebloom
./gradlew check
./gradlew :androidApp:installFossDebug
```

**Firebase config:** the `foss` flavor needs nothing. For `play` and iOS builds, a placeholder
config is generated automatically for debug builds. Real `google-services.json` /
`GoogleService-Info.plist` are only needed for release and are never committed.

## Workflow

1. Branch from `main`: `feat/…`, `fix/…`, `docs/…`.
2. Write tests for the layer you touch ([docs/TESTING.md](docs/TESTING.md) §3).
3. UI change? Run `./gradlew recordRoborazziAndroidHostTest`, **look at the diffs**, commit the goldens.
4. `./gradlew ktlintFormat check`
5. Commit with [Conventional Commits](https://www.conventionalcommits.org/):
   `feat(feeding): add manual entry`. Types, scopes and format rules are listed in
   [CLAUDE.md → Commits](CLAUDE.md#commits). PR titles follow the same format (PRs are
   squash-merged, and the title becomes the commit message).
6. Open a PR using the template.

## PR checklist

- [ ] Tests added/updated; `./gradlew check` passes
- [ ] Screenshots re-recorded for UI changes (Light/Dark/Night, EN/DE)
- [ ] All new strings in English **and** German
- [ ] No new network access, analytics, or user data in logs
- [ ] Docs/ADR updated if behaviour or architecture changed
- [ ] Safety/medical wording changed? Flagged for clinical review

## Translations

Strings live in `shared/src/commonMain/composeResources/values/strings.xml` (EN) and
`values-de/strings.xml` (DE). Use informal "du" in German. Keep the tone calm and non-alarming,
except on the Emergency screen, where it should be direct.

## License

By contributing you agree that your contributions are licensed under the
[Apache License 2.0](LICENSE).
