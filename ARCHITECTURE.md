# FretMaster — Architecture

This document describes how FretMaster is built: modules, layers, navigation, state, data, audio pipelines, music-theory logic, UI system, testing, and build/release configuration. For product features, design language and roadmap, see [`CONTEXT.md`](CONTEXT.md).

---

## 1. High-level overview

FretMaster is a **single-module, single-activity Jetpack Compose app** using a lightweight MVVM + unidirectional-data-flow architecture.

```
┌─────────────────────────────────────────────────────────────────────┐
│ UI layer (Compose)                                                  │
│  MainActivity → FretMasterNavHost → Screen composables              │
│  components/ (theme, cards, glyphs, fretboard, chord diagram, hero) │
│                     ▲ StateFlow<UiState>   │ user callbacks         │
├─────────────────────┼─────────────────────▼─────────────────────────┤
│ Presentation logic (ViewModels)                                     │
│  ui/<feature>/*ViewModel.kt — state machines, timers, playback,     │
│  permissions-facing errors, validation, ViewModel factories         │
├─────────────────────────────────────────────────────────────────────┤
│ Domain logic (pure Kotlin, unit-tested)                             │
│  music/ (theory, chords, scales, drums, ear training, riff analysis,│
│         practice stats/speed)                                       │
│  audio/ pure helpers (PitchDetector, TunerTracker, VoiceRangeTracker│
│         WavCodec, TunerProcessor, RiffAnalyzer, PracticeSpeed…)     │
├─────────────────────────────────────────────────────────────────────┤
│ Platform / infrastructure                                            │
│  audio/ engines & players (AudioRecord, AudioTrack, MediaPlayer,   │
│         AudioFocusGuard, WAV I/O, synth kit)                        │
│  data/repository (SharedPreferences JSON stores, file repositories) │
│  data/db (SQLDelight SQLite — songs)                                │
│  data/model (strings, tunings, voice types, chord shapes, metronome)│
└─────────────────────────────────────────────────────────────────────┘
```

**Dependency direction:** UI → ViewModel → domain/audio/data. Domain classes have no Android dependencies wherever practical so they can be tested on the JVM. There is no external DI framework; `FretMasterApp` creates shared infrastructure lazily and ViewModels are built with manual `ViewModelProvider.Factory` objects.

---

## 2. Tech stack and build configuration

### Versions (`gradle/libs.versions.toml`)

| Component | Version |
| --- | --- |
| Gradle (wrapper) | 9.4.1 |
| Android Gradle Plugin | 9.2.1 |
| Kotlin (Android + Compose compiler plugin) | 2.2.10 |
| Compose BOM | 2024.09.00 (Material 3, UI, Graphics, Tooling) |
| Navigation Compose | 2.8.0 |
| Lifecycle (runtime, viewmodel-compose, runtime-compose) | 2.8.6 |
| Activity Compose | 1.9.2 |
| SQLDelight (android-driver, coroutines-extensions) | 2.0.2 |
| Coil (compose, gif) | 2.7.0 |
| JUnit | 4.13.2 |

Other libraries: `core-ktx` 1.13.1, `material-icons-extended`, `ui-text-google-fonts` (declared, currently unused), `ui-tooling` (debug).

### Android configuration (`app/build.gradle.kts`)

- `namespace` / `applicationId`: `com.fretmaster`
- `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`
- `versionCode = 1`, `versionName = "1.0.0"`
- Java/Kotlin target: **17**
- `buildFeatures.compose = true`
- **Release build type:** `isMinifyEnabled = true` with default optimize rules + `app/proguard-rules.pro` (currently only keeps annotations and source/line attributes)
- **No release signing config** yet (debug output is what has been built/tested)
- SQLDelight database generated as `com.fretmaster.data.db.FretMasterDatabase` from `app/src/main/sqldelight/`

`gradle.properties` includes legacy AGP compatibility flags (deprecated in AGP 9 and responsible for build warnings); `org.gradle.jvmargs=-Xmx2048m`.

---

## 3. Package map

All source lives under `app/src/main/java/com/fretmaster/` (94 files, ~19.5k lines).

