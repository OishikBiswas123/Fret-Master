# FretMaster — Project Context

> **Your complete guitar & ukulele studio.**
> 100% offline — no ads, no subscription, no account.

This document is the product and working context for FretMaster: what the app is, what is built, the design language, key decisions, current status, and what remains. For the technical implementation, see [`ARCHITECTURE.md`](ARCHITECTURE.md).

---

## At a glance

| Field | Value |
| --- | --- |
| App name | FretMaster |
| Package / applicationId | `com.fretmaster` |
| Version | `1.0.0` (versionCode `1`) |
| Platform | Android 8.0+ (minSdk 26, compile/target SDK 36) |
| Language / UI | Kotlin 2.2.10, Jetpack Compose (BOM 2024.09.00), Material 3 |
| Build | Gradle 9.4.1 (wrapper), AGP 9.2.1, Java 17 |
| Repository | `https://github.com/OishikBiswas123/Fret-Master.git` |
| Branch | `main` |
| Latest commit | `3c8a921` — *Polish hero copy, custom tool glyphs, metronome ring, and Slow Downer tempo/pitch* |
| Source size | 94 main Kotlin files (~19.5k lines), 22 test files (~1.75k lines) |
| Tests | 158 JVM unit tests, 0 failures (23 result suites) |
| Distributable artifact | `C:\Users\msi\Desktop\FretMaster.apk` (debug build copy, outside the repo) |

---

## Product vision

FretMaster is an all-in-one practice companion for guitar and ukulele players that works entirely on-device. It combines the tools a player normally needs from several apps — transposing, song charts and setlists, tuning, timing, recording, slow-down/pitch-shifting, scales, chords, ear training, and theory — under one cohesive visual identity.

### Core principles

1. **Offline by design.** Every tool runs locally; songs, riffs, setlists, practice history and settings stay on the phone.
2. **No ads, no subscription, no account.** Stated directly in the home hero and trust chips.
3. **One studio, not a toolbox of unrelated screens.** Tools share the same design system and feed into each other (voice scan → capo matcher, riff → Slow Downer / fretboard, drum groove → riff recording, etc.).
4. **Phone-first, stage-ready.** Large tap targets, dark neon styling, optional pure-black Stage mode with screen-awake, and left-handed mirroring.
5. **Honest, conservative music analysis.** Offline analysis (tuner confidence, key/tempo detection, chord naming) reports "no clear answer" instead of inventing results.

---

## Features

There are **13 home tools** in three sections, plus a practice log and global settings.

### Songs (2)

| Tool | Route | What it does |
| --- | --- | --- |
| **Chord Transposer** | `transposer?offset=&key=&songId=` | Paste lyrics with chord lines, detect/select keys, shift ±6 semitones, choose Sharp/Flat/Smart spelling, copy/share charts, save/update/rename/delete songs, search the library, autosave a draft, and show capo hints. |
| **Songbook & Setlists** | `songbook` | Search saved charts, open them in the Transposer, and build ordered setlists (create, delete, add/remove songs, move up/down, handle deleted songs). |

### Practice (6)

| Tool | Route | What it does |
| --- | --- | --- |
| **Instrument Tuner** | `tuner` | YIN pitch-detection tuner for Guitar (Acoustic/Electric), 4-string Bass and High-G Ukulele. Auto/Manual string modes, animated needle with ±10¢ close and ±3¢ in-tune zones, tuned-string pegs, reference tones, live waveform, permission/lifecycle handling, A4 reference from Settings (430–450 Hz). |
| **Scale Finder** | `scale_finder` | Vocal-range scanner (microphone) with live waveform, lowest/highest notes, comfortable vs full range bar, voice-type classification (Bass → Soprano) and suggested keys. Saves the comfortable range for the Circle of Fifths capo matcher. |
| **Metronome** | `metronome` | 20–300 BPM metronome with tap tempo, 8 time signatures, 4 subdivisions, 6 click sounds, separate accent/regular volumes, haptic accent, named presets, and a halo-safe rotating beat orbit. |
| **Drum Machine** | `drum_machine` | 6 synthesized voices (kick, snare, closed/open hat, clap, low tom) on a 16-step sequencer, 40–220 BPM, tap tempo, volume, 10 groove presets plus a persisted custom groove, and voice preview. |
| **Riff Recorder** | `riff_recorder` | One-tap WAV recording (up to 5 minutes), optional count-in, jam drums from the Drum Machine (live only or mixed into the take), level meter, takes list. Offline analysis for key, tempo and tuning; share WAV, save to `Music/FretMaster` via MediaStore (Android 10+), open in Slow Downer, or show detected key on the Fretboard Map. |
| **Slow Downer** | `slow_downer?take=` | Load a recorded take or any audio file from the phone. Independent tempo `0.5×–2.0×` and pitch `−12..+12 semitones` with sliders, preset chips and Reset; seek, loop, play/pause, audio-focus handling. |

