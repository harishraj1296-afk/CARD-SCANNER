# TAHDCO Scanner — Changelog

## v1.6 — 21 Dec 2026
- Live preview strip "Reading only this:" shows exactly what the scanner reads — only the inside of the box
- Box position measured against the camera view itself, so it lines up exactly on every phone
- The box border itself is no longer read

## v1.5 — 21 Dec 2026
- Target box: only a thin strip in the middle of the screen is read, not the whole camera view — faster and more accurate
- Box size switch: **ID line** (default) / **Medium** / **Whole card**
- ID line mode tells the reader to expect a single line of text

## v1.4 — 21 Dec 2026
- Start / Stop scanning button on the scan screen
- Mode switch: **Continuous** (card after card) or **One card** (pauses after each identified card — tap "Scan next card")
- Camera preview stays on while paused; chosen mode is remembered

## v1.3 — 19 Dec 2026
- 👁 Show-passcode button on the unlock screen
- Clearer unlock errors: says how many characters were typed (correct passcode has 13), or the real reason if it is not the passcode
- Version number and "What's new" shown in the app

## v1.2 — 19 Dec 2026
- Faster scanning: two text readers work in parallel on alternate frames
- Smaller camera frames (≈1000 px wide) so each read is quicker
- APK: fast English reading model bundled inside the app (no download needed)
- Read time shown at the bottom of the scan screen (e.g. "0.9s · CSW/PVT/…")

## v1.1 — 19 Dec 2026
- Android app (APK), built automatically by GitHub and published under Releases
- APK: Android folder picker to choose where Excel files are saved; remembers the folder, with "Change save folder"
- APK: screen stays on while scanning; camera permission handled by the app

## v1.0 — 19 Dec 2026
- Live scanner: camera runs continuously, no tapping — Scanning → ID found → Fetching → ✓ value
- Asks first which data to fetch (Phone Number, Aadhaar, Name, Zone, …)
- Green tick, beep and vibration when a card is captured; amber for the same card / already captured; red for IDs not in the database
- Tolerates misread slashes and letters in TAHDCO IDs; uncertain reads are confirmed on 2 frames
- Database of 54,963 workers (all 15 zones), encrypted with a passcode
- Session end: list of cards and Excel export (TAHDCO ID, Name, Zone, fetched value, status, time)
- Session survives the app closing