| Package / path | Responsibility |
| --- | --- |
| `FretMasterApp.kt` | `Application` subclass; owns lazy `DatabaseHelper` and `SettingsStore`. |
| `MainActivity.kt` | Edge-to-edge host, theme + Stage-mode screen-awake, `FretMasterNavHost`, all route definitions, practice tracking hooks. |
| `navigation/NavGraph.kt` | Legacy `Screen` route constants; **currently unreferenced** (routes are string literals in `MainActivity`). |
| `data/model/` | Pure models: `GuitarStringDef` + guitar/bass/ukulele tunings, `TunerInstrument`, `ChordInstrument`, `ChordShape`/`ChordCategory`, `VoiceType` list + classifier, metronome enums/models (`TimeSignature`, `Subdivision`, `ClickSound`, `MetronomePreset`, `BeatEvent`, `SessionStats`). |
| `data/db/` | `DatabaseHelper` wrapping `AndroidSqliteDriver` (`fretmaster.db`). |
| `data/repository/` | `SongRepository` (SQLDelight), `SetlistStore`, `DraftStore`, `FavouriteStore`, `PracticeLogStore`, `PracticeTracker`, `SettingsStore`, `PresetStore`, `DrumPatternStore`, `RiffAnalysisStore`, `RiffRepository`. |
| `music/` | Pure domain logic: `MusicTheory`, `ChordParser`, `ChordLibrary`, `UkuleleChordLibrary`, `ChordRecognizer`, `Fretboard`, `ScaleLibrary`, `KeyTheory`, `EarTraining`, `DrumPattern`, `RiffAnalyzer`, `PracticeSpeed`, `PracticeStats`. |
| `audio/` | 18 files: recorder/players/engines and pure audio-processing helpers (see §7). |
| `components/` | Shared Compose UI: theme-independent building blocks, hero, feature cards/glyphs, backgrounds, fretboard/chord canvases, permission helper. `HeroStage.kt` is legacy/unused. |
| `ui/theme/` | `Color.kt` (Neon Stage palette), `Type.kt` (Chakra Petch typography), `Theme.kt` (`FretMasterTheme`, `LocalStageMode`, Material color scheme, shapes). |
| `ui/<feature>/` | Screen + ViewModel pairs per tool; `ui/home`, `ui/progress`, `ui/settings` are screen-only/state-light. |

---

## 4. App startup, dependency wiring and lifecycle

1. **`FretMasterApp.onCreate()`** creates `DatabaseHelper`; `settingsStore` is lazily constructed and exposes a hot `StateFlow<AppSettings>` backed by SharedPreferences.
2. **`MainActivity.onCreate()`**
   - calls `enableEdgeToEdge` with transparent, dark system bars;
   - collects `settings` from `SettingsStore`;
   - wraps content in `FretMasterTheme(stageMode = settings.stageMode)`;
   - calls `KeepScreenOnIf(settings.stageMode, window)` to add/clear `FLAG_KEEP_SCREEN_ON`;
   - renders `FretMasterNavHost()`.
3. **`FretMasterNavHost()`**
   - creates `NavHostController` and a `PracticeTracker(PracticeLogStore(context))`;
   - installs a `NavController.OnDestinationChangedListener` calling `tracker.enter(route)`;
   - installs a lifecycle observer: `ON_RESUME → tracker.enter(currentRoute)`, `ON_STOP → tracker.commit()`;
   - disposes listeners and commits on teardown.
4. **Screen ViewModels** are obtained via `viewModel(factory = SomeViewModel.Factory(...))` from the `FretMasterApp` application context, receiving only the stores/repositories they need. ViewModels own players/recorders and release them in `onCleared()`; screens also use `DisposableEffect`/`LaunchedEffect` to stop audio or recording when leaving/backgrounding.

### State-management pattern

- Each ViewModel holds a private `MutableStateFlow<UiState>` and exposes `StateFlow<UiState>`; screens collect it and render.
- User actions call ViewModel functions (e.g. `setBpm`, `togglePlayback`, `submitChoice`); results flow back through state updates.
- One-off messages use `SharedFlow`/state message channels surfaced as snackbars (e.g. Transposer `_messages`).
- Errors are carried in UI state (`error: String`) or shown in snackbars/dialogs.

---

## 5. Navigation

Navigation uses `androidx.navigation.compose.NavHost` with string routes defined in `MainActivity.kt`. Start destination: `home`.

