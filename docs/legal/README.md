# Legal texts

> ⚠️ Drafts written for an open-source hobby project. **Not legal advice.** Have them reviewed
> (ideally by a German lawyer) before publishing to app stores. The disclaimer and safety
> wording also need clinical review (paediatrician or midwife).

These files are the **single source of truth** for the texts shown in the app. A Gradle task
copies them into `shared/src/commonMain/composeResources/files/legal/{en,de}/` at build time and
the app renders them as Markdown, offline.

| File | EN | DE |
|---|---|---|
| Disclaimer | [en/disclaimer.md](en/disclaimer.md) | [de/disclaimer.md](de/disclaimer.md) |
| Terms of use | [en/terms.md](en/terms.md) | [de/terms.md](de/terms.md) |
| Privacy notice | [en/privacy.md](en/privacy.md) | [de/privacy.md](de/privacy.md) |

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
  **both languages**. The app then asks the user to review and accept again (PRD FR-14).
- EN and DE must always have the same `version`. A unit test enforces this.
