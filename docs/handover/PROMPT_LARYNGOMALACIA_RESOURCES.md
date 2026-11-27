# Prompt for Codex — "Learn about laryngomalacia" resources page

> Run it from the repo root, for example:
> `codex exec --sandbox workspace-write -C . - < docs/handover/PROMPT_LARYNGOMALACIA_RESOURCES.md`
> (or paste it into an interactive `codex` session). Research needs network access.

---

You are working on **Little Bloom**, an offline-only, open-source baby-care app (Kotlin
Multiplatform + Compose Multiplatform, Android + iOS) for parents of a newborn with
**laryngomalacia**. Before doing anything, read `CLAUDE.md`, `docs/handover/CODEX_HANDOVER.md`
(§2–§4 and §7), `docs/PRD.md`, `docs/design/DESIGN_SYSTEM.md` and `docs/design/SCREENS.md` §10
(Settings).

## Goal

Add a **"Learn about laryngomalacia"** page, reachable from **Settings** (a row in a new "Help &
learning" section) and from the **Journal** tab's info row. It gives worried, tired parents a short,
calm, trustworthy collection of:

1. **Articles from reputable sources**: children's hospitals, national health services and
   professional bodies, e.g. Boston Children's, CHOP, Cincinnati Children's, Great Ormond Street,
   NHS, American Academy of Otolaryngology, the ENT UK patient leaflets, and German sources such as
   kinderaerzte-im-netz.de, Universitätskliniken or the Deutsche Gesellschaft für HNO.
2. **Videos from parents** sharing their experience: YouTube, for example "our baby's
   laryngomalacia journey", supraglottoplasty recovery stories, and what stridor sounds like. Include
   **clinician explainer videos** from hospital channels as well.
3. **Support communities**: e.g. parent support groups and charities. Only well-established ones.
4. **German-language resources** for the DE locale where good ones exist. If none exist for a
   category, show the English ones with a "(English)" label.

## Part 1: Research and curation (do this first, write it down)

Create `docs/resources/LARYNGOMALACIA_RESOURCES.md` as the reviewable source list. For **each**
resource record:

- title, URL, type (Article / Clinician video / Parent story / Community), language, publisher or
  channel, a 1–2 sentence neutral summary written by you, and the date you checked it.

Rules:

- **Verify every URL actually exists. Never invent or guess a URL.**
  - Articles: fetch the page, confirm HTTP 200 and that the content is about laryngomalacia.
  - YouTube: confirm with `https://www.youtube.com/oembed?url=<video-url>&format=json`, which
    returns 200 for public, embeddable videos, and record the returned title and author.
  - Drop anything you cannot verify.
- Aim for about 8–12 articles, about 6–10 videos (a mix of parent stories and clinician
  explainers) and 2–4 communities. Quality over quantity.
- **Exclude:**
  - content that promotes unsafe sleep positions or products, as general guidance;
  - "miracle cures", supplements or product promotion;
  - affiliate links;
  - fear-inducing or sensational content;
  - anything that tells parents to delay medical care;
  - paywalled content;
  - personal social-media profiles that aren't a public group or channel.
- Prefer sources updated within the last ~5 years. Parent stories can be older if they're helpful.
- Parent videos show **individual experiences**; don't pick ones that give medical instructions.
- Add a short "Why chosen" note for each, so a clinician can review the list quickly.

## Part 2: Bundled data (works offline)

- Put the curated list in `shared/src/commonMain/composeResources/files/resources/laryngomalacia/en.json`
  and `de.json`. Same items; DE has translated titles and summaries where the source is English,
  and native DE sources where available.
- Use a small versioned schema: `{ "version": 1, "checked": "YYYY-MM-DD", "sections": [ { "type": …, "items": [ { "title", "summary", "url", "publisher", "language", "durationMinutes"? } ] } ] }`.
  Parse it with kotlinx-serialization.
- Add a build-time check or unit test that both files parse, have the same item count per section,
  and that every URL is `https://`.

## Part 3: The screen (calm, simple, accessible)

- Package `feature.learn`: `LearnUiState`, `LearnViewModel`, a stateless `LearnScreen`,
  `LearnRoute`, and a route `LearnRoute` in `navigation/Routes.kt`, registered in the Settings
  graph.
- Layout:
  - title "Learn about laryngomalacia" / "Mehr über Laryngomalazie";
  - a short calm intro of 2–3 sentences: what this page is, that experiences differ, and to talk to
    your paediatrician;
  - then sections: **Articles**, **Videos from parents**, **Explained by clinicians**,
    **Support communities**;
  - each item is a row with title, publisher, language/duration and a one-line summary, with an
    "opens in browser" icon.
- At the top, a compact, non-scary note:
  - EN: "These links are from other families and organisations. They're not medical advice and
    Little Bloom doesn't endorse them. If you're worried about your baby, contact your
    paediatrician. In an emergency call 112."
  - DE: "Diese Links stammen von anderen Familien und Organisationen. Sie sind keine medizinische
    Beratung, und Little Bloom übernimmt keine Gewähr dafür. Wenn du dir Sorgen um dein Baby
    machst, wende dich an deine Kinderarztpraxis. Im Notfall: 112."
- **Opening a link:** show a one-time-per-session confirmation sheet, "This opens <publisher> in
  your browser", then call `ExternalActions.openUrl(url)`. That's the system browser, so the app
  makes no network requests itself and the `foss` flavor keeps **no INTERNET permission**.
- **No embedded players, no thumbnails, no favicons, no previews**: nothing may load from the
  network inside the app (privacy and offline).
- The `MainScreenScaffold` / Emergency top-bar action must be present.
- Light/Dark/Night themes, 200 % text (no truncation), ≥ 48 dp targets, screen-reader labels that
  say "Opens in browser". EN and DE strings (informal "du").
- Test tags: `settings_learn`, `learn_screen`, `learn_item_<n>`, `learn_open_confirm`.

## Part 4: Tests, docs and review

- Tests:
  - ViewModel tests with fake `ExternalActions` (confirm-then-open, once per session);
  - the JSON parsing/consistency test;
  - Konsist stays green;
  - `KoinGraphTest` stays green.
- Screenshots (`./gradlew :shared:recordRoborazziAndroidHostTest`) for Light/Night × EN/DE and DE at
  200 %. Look at them.
- A Maestro flow `e2e/maestro/learn.yaml`: Settings → Learn → tap an item → confirm sheet visible →
  cancel. Do **not** actually open the browser in CI.
- Add a scheduled link checker: `scripts/check_resource_links.sh`, which checks each URL (oEmbed for
  YouTube), plus a weekly GitHub Actions workflow `link-check.yml` that opens an issue on failure.
  This is CI-only; the app itself never checks links.
- Docs:
  - PRD: new FR-26 "Learning resources".
  - SCREENS.md: a new section.
  - Add the page's intro and note texts to `docs/review/CLINICAL_REVIEW_PACK.md` if that file
    exists; otherwise note it in your report.
  - CHANGELOG.
- Run `./gradlew check --continue`, all Maestro flows, and the iOS simulator build.
- Commit with Conventional Commits (`feat(learn): …`, `docs(resources): …`). Each message ends with
  your normal attribution. Work on a branch `feat/learn-laryngomalacia`; don't merge to `main`.

## Deliverable summary (in your final message)

- The number of resources per section and language, and the ones you rejected and why.
- Confirmation that every URL was verified, and how.
- Screens added, test results, and anything that needs clinical review before release.