| Route | Arguments | Screen | Notes |
| --- | --- | --- | --- |
| `home` | — | `HomeScreen` | Navigates via `route` strings from `featureGroups`. |
| `transposer?offset={offset}&key={key}&songId={songId}` | `offset: Int = 0`, `key: String = ""`, `songId: Long = -1` | `TransposerScreen` | Deep-linked from Circle of Fifths (key), Songbook (songId), Scale Finder (key); offset applied via `LaunchedEffect`. |
| `tuner` | — | `TunerScreen` | |
| `scale_finder` | — | `ScaleFinderScreen` | Can navigate to Transposer with a suggested key. |
| `learner` | — | `LearnerScreen` | |
| `circle_of_fifths` | — | `CircleOfFifthsScreen` | Navigates to Transposer (`?key=`) and Scale Finder. |
| `metronome` | — | `MetronomeScreen` | |
| `drum_machine` | — | `DrumMachineScreen` | |
| `riff_recorder` | — | `RiffRecorderScreen` | Navigates to `slow_downer?take=<id>` and `fretboard_map?root=<pitch>&scale=<1|0>`. |
| `songbook` | — | `SongbookScreen` | Navigates to `transposer?songId=<id>` and `transposer`. |
| `slow_downer?take={take}` | `take: String = ""` | `SlowDownerScreen` | Optional recorded take ID; otherwise imports/picks audio. |
| `fretboard_map?root={root}&scale={scale}` | `root: Int = -1`, `scale: Int = 0` | `FretboardMapScreen` | `scale = 1` means minor; root optional. |
| `chord_finder` | — | `ReverseChordFinderScreen` | |
| `ear_training` | — | `EarTrainingScreen` | |
| `progress` | — | `ProgressScreen` | Opened from Home practice card. |

No Android App Links / external intent filters exist beyond the launcher activity. `FileProvider` (`${applicationId}.fileprovider`) exposes app-private riff files for sharing.

---

## 6. UI architecture and design system

### Theme (`ui/theme/`)

- `Color.kt` defines the Neon Stage tokens and gradient sweeps (`NeonSweep`, `PrimarySweep`).
- `Type.kt` loads bundled Chakra Petch (`res/font/chakra_petch_*.ttf`) into `FretMasterFont` and builds the Material 3 `Typography`.
- `Theme.kt` defines `FretMasterColorScheme` (dark), rounded `FretMasterShapes` (10/14/18/24/30 dp), and `LocalStageMode` (`staticCompositionLocalOf { false }`). In Stage mode the color scheme switches surface/background tokens to pure black.

### Shared components (`components/`)

| File | Role |
| --- | --- |
| `NeonKit.kt` | `NeonCard` glass container with gradient border, `NeonHairline`, `neonGlow`, shapes, drag handle. |
| `StudioComponents.kt` | `StudioScreen` page shell (top bar, back tile, actions, snackbar host, background), `StudioPanel`, `StudioHeroPanel`, `StudioIconButton`, `StudioPillButton`, `StudioTextField`, `StudioChip`, `SegmentedTabs`. |
| `AnimatedBackground.kt` | Infinite 52 s canvas background: gradient light pools, beams, drifting cloud bands, dust motes. Skipped in Stage mode. |
| `NeonGuitarHero.kt` | Home hero stage: four local instrument sprites (electric guitar, acoustic guitar, bass, ukulele) loaded via Coil `SubcomposeAsyncImage`, spotlight/ambient clocks, clouds, ribbons, motes, entrance animation, wordmark, tagline and trust chips (`HeroStat`). |
| `HeroStage.kt` | Older hero implementation, **currently unused**. |
| `FeatureCard.kt` | `featureGroups` / `features` data (13 tools), `FeatureGroup`, `FeatureItem`, press-animated `FeatureCard` with 50 dp gradient tile + `ToolGlyph` + arrow, `FeatureSectionHeader`. |
| `ToolGlyphs.kt` | 13 bespoke Canvas glyphs keyed by route (`transposer`, `songbook`, `tuner`, `scale_finder`, `metronome`, `drum_machine`, `riff_recorder`, `slow_downer`, `fretboard_map`, `chord_finder`, `ear_training`, `learner`, `circle_of_fifths`). |
| `FretboardCanvas.kt` | Shared guitar neck drawing + tap handling; `FretMark`, `FretMarkKind` (ROOT, NOTE, SELECTED, CORRECT, WRONG, GHOST); supports left-handed mirroring. Used by Fretboard Map, Reverse Chord Finder, Ear Training. |
| `ChordDiagram.kt` | Canvas chord diagram with computed base fret, nut, barre bars, open/mute markers, finger dots; left-handed mirroring; semantics description. |
| `PermissionHelper.kt` | Microphone permission state, rationale dialog and launcher helpers used by Tuner, Scale Finder and Riff Recorder. |

### Rendering / performance choices

- Hero, background and pitch needle animations read animated values inside `Canvas` draw scopes or `graphicsLayer` blocks to avoid per-frame recomposition.
- Large scrollable lists are simple `Column`/`LazyColumn` compositions sized for their bounded content (home has 13 cards; chord libraries use grids/lists).
- Instrument artwork and fonts are bundled; no network images or fonts are loaded at runtime.

