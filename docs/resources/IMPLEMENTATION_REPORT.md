# Learning resources implementation review

Branch: `feat/learn-laryngomalacia`. Main is not modified or merged.

The page and browser-confirmation sheet are reachable from Settings → Help & learning and
from the Journal information area. Confirmation is shared across Learn visits for the current
app process. Cancelling, swiping away or pressing Back grants no consent. Emergency is available
both in the page header and inside the confirmation sheet. Resource rows wrap at large text.
No player, image, preview, favicon, network client or INTERNET permission was added.

## Catalogue

Both locales contain 8 articles (7 English sources, 1 German), 1 English parent video,
2 English clinician/hospital videos and 2 English support links: 13 unique URLs.
German titles and summaries are translated; source language remains visible. English-only
categories are explicitly labelled. Video count is below the suggested 6–10: only a small
selection could be verified without padding it with promotional or technical material.

Every bundled URL returned HTTP 200 on 2026-11-27. Articles were fetched and their content
checked for relevance. Videos were verified through YouTube’s official oEmbed API; returned
names and channels are recorded in `LARYNGOMALACIA_RESOURCES.md` and `LINK_VERIFICATION.json`.
The CI-only checker follows HTTPS redirects and rejects non-200 responses. Weekly GitHub
Actions creates or updates an issue on failure; it never runs in the app.

Rejections and reasons are in the source review: Riley (timeout), Children’s Wisconsin (403),
Manipal (promotional testimonial), Royal Pearl (procedural), Khan Academy (insufficient readable
content during the initial review), Osmosis (product preview), KEKS (different primary scope),
Reddit/profiles (not established group entry points), and professional surgical material.

## Clinical review before release

`docs/review/CLINICAL_REVIEW_PACK.md` does not exist in this worktree. The following new texts
must be included when that pack is prepared. These are review items, not changes to legal texts.

| Key | English | German |
|---|---|---|
| `learn_intro` | Here you can find information and experiences from other families and organisations. Every baby’s experience is different. Talk with your paediatrician about questions concerning your baby. | Hier findest du Informationen und Erfahrungen anderer Familien und Organisationen. Jedes Baby und jeder Verlauf ist anders. Besprich Fragen zu deinem Baby mit deiner Kinderarztpraxis. |
| `safety_learn_note` | These links are from other families and organisations. They’re not medical advice and Little Bloom doesn’t endorse them. If you’re worried about your baby, contact your paediatrician. In an emergency call 112. | Diese Links stammen von anderen Familien und Organisationen. Sie sind keine medizinische Beratung, und Little Bloom übernimmt keine Gewähr dafür. Wenn du dir Sorgen um dein Baby machst, wende dich an deine Kinderarztpraxis. Im Notfall: 112. |

Review the source selection and translations, particularly differing hospital treatment wording,
CHOP’s airway demonstration and Stuttgart’s surgical emphasis/medical images. Full audiovisual
screening of the three videos for sleep advice, product promotion and instructions remains a
release prerequisite: oEmbed confirms availability, not clinical suitability. Private community
posts cannot be screened. The Contact service is UK-specific and not an LM-specific group.
TalkBack and VoiceOver should be checked on real devices before release.

## Validation

- `./gradlew :shared:recordRoborazziAndroidHostTest`: passed. Added 24 Learn goldens
  covering Light/Dark/Night × EN/DE, confirmation at 100/200 %, and DE at 200 % on a
  360 × 640 dp device (page and row). Inspected the rendered images, including updated
  Journal and What’s new snapshots; fixed isolated Night-row contrast during review.
- `./gradlew :androidApp:assembleFossDebug`: passed; APK installed on emulator-5554.
- All 10 Maestro flows were executed. The first suite passed 8/10, including Learn;
  onboarding and feeding failed at navigation assertions. Both passed isolated reruns,
  and Learn passed again on the final APK. No browser was opened by the flow.
- iPhone 17 simulator `xcodebuild`: passed with the final catalogue and screen.
- `scripts/check_resource_links.sh --report docs/resources/LINK_VERIFICATION.json`:
  all 13 URLs passed (HTTP GET/oEmbed 200).
- Full `./gradlew check --continue`: passed (final run, 1m 3s), including Android and iOS
  unit tests, JSON consistency, Konsist, KoinGraphTest, screenshot verification, lint,
  ktlint, detekt and foss no-INTERNET/no-Google audits.

The emulator’s initial missed transitions remain a test-reliability observation; isolated reruns
passed without changing those flows or unrelated app code.