### Learn (5)

| Tool | Route | What it does |
| --- | --- | --- |
| **Fretboard Map** | `fretboard_map?root=&scale=` | 12 roots × 10 scales (Major, Natural minor, Major/Minor pentatonic, Blues, Dorian, Mixolydian, Lydian, Phrygian, Harmonic minor) on a tappable guitar neck. Tap notes to hear them, play the scale, view root and formula; left-handed mirroring. |
| **Reverse Chord Finder** | `chord_finder` | Tap one fret per string to build a shape. Names the best match plus alternatives (open, barre, 7th, suspended, power, slash/inversions), shows notes low-to-high, plays the chord, and admits when a shape has no standard name. |
| **Ear Training** | `ear_training` | 10-question rounds in three modes: Find the note on the neck, Intervals (10 intervals), and Chord Quality (8 qualities). Replay audio, per-question feedback, score/streak, best streak, results panel. |
| **Chord Lessons** | `learner` | Guitar (18 categories) and ukulele (10 categories) chord library with search normalization, favourites per instrument, Canvas chord diagrams, audio playback, and a practice carousel. |
| **Circle of Fifths** | `circle_of_fifths` | Interactive major/relative-minor wheel with key signatures, seven diatonic chords with roman numerals, 6 major + 4 minor progressions, open key in Transposer, and a capo/key matcher driven by the saved vocal range. |

### Supporting screens

| Screen | Access | What it does |
| --- | --- | --- |
| **Home** | Start destination | Animated hero stage, tagline + trust chips (`13 TOOLS`, `100% OFFLINE`, `NO ADS · NO SUBS`), Settings gear, "Pick up where you left off" draft card, practice summary card, grouped tool cards with custom glyphs. |
| **Progress** | Home practice card | Automatic practice log: current streak, 7-day bar chart, weekly total, and per-tool time breakdown. Sessions are logged for any practice tool visited for 30+ seconds. |
| **Settings** | Home gear icon | Modal bottom sheet: A4 reference pitch slider (430–450 Hz, reset to 440), left-handed mode, and Stage mode (pure black, no ambient animation, keep screen on). |

---

## UI design language — "Neon Stage"

- **Mood:** dark live-music stage built from neon instrument outlines — glassy cards, thin gradient borders, cyan/blue/violet/pink/coral accents on near-black.
- **Palette tokens:** `InkBlack #05060B`, `CardSurface #0B0E18`, `RaisedSurface #121628`, `StrokeSubtle #252D45`; accents `NeonCyan #45E4FF`, `ElectricBlue #3D7BFF`, `NeonViolet #8A5CFF`, `NeonPink #FF4FA3`, `NeonCoral #FF6B6B`; success-only `NeonMint #3AF2C6`.
- **Typography:** bundled **Chakra Petch** (Regular/Medium/SemiBold/Bold) for display, headings and labels; system face for body text. Uppercase, letter-spaced micro-labels mark sections.
- **Shapes & surfaces:** 10–30 dp rounded corners; `NeonCard`/`StudioPanel` glass gradients with multi-stop gradient borders; `StudioScreen` shared page shell with back tile, accent subtitle, gradient hairline, actions and snackbar host.
- **Backgrounds:** `AnimatedBackground` — 52 s looping canvas of light pools, stage beams, parallax cloud bands and dust motes. Stage mode replaces it with pure black.
- **Hero stage:** 470 dp animated scene with electric guitar, acoustic guitar, bass and ukulele orbiting in spotlight (44 s spotlight cycle, 120 s ambient cycle), layered `FRETMASTER` wordmark, tagline, and trust chips.
- **Custom iconography:** every home tool card has a bespoke hand-drawn Compose Canvas glyph (`ToolGlyphs.kt`) in a 50 dp gradient tile with glow; cards are numbered per section and animate on press.
- **Diagrams:** shared Canvas `FretboardCanvas` (roots, scale tones, selected, correct/wrong, ghost, inlay markers) and `ChordDiagram` (base-fret aware, barre bars, open/mute markers, finger numbers, left-handed mirror).
- **Controls:** pills, chips, segmented tabs, custom text fields, sliders, bottom sheets with gradient drag handle, snackbars, dialogs.