### Cross-cutting UI modes

- **Stage mode:** screens read `LocalStageMode` to replace `AnimatedBackground` with solid black (`StudioScreen` and `HomeScreen`), and `MainActivity` keeps the screen awake. `FretMasterTheme` also adjusts surface colours.
- **Left-handed mode:** screens read `settings.leftHanded` and pass it to `FretboardCanvas`/`ChordDiagram` to mirror string orientation; text labels stay upright.
- **A4 pitch:** `SettingsStore` StateFlow drives Tuner and reference-tone frequency calculations.

---

## 7. Audio subsystem (`audio/`)

### Shared infrastructure

- **`AudioFocusGuard`** — encapsulates one `AudioFocusRequest` (media/music attributes) plus `ACTION_AUDIO_BECOMING_NOISY` receiver. Exposes `onFocusLost` and `onBecomingNoisy`; ViewModels pause/stop playback or recording when focus is taken or headphones disconnect. Currently used by **Metronome, Drum Machine, Riff Recorder and Slow Downer**; each owns its own guard.
- **`AudioRecorder`** — `AudioRecord` PCM16 mono capture as a coroutine `Flow<ShortArray>`; prefers `MediaRecorder.AudioSource.UNPROCESSED` (falls back to `VOICE_RECOGNITION`, `MIC`) so tuner sustain isn't flattened. Used by Tuner and Scale Finder.
- **`PermissionHelper`** (in `components/`) — `RECORD_AUDIO` permission/rationale handling.

### Tuner pipeline

```
AudioRecorder (UNPROCESSED, hop windows)
   → rolling buffer in TunerViewModel
   → PitchDetector (YIN: cumulative-mean-normalised difference, clarity filter)
   → TunerTracker (string lock/vote, median smoothing, in-tune votes, silence staleness, tuned-set)
   → computeTunerReading() in TunerProcessor (cents vs. target string with A4 scaling, status, color band)
   → TunerUiState → TunerScreen (needle, readout, pegs, waveform)
```

- **`PitchDetector`** returns `PitchResult(frequency, midi, noteName, clarity)`; YIN avoids octave errors on guitar fundamentals that are weaker than harmonics.
- **`TunerTracker`** is Android-free and unit-tested (`TunerTrackerTest`, `TunerPipelineTest`, `TunerProcessorTest`).
- **`ReferenceTonePlayer`** synthesizes reference pitches; while a reference tone is playing, the tuner drops incoming buffers so it does not "hear" the phone.
- Tuner instrumentation and tuning work is intentionally frozen until validated on a real guitar.

### Voice-range / Scale Finder pipeline

```
AudioRecorder → PitchDetector → VoiceRangeTracker (min/max, comfortable range, auto-finish rules)
   → ScaleFinderViewModel (live notes, progress, short-sample guards)
   → classifyVoiceType() from data/model/VoiceType.kt
   → SettingsStore.setVocalRange(low, high)  →  Circle of Fifths capo matcher
```

`VoiceRangeTracker` is pure and unit-tested. Results drive the Scale Finder result UI and the Circle of Fifths capo/key fit (`CapoFit` in `music/KeyTheory.kt`).

### Metronome

- **`MetronomeEngine`** schedules click playback on an audio thread with precise beat timing and handles accents/subdivisions; **`ClickTrack`** provides click-track helpers; click samples are bundled in `res/raw/click_*.wav` (CC0 sources documented in `THIRD_PARTY_NOTICES.md`).
- **`MetronomeViewModel`** owns BPM (20–300), time signature, subdivision, click sound, accent/regular volumes, haptic accent, tap tempo (2 s session reset), presets (`PresetStore`), and persists settings through `SettingsStore` (debounced while dragging sliders). `MetronomeScreen` renders beat orbit, measure counter, controls, settings cards and presets sheet.

### Drum machine

- **`DrumKitSynth`** synthesizes the six voices (Kick, Snare, Closed hat, Open hat, Clap, Low tom) into PCM buffers.
- **`DrumMachineEngine`** sequences a 16-step pattern at 40–220 BPM with per-voice playback and looping.
- **`DrumPatternRenderer`** renders a pattern to PCM for baking jam drums into recorded riffs (tested in `DrumPatternRendererTest`).
- **`music/DrumPattern.kt`** holds the immutable 16-step pattern model, bitmask encode/decode, and 10 presets (Rock, Pop, Dance, Disco, Funk, Blues, Reggae, Metal, Hip hop, Ballad).
- **`DrumPatternStore`** persists the custom groove; the Riff Recorder reads the saved pattern via the repository/store.

