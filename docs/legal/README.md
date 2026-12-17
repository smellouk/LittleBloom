# Legal texts

> ⚠️ Drafts written for an open-source hobby project. **Not legal advice.** Have them reviewed
> (ideally by a German lawyer) before publishing to app stores. The disclaimer and safety
> wording also need clinical review (paediatrician or midwife).

These files are the **single source of truth** for the texts shown in the app. A Gradle task
copies them into `shared/src/commonMain/composeResources/files/legal/{en,de,fr,ar}/` at build time and
the app renders them as Markdown, offline.

| File | EN | DE | FR | AR |
|---|---|---|---|---|
| Disclaimer | [en/disclaimer.md](en/disclaimer.md) | [de/disclaimer.md](de/disclaimer.md) | [fr/disclaimer.md](fr/disclaimer.md) | [ar/disclaimer.md](ar/disclaimer.md) |
| Terms of use | [en/terms.md](en/terms.md) | [de/terms.md](de/terms.md) | [fr/terms.md](fr/terms.md) | [ar/terms.md](ar/terms.md) |
| Privacy notice | [en/privacy.md](en/privacy.md) | [de/privacy.md](de/privacy.md) | [fr/privacy.md](fr/privacy.md) | [ar/privacy.md](ar/privacy.md) |

## Versioning

Each file starts with front matter:

```yaml
---
version: 1
updated: 2026-11-25
---
```

- Fix typos or wording without changing meaning → keep `version`, update `updated`.
- **Material change** (new data use, changed rights or obligations) → increment `version` in
  **all four languages**. The app then asks the user to review and accept again (PRD FR-14).
- With every version above 1, add a one-line `changes:` entry to the front matter in each
  language, saying what this version changed. The re-acceptance screen shows it; the build fails
  without it. Replace it at the next version.
- All four translations must always have the same `version`. The build enforces this.