---

## Cross-tool connections

- **Scale Finder → Circle of Fifths:** comfortable vocal range saved in settings unlocks capo/key suggestions.
- **Circle of Fifths → Transposer / Scale Finder:** open the selected key in Transposer or jump to the scale map.
- **Songbook ↔ Transposer:** open a saved chart for editing; Transposer library links to Songbook.
- **Transposer → Home:** unfinished draft surfaces as "Pick up where you left off".
- **Riff Recorder → Slow Downer:** load a recorded take directly into the tempo/pitch lab.
- **Riff Recorder → Fretboard Map:** detected key opens the matching root/scale.
- **Drum Machine → Riff Recorder:** saved groove powers count-in/jam drums; optionally baked into the WAV.
- **Any practice tool → Progress:** navigation-level `PracticeTracker` logs visits over 30 seconds automatically.
- **Settings → app-wide:** A4 affects tuner/reference tones; left-handed affects diagrams/fretboards; Stage mode affects theme/background/screen-awake.

---

## Data and privacy

Everything is local and app-private; there is no login, sync, analytics, or cloud service.

- **Songs:** SQLDelight SQLite database (`fretmaster.db`, `Song` table).
- **Setlists, drafts, favourites, practice log, metronome presets, drum groove, riff analyses, settings/vocal range:** SharedPreferences (JSON where structured).
- **Riff takes:** 16-bit mono WAV files in app-private `filesDir/riffs`, analyzable and deletable; share via `FileProvider`, export to `Music/FretMaster` via MediaStore on Android 10+.
- **Microphone:** used only for Tuner, Scale Finder voice scan, and Riff Recorder, with runtime `RECORD_AUDIO` permission and rationale handling.
- **Current caveat:** the manifest still declares `INTERNET` (and the build includes an unused Google Fonts dependency) even though the app is offline. This should be removed before release to match the product claim.

---

## Key product decisions

- **Hero copy:** *"Your complete guitar & ukulele studio. / 100% offline — no ads, no subscription, no account."* plus three trust chips.
- **Icons:** custom Canvas glyphs rather than an icon pack, so each tool has a unique, on-brand symbol.
- **Metronome beat indicator:** orbit radius leaves room for the active dot's halo plus margin; halo is drawn before the dot; faint orbit track added — the dot never clips outside the card.
- **Slow Downer ranges:** tempo `0.5×–2.0×`, pitch `−12..+12 st` (equal-temperament factor `2^(st/12)`), applied independently through `PlaybackParams`. Native `MediaPlayer` is used first; if real-device quality proves poor, a Media3/DSP fallback is the planned next step.
- **Tuner:** rebuilt around YIN + tracker smoothing; left untouched since the last tuning work until it can be validated on a real guitar.
- **Left-handed mode** mirrors chord diagrams and fretboards while keeping labels upright.
- **Stage mode** is a pure-black, high-contrast, no-background-animation mode that keeps the screen awake.
- **Practice logging** happens at navigation level (30-second threshold) so each tool doesn't need logging code.

---

## Building, testing and running

### Requirements
- Windows with Android SDK (`ANDROID_HOME` / `local.properties` pointing to `C:\Users\msi\AppData\Local\Android\Sdk`).
- JDK 17 (bundled with Android Studio or configured in Gradle).
- `local.properties` with `sdk.dir=...`.

### Commands

```powershell
# Build debug APK + run all unit tests
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain

# Unit tests only
.\gradlew.bat :app:testDebugUnitTest --console=plain

# Debug APK output
app\build\outputs\apk\debug\app-debug.apk
```

Copy the debug APK to `C:\Users\msi\Desktop\FretMaster.apk` when a fresh installable artifact is needed.