### Riff recorder, player, analysis, export

```
RiffRecorderViewModel
  ├─ count-in / jam drum scheduling (DrumMachineEngine / DrumPatternRenderer)
  ├─ RiffRecorder (AudioRecord PCM16 mono → WavCodec streaming WAV in filesDir/riffs)
  ├─ RiffRepository (list/delete takes, duration via WavCodec.durationMsOf)
  ├─ RiffAnalyzer.analyze(samples) → RiffAnalysis (key, bpm, cents) → RiffAnalysisStore
  ├─ RiffPlayer (MediaPlayer playback of takes)
  └─ RiffExport: share via FileProvider, save to Music/FretMaster via MediaStore (API 29+)
```

- **`WavCodec`** writes/patches 44-byte RIFF headers and parses durations; supports processing helpers with tests (`WavCodecTest`, `WavCodecProcessingTest`).
- **`RiffAnalyzer`** (pure Kotlin) down-samples to ~8.8 kHz, computes a chroma profile, matches Krumhansl–Kessler major/minor profiles for key, estimates tempo and tuning cents; deliberately returns nulls for low-confidence/noisy input. Tested with synthetic tones.
- Takes live in app-private `filesDir/riffs`; UI shows analysis chips, Slow Downer/Fretboard links, share/save/delete actions.

### Slow Downer

- **`SlowDownPlayer`** wraps `MediaPlayer` + `PlaybackParams`: separate speed (`setSpeed` 0.5–2.0) and pitch ratio (`setPitch` 2^(st/12)), looping, seek, duration/position, completion callback, prepared-state guard, and boolean success returns so ViewModel can surface device errors.
- **`PracticeSpeed.kt`** defines `MIN/MAX_PRACTICE_SPEED`, sanitizers, `pitchFactorForSemitones`, formatting (`formatPracticeSpeed`, `formatPitchSemitones`, chip formatters).
- **`SlowDownViewModel`** handles loading a riff take or a `content://`/`file://` URI (resolving display name via `OpenableColumns`), auto-play on prepared, play/pause with `AudioFocusGuard`, ticker coroutine for position, speed/pitch state, loop toggle, reset, and error messages.
- Current implementation relies on native MediaPlayer time-stretch quality; a Media3/DSP fallback is a possible future upgrade if real-device quality is insufficient.

### Synth players

- **`NotePlayer`**, **`ChordPlayer`**, **`ReferenceTonePlayer`** generate PCM tones/chords on `AudioTrack` for ear training, chord lessons, chord finder, scale playback, tuner reference tones and Circle of Fifths progressions.
- These short-lived synth players stop audio from the screen/ViewModel disposal paths and `onCleared()`; only the four sustained playback/recording features listed above currently acquire `AudioFocusGuard`.

---

## 8. Music theory and domain logic (`music/`)

| File | Contents |
| --- | --- |
| `MusicTheory.kt` | Note names/flats, `Notation` (SHARP/FLAT/SMART), note/chord transposition, MIDI↔frequency, interval helpers. |
| `ChordParser.kt` | Conservative chord-token validation (`isChordToken`, `isChordLine`), slash-bass parsing (`parseChord`), `transposeChord`, line-preserving chart transposition. |
| `ChordLibrary.kt` | Guitar chord categories/shapes (18 categories incl. Basic, Slash, Minor, Barre, Power 5, 7ths, 9ths, 6th, Suspended, Add 9, 7sus4, Diminished, Half-Diminished, Augmented). |
| `UkuleleChordLibrary.kt` | Ukulele categories/shapes (10 categories) and `chordCategoriesFor(instrument)`. |
| `ChordRecognizer.kt` | Names a set of fretted positions: best match + alternatives, root/bass/slash naming, confidence/no-standard-name handling. |
| `ScaleLibrary.kt` | 10 scale definitions (intervals, names, short names). |
| `Fretboard.kt` | Standard guitar tuning model, position→MIDI/note mapping, lowest root lookup. |
| `KeyTheory.kt` | 12 circle keys (signatures, flats preference), relative keys, diatonic chords with roman numerals, major/minor progression lists, `CapoFit` matcher using vocal range and easy shape keys. |
| `EarTraining.kt` | Interval list, chord-quality list, root-MIDI helpers, question helpers. |
| `DrumPattern.kt` | 16-step pattern model, voices, presets. |
| `RiffAnalyzer.kt` | Offline key/tempo/tuning analysis (mono PCM, pure Kotlin). |
| `PracticeSpeed.kt` | Slow Downer speed/pitch limits, sanitizers, semitone factor, display formatting. |
| `PracticeStats.kt` | Pure aggregation of practice sessions: 7-day buckets, streak rules, per-tool totals, formatting minutes. |

