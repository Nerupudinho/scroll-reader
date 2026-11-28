# Changelog

Every release bumps `versionName` (semver) and `versionCode` in `app/build.gradle.kts`.
Each version is published as GitHub release `v<version>` with `ScrollReader-v<version>.apk`.

## v1.7.0 (2026-11-28)

### Fixed
- Gmail's Reply, Forward, bottom tabs (Chat/Meet), Unsubscribe and similar app controls were still read. In an app's own screens, any tappable element whose whole text is 3 words or fewer is now treated as a control and skipped. Links inside email bodies and web pages are still read.
- Image names that are file names or codes ("IMG_8823", "a7f3e2b9.png") are no longer read aloud.
- Share log failed silently because the log was too large; it now shares the newest part.

### Added
- Setting: "Read image descriptions" (on by default; meaningful descriptions only).
- The diagnostics log now records the text of each block as it is read.

## v1.6.1 (2026-10-28)

### Fixed
- Voice not playing through the car (i20). Car tests showed media, media with audio focus,
  navigation and call audio all reach the car speakers; only the accessibility channel,
  the default since v1.4.0, did not. The voice is back on the media channel by default.
  The v1.4.0 "remote submix" reading was wrong: that route is how the phone sends media
  to the car.

### Added
- Scroll Reader now holds audio focus while reading: music pauses while it reads, a phone
  call pauses the reading, and it resumes after the call.
- Voice channel setting now has Media (default), Navigation voice and Accessibility.

## v1.6.0 (2026-10-28)

### Added
- Edge docking, like Wispr: drop the ▶ button near the left or right edge and it tucks in
  as a slim tab. Drop it anywhere else and it floats there. While reading, the control bar
  sits beside the docked edge. Default: tucked into the right edge.
- "Reset button position" on the setup screen.
- Direct shortcut to Scroll Reader's on/off switch in Accessibility settings: from the
  setup screen, by long-pressing the app icon ("Turn on / off"), and from the Quick
  Settings tile when the service is off.
- Diagnostics: "Record what's on screen" logs every element an app exposes and what
  Scroll Reader would read from it.

### Fixed
- The ▶ button could be dragged off the edge of the screen and lost (only clearing app
  data brought it back). The controls are now always kept fully on screen, including
  after rotation.
- Reddit (and similar apps) not being read: long hidden labels (6+ words or 40+
  characters) are now always read, even on elements marked as buttons; a container's
  hidden label is used when nothing inside it is readable. Short control labels
  ("Upvote", "Share", "Reply") are still skipped.

## v1.5.0 (2026-10-10)

### Added
- Skips buttons and icons: Reply, Forward, Archive, Delete, Mark unread, Gemini, the star,
  menus and similar controls are no longer read aloud. Only elements the app itself marks
  as a button, or tappable icons with no visible text, are skipped; all text content,
  links and list rows are still read.
- Setting: "Skip buttons and icons" (on by default).

### Unchanged
- Audio channel behaviour (still accessibility by default) while the car audio issue is
  being diagnosed.

## v1.4.0 (2026-10-09)

### Fixed
- Voice not coming out of the car speakers. The v1.2.0 diagnostics log showed that, connected
  to the car (i20), Android sent the media channel to a "remote submix" capture route instead of
  the car's Bluetooth, while the accessibility channel went straight to Bluetooth media (A2DP).
  The voice now plays on the accessibility channel by default.

### Added
- Setting: "Voice output channel" with Accessibility (default) or Media.
- The diagnostics log now records which channel the reader is using.

## v1.3.0 (2026-10-09)

### Fixed
- Long articles no longer stop when the phone's screen times out. The screen stays on while
  reading (not while paused), so scrolling keeps working.
- If the screen goes off anyway (power button), reading no longer stops with "Couldn't scroll".
  It finishes the text already loaded, then pauses in place, says "Paused. Unlock your phone
  to continue.", and resumes automatically from the same spot when you unlock.

### Added
- Setting: "Keep screen on while reading" (on by default).
- Screen off / on / unlock events are written to the audio diagnostics log.

## v1.2.0 (2026-10-09)

### Added
- Audio diagnostics screen (setup screen → Troubleshooting → Audio diagnostics):
  - Five voice tests, one per audio channel: media (current), media with audio focus,
    accessibility, navigation voice, and phone-call channel over Bluetooth call audio.
  - Each test logs the full audio state and the exact device the voice played on.
  - Share, copy and clear the log.
- Audio logging while reading: audio state at start, the device each spoken block plays on,
  player changes, Bluetooth/output connects and disconnects, and voice errors.

### Unchanged
- How reading sounds. This version only observes and logs; no audio behaviour changed.

## v1.1.1 (2026-10-08)

### Changed
- New app icon: text lines with a sound wave, on a dark navy background.

## v1.1.0 (2026-10-07)

### Added
- Control bar while reading: Back, Pause/Resume, Skip, Slower (−), Faster (+), Stop.
- Pause resumes at the word where it stopped, not from the start of the block.
- Back restarts the current block; pressed near its start, it goes to the previous block.
- Skip jumps to the next block and scrolls for more when needed. You decide what to skip; nothing is auto-filtered.
- Live speed control from 0.5× to 3× in 0.25 steps, applied straight away and remembered.
- Highlight box around the text being read.
- Start where you want: long-press ▶ and tap the line to start from. A plain tap starts from the top of what's on screen now (it never scrolls up).
- App version shown on the setup screen.

### Changed
- The setup speed slider now covers 0.5×–3×, matching the bar buttons.

## v1.0.0 (2026-10-07)

First release (published as `build-1`).
- Reads the current app aloud, then scrolls down and keeps reading until the end of the page.
- Skips the status bar and navigation bar.
- Floating ▶/■ button and "Read screen" Quick Settings tile.