### Test status
- **158 tests / 0 failures** across 23 JVM suites: pitch detector, tuner pipeline/processor/tracker, voice-range tracker, WAV codec (incl. processing), voice types, metronome settings, chord library, chord recognizer, drum pattern/renderer, ear training, fretboard, key theory, music theory, practice speed, practice stats, riff analyzer, scale library, learner state.
- No instrumented/Compose UI tests yet.

### Device / emulator notes
- The local Pixel_9 AVD and Android 37.1 system image were **deleted** to reclaim ~17.8 GB.
- BlueStacks is installed on this machine but is **reserved for the user's other projects** (Clash Royale, etc.); do not alter or depend on it for FretMaster QA.
- For audio/mic/tuner validation, use a **physical Android phone** (BlueStacks Android 9 lacks MediaStore Downloads export and has unreliable mic/audio timing).
- Previously verified on emulator: home hero, all 13 glyphs, metronome halo across beats, Slow Downer tempo/pitch controls and playback, no crashes.

---

## Current state and remaining work

### Done and pushed (`main` @ `3c8a921`)
- All 13 tools, Progress, Settings, navigation and cross-tool flows.
- Home reorder, hero copy and trust chips, custom glyphs, audio focus handling, riff studio (count-in, jam drums, analysis, share/save), practice log, metronome ring fix, Slow Downer tempo up/down + independent pitch.
- Full unit test suite green; latest debug APK built and installed previously.

### Still to do
1. **Real-guitar tuner validation** — the main outstanding product verification (detection, needle stability, A4 calibration, bass/ukulele modes).
2. **Slow Downer on a real device** — test imported MP3/M4A/WAV, listen for `PlaybackParams` artifacts at extremes, verify long tracks, seek, loop, headphones/Bluetooth and focus loss; decide if DSP fallback is needed.
3. **Broader device QA** — metronome across time signatures/subdivisions, drum machine, ear training, chord finder, circle of fifths, songbook/setlists, riff share/save, practice log tracking.
4. **Release readiness**
   - Remove unused `INTERNET` permission and Google Fonts dependency.
   - Add release signing config/keystore, test R8-minified release build, define version policy.
   - Store listing/privacy policy/Data safety (no data collected) if publishing.
5. **Optional polish**
   - Local backup/export-import for songs, setlists, riffs, practice log.
   - Instrumented/Compose UI smoke tests.
   - README, license/credits, cleanup of AGP deprecation warnings.
   - Accessibility pass (TalkBack descriptions, large font sizes, contrast).
   - Remove dead code (`components/HeroStage.kt`, unused `navigation/NavGraph.kt` route list) or wire it in.

### Current boundaries / known limitations
- All content and history are local-only; uninstalling or clearing data loses them unless the OS backup includes them.
- Slow Downer pitch/time-stretch quality depends on the device's `MediaPlayer` implementation; extremes (`±12 st`) are allowed but warned as possibly synthetic.
- Riff "Save to Downloads" requires Android 10+ (MediaStore); older devices/BlueStacks can use Share instead.
- Release build is unsigned; only debug APK has been produced so far.
- Most user-facing strings are hardcoded in Compose code (single-language app today).

---

## Working conventions

- **UI:** Compose-only; build screens with `StudioScreen`, `StudioPanel`, `NeonCard`, `StudioChip`, etc.; follow the Neon Stage palette/typography; respect `LocalStageMode` and `settings.leftHanded`.
- **State:** each feature has a `ViewModel` exposing an immutable `StateFlow<UiState>`; the screen collects state and calls ViewModel methods. Keep pure logic out of ViewModels when it can live in `music/` or testable `audio/` classes.
- **Audio:** wrap playback with `AudioFocusGuard`, release players/recorders in `onCleared()` and when leaving screens, handle `RECORD_AUDIO` via `PermissionHelper`.
- **Storage:** songs/setlists in SQLDelight cache + repositories; small settings/lists in SharedPreferences JSON stores; riff WAVs in app-private storage with `RiffRepository`.
- **Tests:** add pure-JVM tests under `app/src/test/java/com/fretmaster/` for theory, parsers, trackers, codecs and stats. Keep expected suite green (158+ tests).
- **Git:** work on `main`, commit with descriptive messages, push to `origin main`.