Domain logic is kept free of Android types where possible so it is directly unit-testable.

---

## 9. Data layer

### SQLDelight — songs

- Schema: `app/src/main/sqldelight/com/fretmaster/data/db/Song.sq`
  - Table `Song(id INTEGER PK AUTOINCREMENT, title TEXT, content TEXT, offset_value INTEGER, notation TEXT, created_at INTEGER)`
  - Queries: `getAll`, `getById`, `searchByTitle`, `insert`, `lastInsertId`, `update`, `delete`, `deleteAll`.
- Runtime: `DatabaseHelper` lazily creates `AndroidSqliteDriver(FretMasterDatabase.Schema, context, "fretmaster.db")`.
- Repository: `SongRepository` wraps queries on `Dispatchers.IO`; used by Transposer and Songbook ViewModels (cached in `SongbookViewModel`/Transposer state).

### SharedPreferences/JSON stores

| Store | Backing | Used by |
| --- | --- | --- |
| `SettingsStore` | SharedPreferences `"app_settings"` + `StateFlow<AppSettings>` | A4, chord instrument, metronome settings, left-handed, stage mode, vocal range. |
| `PresetStore` | SharedPreferences JSON list of `MetronomePreset` | Metronome presets. |
| `DrumPatternStore` | SharedPreferences JSON/masks | Saved custom drum groove (also read for Riff jam drums). |
| `DraftStore` | SharedPreferences JSON `TransposerDraft` | Home continue card + Transposer draft autosave. |
| `SetlistStore` | SharedPreferences JSON (`"song_setlists"`) | Songbook setlists (list of IDs referencing `Song`). |
| `FavouriteStore` | SharedPreferences JSON/set | Chord Lessons favourites per instrument. |
| `RiffAnalysisStore` | SharedPreferences JSON keyed by file | Riff analysis cache. |
| `PracticeLogStore` | SharedPreferences JSON (`"practice_log"`, `sessions_v1`, max 2000 entries) | Practice history. |
| `PracticeTracker` | In-memory timer + `PracticeLogStore` | Logs ≥30 s visits per tool route; maps routes to labels. |

### Files

- **`RiffRepository`** stores WAV takes under `filesDir/riffs/riff_yyyyMMdd_HHmmss[_n].wav` (app-private, no storage permission), lists them with duration/analysis, deletes files and analysis entries.
- **`RiffExport`**: share via `FileProvider` (`res/xml/file_paths.xml`), save to `Downloads`/`Music/FretMaster` via `MediaStore.Audio.Media` on API 29+.
- `allowBackup="true"` in manifest, with no custom backup rules.

### Security / permissions

- `RECORD_AUDIO` — requested at use with rationale; released when backgrounded/leaving.
- `INTERNET` — currently declared in manifest but unused by code; contradicts offline positioning; remove before release.
- Imported audio uses the system document picker (SAF) with temporary URI permission; no broad storage permissions.
- FileProvider is non-exported with grant-URI permissions for sharing riff WAVs.

---

## 10. Screen-by-screen implementation map

