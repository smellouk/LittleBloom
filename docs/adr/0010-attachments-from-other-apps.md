# ADR-0010: Observation attachments come from other apps

- Status: Accepted
- Date: 2026-12-17

## Context

Observations could hold a photo taken with the camera, a photo or video from the library, and a
sound clip recorded in the app. That needed the camera and microphone permissions on Android and
iOS, a recorder on each platform, and a recording state in the form. Phones already have good
camera and voice-recorder apps, and parents often have the clip in a messenger already.

## Decision

- Little Bloom doesn't capture media. The form offers **Choose photo**, **Choose video** and
  **Choose audio**.
- Photos and videos use the system photo picker (Android photo picker, iOS `PHPickerViewController`).
  Audio uses the system document picker (Android Storage Access Framework, iOS
  `UIDocumentPickerViewController`) limited to m4a, mp3, aac, wav and flac, which both platforms'
  built-in players can play.
- None of these pickers need a permission. Android declares no `CAMERA` or `RECORD_AUDIO`; iOS has
  no camera, microphone or photo library read usage description.
- iOS keeps `NSPhotoLibraryAddUsageDescription`: the share sheet on the observation detail screen
  offers "Save Image/Video", and iOS ends the app without that key. It allows adding only, never reading.
- The picked file is copied into `cache/import/`, encrypted into the attachment store and deleted,
  as before (docs/SECURITY_MODEL.md).

## Consequences

- Fewer permissions and less platform code. The privacy notice (version 2) says the app has no
  camera or microphone access.
- Adding a clip takes a few more taps: record in another app, then choose it.
- PRD FR-17 (one-tap breathing-episode capture) needs in-app recording. Building it needs a new
  ADR that weighs it against this one.