| Feature | Screen | ViewModel | Domain/audio dependencies | Persistence |
| --- | --- | --- | --- | --- |
| Home | `ui/home/HomeScreen.kt` | — (uses `SettingsStore`, `DraftStore`, `PracticeLogStore` directly + lifecycle observer) | `computePracticeStats`, `NeonGuitarHero`, `FeatureCard` | Reads draft/settings/practice log |
| Transposer | `ui/transposer/TransposerScreen.kt` | `TransposerViewModel` | `ChordParser`, `MusicTheory` | `SongRepository`, `DraftStore` |
| Songbook | `ui/songbook/SongbookScreen.kt` | `SongbookViewModel` | `SongRepository`, `SetlistStore` | SQL + SharedPreferences |
| Tuner | `ui/tuner/TunerScreen.kt` | `TunerViewModel` | `AudioRecorder`, `PitchDetector`, `TunerTracker`, `TunerProcessor`, `ReferenceTonePlayer`, `SettingsStore.a4` | `SettingsStore` |
| Scale Finder | `ui/scale/ScaleFinderScreen.kt` | `ScaleFinderViewModel` | `AudioRecorder`, `PitchDetector`, `VoiceRangeTracker`, `VoiceType`, `SettingsStore` | Vocal range in `SettingsStore` |
| Metronome | `ui/metronome/MetronomeScreen.kt` | `MetronomeViewModel` | `MetronomeEngine`, `SettingsStore.metronome`, `PresetStore` | Settings + presets |
| Drum Machine | `ui/drums/DrumMachineScreen.kt` | `DrumMachineViewModel` | `DrumMachineEngine`, `DrumKitSynth`, `DrumPattern` presets, `DrumPatternStore` | Saved groove |
| Riff Recorder | `ui/riffs/RiffRecorderScreen.kt` + `RiffExport.kt` | `RiffRecorderViewModel` | `RiffRecorder`, `WavCodec`, `RiffRepository`, `RiffPlayer`, `RiffAnalyzer`, `DrumPatternRenderer`, `AudioFocusGuard` | WAV files + analysis + pattern store |
| Slow Downer | `ui/slowdown/SlowDownerScreen.kt` | `SlowDownViewModel` | `SlowDownPlayer`, `PracticeSpeed`, `RiffRepository`, `AudioFocusGuard` | None (session state) |
| Fretboard Map | `ui/fretboard/FretboardMapScreen.kt` | `ScaleMapViewModel` | `ScaleLibrary`, `Fretboard`, `FretboardCanvas`, `NotePlayer`; screen reads `SettingsStore.leftHanded` | Settings |
| Reverse Chord Finder | `ui/fretboard/ChordFinderScreen.kt` | `ChordFinderViewModel` | `ChordRecognizer`, `FretboardCanvas`, `ChordPlayer` | None |
| Ear Training | `ui/fretboard/EarTrainingScreen.kt` | `EarTrainingViewModel` | `EarTraining` data, `NotePlayer`/`ChordPlayer`, `FretboardCanvas` | None |
| Chord Lessons | `ui/learner/LearnerScreen.kt` | `LearnerViewModel` | `ChordLibrary`/`UkuleleChordLibrary`, `ChordDiagram`, `ChordPlayer`, `FavouriteStore`, `SettingsStore` | Favourites + instrument pref |
| Circle of Fifths | `ui/circle/CircleOfFifthsScreen.kt` | `CircleOfFifthsViewModel` | `KeyTheory`, `ChordPlayer`, `SettingsStore` vocal range | Settings |
| Progress | `ui/progress/ProgressScreen.kt` | — (computes from `PracticeLogStore`) | `PracticeStats` | Practice log |
| Settings sheet | `ui/settings/SettingsSheet.kt` | — | `SettingsStore` | App settings |

Most screens use `StudioScreen` for the shared header/background shell and `StudioPanel`/`StudioHeroPanel` for content grouping.

---

## 11. Practice tracking flow

1. `MainActivity` creates `PracticeTracker(PracticeLogStore(context))`.
2. Every navigation change calls `tracker.enter(route)`; `practiceToolForRoute` maps tool routes to display labels (query strings stripped); non-tool routes return null.
3. Entering a new destination commits the previous session; sessions shorter than 30 s are ignored.
4. Lifecycle `ON_STOP` commits current session; `ON_RESUME` re-enters the current route.
5. `PracticeLogStore` appends JSON entries (`tool`, `startedAt`, `durationMs`), trimming to 2000.
6. `computePracticeStats` aggregates by local date and tool: 7-day window, streak (today if present, otherwise yesterday, walking backwards), weekly/total minutes, per-tool totals.
7. Home summary card and `ProgressScreen` render the computed stats; Home reloads on `ON_RESUME`.

---

## 12. Testing strategy

All tests are JVM unit tests under `app/src/test/java/com/fretmaster/` (22 files, ~1.75k lines; 158 tests in 23 result suites).

| Area | Test files |
| --- | --- |
| Pitch / tuner | `PitchDetectorTest`, `TunerPipelineTest`, `TunerProcessorTest`, `TunerTrackerTest` |
| Voice range | `VoiceRangeTrackerTest`, `VoiceTypeTest` |
| WAV / audio rendering | `WavCodecTest`, `WavCodecProcessingTest`, `DrumPatternRendererTest` |
| Music theory / chords / scales | `MusicTheoryTest`, `ChordLibraryTest`, `ChordRecognizerTest`, `KeyTheoryTest`, `ScaleLibraryTest`, `EarTrainingTest`, `FretboardTest` |
| Drums | `DrumPatternTest` |
| Riff analysis | `RiffAnalyzerTest` |
| Practice | `PracticeSpeedTest`, `PracticeStatsTest` |
| Metronome | `MetronomeSettingsTest` |
| Learner state | `LearnerStateTest` |

Guidelines:
- Prefer extracting new logic into pure Kotlin classes in `music/` or `audio/` so it can be unit-tested without Android.
- Run `.\gradlew.bat :app:testDebugUnitTest --console=plain`; expected current baseline is **158 tests, 0 failures**.
- No instrumented/Compose UI tests exist yet; UI verification has been done manually on an emulator/device with screenshots, `uiautomator dump`, and logcat crash checks.

---

## 13. Build, release and technical debt

### Build
- `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain`
- Debug APK: `app\build\outputs\apk\debug\app-debug.apk` (copied to `C:\Users\msi\Desktop\FretMaster.apk` for install convenience).
- Generated SQLDelight interface runs in `:app:generateDebugFretMasterDatabaseInterface`.
- Gradle prints AGP 9 deprecation warnings due to legacy flags in `gradle.properties` (e.g. `android.newDsl=false`, `android.builtInKotlin=false`) and obsolete variant API usage in the SQLDelight/AGP integration.

### Release gaps
- No signing config/keystore; release APK has not been produced or validated with R8.
- `proguard-rules.pro` is minimal; SQLDelight/Compose/Coil keep behavior under R8 is unverified.
- `INTERNET` permission and unused `ui-text-google-fonts` dependency remain in the build.
- `coil-gif` is declared; hero uses static PNG drawables only (Coil used for local drawable requests + crossfade).
- No versioning strategy/migration plan beyond `versionCode = 1`.

### Known dead / legacy code
- `components/HeroStage.kt` (554 lines) is not referenced; `NeonGuitarHero.kt` is the active hero.
- `navigation/NavGraph.kt`'s `Screen` sealed class is not referenced; routes live as strings in `MainActivity.kt`.
- Legacy colour aliases in `ui/theme/Color.kt` (`BrassGold`, `FretGreen`, etc.) retained for older screens.
- Several hardcoded English strings across screens; no string resources/localization layer.

### Architecture-level risks / possible improvements
- **Data durability:** local-only storage with no export/import; `allowBackup=true` but no explicit backup rules for riffs/settings.
- **DB evolution:** SQLDelight schema has no migration files beyond the single `Song` schema; future schema changes need migrations/version handling.
- **Slow Downer quality:** relies on `MediaPlayer` `PlaybackParams`; device-dependent time-stretch artifacts at extreme settings. Media3 ExoPlayer/DSP is the likely fallback.
- **Tuner validation:** algorithm is unit-tested with synthetic signals, but real-guitar timbre/octave behavior still needs hardware validation.
- **Manual DI and large ViewModels:** wiring is straightforward but verbose; some ViewModels combine timers, permission errors, persistence and audio ownership.
- **Testing gap:** no UI/integration tests; audio/lifecycle regressions rely on manual QA.
- **Permissions:** remove `INTERNET` to align the manifest with the offline product promise.
- **Audio session cleanup:** correctness depends on every ViewModel/screen stopping players in `onCleared`/disposal; new screens should follow the existing `AudioFocusGuard` + cleanup pattern.

---

## 14. Extension guide

### Add a new home tool
1. Add a `FeatureItem` (title, description, accent, route) to the right `FeatureGroup` in `components/FeatureCard.kt`.
2. Add the route composable to `FretMasterNavHost` in `MainActivity.kt` and, if it should be tracked, add the route→label mapping in `PracticeTracker.kt`.
3. Add a glyph branch and draw function in `components/ToolGlyphs.kt` keyed by the route.
4. Build the screen with `StudioScreen` + `StudioPanel`/`NeonCard`; create a ViewModel exposing `StateFlow<UiState>`; collect settings/stores via the `FretMasterApp` factory pattern.
5. If the tool has audio: use `AudioFocusGuard`, release resources in `onCleared()`/dispose, request mic via `PermissionHelper`, and respect `LocalStageMode`/`leftHanded`.
6. Add pure-Kotlin unit tests for new domain logic and keep the suite green (`.\gradlew.bat :app:testDebugUnitTest`).

### Add a pure music feature
- Put theory/parsing/analysis in `music/` with no Android imports; expose data classes and pure functions; add tests under `app/src/test/java/com/fretmaster/music/`.
- Persist small state through a new `SharedPreferences` store in `data/repository/` following existing JSON patterns; use SQLDelight only for relational/large datasets.

### Add a playback source
- Wrap `MediaPlayer`/`AudioTrack` in an `audio/` class that owns its lifecycle and exposes non-throwing boolean/result methods.
- Gate playback with `AudioFocusGuard`, keep a coroutine ticker in the ViewModel for position, and handle completion/error callbacks into `StateFlow`.
