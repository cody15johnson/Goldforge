# Goldforge Headless Worker (`forge-worker`)

Minimal Goldforge-owned proof module that initializes the Forge engine, rules, and AI without
Forge's desktop application, runs one genuine two- or four-player AI-vs-AI Commander game, and
returns a structured JSON result.

This module is an additive M0.5 proof. It supports exactly two or four complete player seats; it
does not implement arbitrary player counts, a worker pool, multiple jobs per instance,
concurrency support, retries, persistence, a web API, UI integration, telemetry, or performance
tuning. Each `HeadlessWorker` instance accepts exactly one execution; the class does not enforce a
JVM-wide single-job restriction, and separate worker JVMs are the intended isolation boundary.
No Forge source under `forge-core`, `forge-game`, `forge-ai`, or `forge-gui` was modified. The
result schema remains `goldforge.worker.result.v1`: two-player JSON is unchanged, and four-player
JSON adds optional seat-3/4 profile and deck fields only.

## Module and build

- Artifact: `forge:forge-worker` (`forge-worker/pom.xml`), added to the reactor root `pom.xml`
  after `forge-ai`.
- Runtime dependency: `forge-ai` (transitively `forge-game` and `forge-core` only).
- Test dependency: TestNG 7.10.2 (`test` scope).
- Deliberately absent: `forge-gui`, `forge-gui-desktop`, `forge-gui-mobile`, Swing, AWT,
  JavaFX, audio, image, and desktop services. No new external runtime dependencies were added.
- Name deviation: `forge-worker` was chosen because the proof lives in its own additive reactor
  module rather than inside a Forge application/UI module; no existing architecture decision
  mandated another name.

Local validation environment used for this proof:

- Windows 11 (10.0, amd64)
- BellSoft LibericaJDK 17 (`java.version` 17.0.21.1)
- Apache Maven 3.9.16
- Forge engine baseline commit: `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633` (`develop`)

Commands used (Maven was run offline against the local repository):

```powershell
# Clean build and run the complete forge-worker test suite (also builds reactor dependencies)
mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false

# Compile and run without clean
mvn -o -pl forge-worker -am test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false

# Narrow bootstrap tests
mvn -o -pl forge-worker -am test -Dtest=HeadlessBootstrapTest -Dsurefire.failIfNoSpecifiedTests=false
```

`mvn install` was not available offline because `maven-install-plugin:3.0.1` is not present in the
local repository. `-pl forge-worker -am` builds the required reactor modules in place. The clean
test build rebuilt `forge-parent`, `forge-core`, `forge-game`, `forge-ai`, and `forge-worker` and
passed.

## Single-request CLI contract

Entry point: `goldforge.worker.GoldforgeWorkerCli`

```text
Usage: goldforge-worker --job-id ID --resources DIR --deck1 FILE --profile1 NAME
                        --deck2 FILE --profile2 NAME --seed LONG
                        [--deck3 FILE --profile3 NAME --deck4 FILE --profile4 NAME]
                        [--timeout-ms MILLIS] [--mulligan RULE] [--output FILE] [--verbose]
```

Two-player and four-player CLI examples (the four-player example uses the M0.5.2 fixtures and
seed `2001`):

```powershell
java -Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633 `
  -cp "<worker runtime classpath>" goldforge.worker.GoldforgeWorkerCli `
  --job-id goldforge-two-player --resources forge-gui/res `
  --deck1 "forge-gui/res/quest/commanderprecons/Adaptive Enchantment [C18] [2018].dck" --profile1 Default `
  --deck2 "forge-gui/res/quest/commanderprecons/Vampiric Bloodlust [C17] [2017].dck" --profile2 Hard `
  --seed 1001 --timeout-ms 300000

java -Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633 `
  -cp "<worker runtime classpath>" goldforge.worker.GoldforgeWorkerCli `
  --job-id goldforge-four-player --resources forge-gui/res `
  --deck1 "forge-gui/res/quest/commanderprecons/Abzan Armor [TDC] [2025].dck" --profile1 Default `
  --deck2 "forge-gui/res/quest/commanderprecons/Adaptive Enchantment [C18] [2018].dck" --profile2 Default `
  --deck3 "forge-gui/res/quest/commanderprecons/Ahoy Mateys [LCC] [2023].dck" --profile3 Default `
  --deck4 "forge-gui/res/quest/commanderprecons/Animated Army [BLC] [2024].dck" --profile4 Default `
  --seed 2001 --timeout-ms 300000
```

### Input

All inputs are explicit; the worker never invents a seed or AI profile.

| Option | Required | Meaning |
|---|---|---|
| `--job-id ID` | yes | Caller-supplied job identifier echoed in the result. |
| `--resources DIR` | yes | Forge resource root, normally `forge-gui/res`; read only, never modified. |
| `--deck1 FILE` | yes | Player 1 Commander deck file (`.dck`). |
| `--profile1 NAME` | yes | Player 1 AI profile file name without `.ai` (for example `Default`). |
| `--deck2 FILE` | yes | Player 2 Commander deck file (`.dck`). |
| `--profile2 NAME` | yes | Player 2 AI profile file name without `.ai` (for example `Hard`). |
| `--deck3 FILE` | four-player only | Player 3 Commander deck file (`.dck`); all four seat-3/4 options are required together. |
| `--profile3 NAME` | four-player only | Player 3 AI profile file name without `.ai`; all four seat-3/4 options are required together. |
| `--deck4 FILE` | four-player only | Player 4 Commander deck file (`.dck`); all four seat-3/4 options are required together. |
| `--profile4 NAME` | four-player only | Player 4 AI profile file name without `.ai`; all four seat-3/4 options are required together. |
| `--seed LONG` | yes | Explicit 64-bit seed installed on the worker thread's `MyRandom` stream before bootstrap, deck resolution, or game execution. |
| `--timeout-ms N` | no | End-to-end job deadline in milliseconds; default `300000`; must be greater than zero. One deadline covers manifest validation, deck reading/hashing/parsing, bootstrap, deck resolution/legality, match execution, and result construction where practical. |
| `--mulligan RULE` | no | `Original`, `Paris`, `Vancouver`, `London`, or `Houston`; default `London`. |
| `--output FILE` | no | Write the JSON result to `FILE` (parent directories created); otherwise write to stdout. |
| `--verbose` | no | Forward captured Forge engine `System.out`/`System.err` diagnostics to stderr. |
| `--help`, `-h` | no | Print usage to stdout and exit 0. |

Options accept either `--option value` or `--option=value`; positional arguments and unknown
options are rejected as invalid input. Every value-taking option may be supplied at most once:
duplicate occurrences (for example `--deck3 first.dck --deck3 second.dck`, repeated `--seed`, or
mixed `--seed=1 --seed=2` forms) are rejected before game execution with `INVALID_INPUT` / exit
`2` and `error.category=invalid-argument` (`duplicate option: --<name>`), never silently resolved
to the first or last value.

**Seat-count validation (2 or 4 only):**

- `--deck1`, `--deck2`, `--profile1`, and `--profile2` are always required. When no seat-3/4
  options are present, the request has exactly two players.
- `--deck3`, `--profile3`, `--deck4`, and `--profile4` are all-or-nothing. All four must be present
  and non-blank for a four-player request. A three-player request, incomplete player 3 or player 4
  configuration, player 4 without player 3, missing value, or blank value is rejected before game
  execution with `INVALID_INPUT` / exit `2` (typically `error.category=missing-argument`).
- Unknown options (for example `--deck5` or `--profile5`) are rejected with `INVALID_INPUT` / exit
  `2` and `error.category=unknown-option`. The CLI parser enforces these rules before manifest
  validation, deck reading, bootstrap, or game execution; `WorkerRequest` also rejects incomplete
  seat pairs when constructed directly.
- `--help` / `-h` prints usage and exits `0`; usage lists the optional four-player seat flags and
  the exact 2-or-4 rule. `--help` does not require other options.

### Output

Exactly one JSON document, schema `goldforge.worker.result.v1`, is emitted to stdout or to
`--output`. Forge engine diagnostics are captured while the worker runs and are not allowed to
pollute stdout; they are only forwarded to stderr when `--verbose` is specified. When `--output`
is used stdout stays empty on success/failure (unless writing the output file itself fails, in
which case a structured `output-write-failure` result is written to stdout).

Top-level fields include:

- `schema`, `status`, `completed`, `exit_code`, `termination_reason`
- `job_id`, `seed`, `game_type` (`Commander`), `player_count` (`2` or `4`), `mulligan`, `timeout_ms`
- `ai_profiles.player1`, `ai_profiles.player2`; `ai_profiles.player3` and `ai_profiles.player4`
  are present only for four-player results
- `decks.deck1`/`decks.deck2`; `decks.deck3` and `decks.deck4` are present only for four-player
  results. Each seat object has normalized path, SHA-256, deck name, main/sideboard card counts,
  commander names
- `resources`: root, `ok`, `missing_required`, `missing_optional`, and per-resource entries
- `bootstrap`: duration, available profiles, warnings
- `game` (only on completed games): `completion_status`, `classification` (`WIN`/`DRAW`), `draw`,
  `winner` (`player_index` 1–4, `player_name`; null for a draw), `win_condition`, `turn_count`
  (Forge raw `GameOutcome.getLastTurnNumber()`), `life_delta`, `starting_life` (40 for every
  Commander seat), `player_outcomes` (all seats in seat order), `play_duration_ms`
- `error` (`category`, `message`, `exception`; null on completion)
- `warnings`: missing optional resource warnings
- `engine`: revision, version, Java/OS details. Revision is taken from
  `-Dgoldforge.engineRevision=<value>` when supplied; otherwise `BuildInfo.getVersionString()`
  is used (the local classpath build reports `GIT`, so the proof passes the baseline SHA).
- `duration_ms`: total wall time for the request

**Schema compatibility:** the schema stays `goldforge.worker.result.v1`. For a two-player request
the JSON shape is unchanged: `player_count=2`, `ai_profiles` contains only `player1`/`player2`,
and `decks` contains only `deck1`/`deck2`; no seat-3/4 fields are emitted. For a four-player
request `player_count=4` and `ai_profiles`/`decks` additionally contain `player3`/`player4` and
`deck3`/`deck4` (including on failures that carry a parsed four-player request). All seat data is
normalized to pod order and every seat is validated for 40 starting life. Winner index/name is
mapped across all requested seats; a four-player win by player 1, 2, 3, or 4 reports that seat
index and its `Ai(<n>)-<deck name>` name, and a draw reports `winner: null`.

For CLI input failures, `player_count` is inferred conservatively from the supplied option names:
`4` when any seat-3/4 option (`--deck3`, `--profile3`, `--deck4`, `--profile4`) was supplied, `2`
when all four seat-1/2 options were supplied without seat-3/4 options, and `null` when the request
is incomplete or ambiguous. A malformed inferred four-player request emits the null seat-3/4
profile/deck fields; a malformed inferred two-player request keeps the two-seat shape; an unknown
`player_count` emits no seat-3/4 fields. Successful two- and four-player result shapes and values
are unchanged.

Abridged four-player JSON shape (resource entry arrays and some fields omitted for brevity):

```json
{
  "schema": "goldforge.worker.result.v1",
  "status": "COMPLETED",
  "completed": true,
  "exit_code": 0,
  "termination_reason": "AllOpponentsLost",
  "job_id": "m052-four-player-run-1",
  "seed": 2001,
  "game_type": "Commander",
  "player_count": 4,
  "mulligan": "London",
  "timeout_ms": 300000,
  "ai_profiles": {
    "player1": "Default",
    "player2": "Default",
    "player3": "Default",
    "player4": "Default"
  },
  "decks": {
    "deck1": {"path": "...Abzan Armor [TDC] [2025].dck", "sha256": "03412144...b8903", "name": "Abzan Armor [TDC] [2025]", "main_card_count": 99, "sideboard_card_count": 0, "commanders": ["Felothar the Steadfast"]},
    "deck2": {"path": "...Adaptive Enchantment [C18] [2018].dck", "sha256": "a7553f18...b1821b", "name": "Adaptive Enchantment [C18] [2018]", "main_card_count": 99, "sideboard_card_count": 0, "commanders": ["Estrid, the Masked"]},
    "deck3": {"path": "...Ahoy Mateys [LCC] [2023].dck", "sha256": "a9f79c6a...6a6c98", "name": "Ahoy Mateys [LCC] [2023]", "main_card_count": 99, "sideboard_card_count": 0, "commanders": ["Admiral Brass, Unsinkable"]},
    "deck4": {"path": "...Animated Army [BLC] [2024].dck", "sha256": "5e7ed7f8...75f238f", "name": "Animated Army [BLC] [2024]", "main_card_count": 99, "sideboard_card_count": 0, "commanders": ["Bello, Bard of the Brambles"]}
  },
  "resources": {"root": "...forge-gui/res", "ok": true, "missing_required": [], "missing_optional": [], "entries": []},
  "bootstrap": {"duration_ms": 8463, "available_profiles": ["Cautious", "Default", "Experimental", "Hard", "Hardest", "Reckless"], "warnings": []},
  "game": {
    "completion_status": "COMPLETED",
    "classification": "WIN",
    "draw": false,
    "winner": {"player_index": 3, "player_name": "Ai(3)-Ahoy Mateys [LCC] [2023]"},
    "win_condition": "AllOpponentsLost",
    "turn_count": 46,
    "life_delta": 68,
    "starting_life": 40,
    "player_outcomes": [
      "Ai(1)-Abzan Armor [TDC] [2025] has lost because life total reached 0",
      "Ai(2)-Adaptive Enchantment [C18] [2018] has lost because life total reached 0",
      "Ai(3)-Ahoy Mateys [LCC] [2023] has won because all opponents have lost",
      "Ai(4)-Animated Army [BLC] [2024] has lost because life total reached 0"
    ],
    "play_duration_ms": 44565
  },
  "error": null,
  "warnings": [],
  "engine": {"revision": "fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633", "version": "GIT", "java_version": "17.0.21.1", "os_name": "Windows 11", "os_version": "10.0", "os_arch": "amd64"},
  "duration_ms": 53984
}
```

### Exit codes and status classification

| Status | Exit code | Meaning |
|---|---:|---|
| `COMPLETED` | 0 | Game reached a genuine terminal win/draw outcome. This is the only completed status. |
| `INVALID_INPUT` | 2 | CLI/request error, missing/malformed/illegal Commander deck, or unknown AI profile. |
| `INIT_FAILURE` | 3 | Missing required resources, invalid engine resource data, or bootstrap failure. |
| `EXECUTION_FAILURE` | 4 | Unexpected deck-processing, game-execution, or output-write failure. |
| `TIMEOUT` | 5 | End-to-end job deadline expired. Never reported as completed; the game result is null. |
| `CANCELLED` | 6 | Caller thread interrupted/cancelled while awaiting the job. Never reported as completed. |

### End-to-end timeout, cancellation, and worker lifecycle semantics

- **One end-to-end deadline:** `--timeout-ms` starts when `HeadlessWorker.execute` begins and
  covers resource manifest validation, reading/hashing/parsing all requested decks, bootstrap, AI
  profile validation, deck resolution/legality, game execution, and result construction where
  practical.
  Expired jobs stop before starting the next expensive stage (`TIMEOUT`, exit 5, `error.category =
  timeout`, `game = null`). Stages that have already started are not forcibly aborted mid-call;
  the worker checks the deadline as they return and classifies the job as `TIMEOUT` if the
  deadline has passed.
- **Cooperative cancellation is best-effort:** on deadline expiry or caller interruption, the
  worker stops waiting and requests interruption of the worker thread with `Future.cancel(true)`
  (and `shutdownNow()` on its executor). That interruption is cooperative: Forge game execution
  and other engine calls are not guaranteed to observe it or stop promptly, so a running Forge
  game is not guaranteed to terminate on `Future.cancel(true)`.
- **Parent-process responsibility:** because cooperative cancellation cannot forcibly stop an
  unresponsive in-JVM worker, the parent process owns the hard deadline. If a worker JVM does not
  exit after a timeout/cancellation or exceeds the parent's wall-clock budget, the parent must
  terminate that worker JVM and start a fresh JVM for another job. Process-kill/reaping/recovery
  supervision is not implemented in this module yet and remains follow-up work.
- **One execution per `HeadlessWorker` instance:** a `HeadlessWorker` instance accepts exactly one
  execution. Sequential or concurrent reuse of that same instance is rejected immediately with
  `EXECUTION_FAILURE` (exit 4), `error.category = worker-reuse-rejected`, `duration_ms = 0`, and no
  resources/bootstrap/game result; the rejected call does not disturb the first job. The class
  does **not** enforce a JVM-wide single-job restriction: multiple `HeadlessWorker` instances in
  one JVM are not prevented from executing, and that execution model is not supported or
  validated. Forge bootstrap, deck resolution, and gameplay depend on process-global static state
  that is not reset between jobs, so callers embedding `HeadlessWorker` must provide process
  isolation themselves. Worker pools are not supported.
- **CLI process and isolation boundary:** one CLI invocation handles one request and exits. This
  one-request-per-process lifecycle makes separate worker JVMs the intended isolation boundary; the
  CLI does not serve multiple jobs or reset Forge global state.

Timeout and cancellation are distinct from initialization failures and from genuine game-over
results. Game draws (when Forge reports a draw) map to `COMPLETED` with `classification=DRAW`;
`TIMEOUT` is not a draw classification.

Error categories observed in tests include `deck-missing`, `deck-unreadable`, `deck-malformed`,
`deck-unknown-card`, `deck-illegal`, `deck-format-violation`, `unknown-profile`, `invalid-argument`,
`invalid-mulligan`, `unknown-option`, `missing-argument`, `missing-resource`, `bootstrap-error`,
`timeout`, `cancelled`, `game-execution-error`, `deck-processing-error`, `worker-reuse-rejected`,
`output-write-failure`, and `worker-error`.

## Headless bootstrap sequence

`HeadlessBootstrap.bootstrap(resourcesRoot, mulliganRule)` runs on the seeded worker thread and
does not call `FModel.initialize()`, `GamePlayerUtil.createAiPlayer()`, `ForgeConstants`, or any
desktop/GUI class. Order:

1. `ResourceManifest.validate()` checks the required/optional resource manifest first.
2. English localization: `Lang.createInstance("en-US")`, `Localizer.initialize(...)`,
   `CardTranslation.preloadTranslation(...)`.
3. Dynamic game data: parse `lists/TypeLists.txt` into `CardType`; load
   `lists/NonStackingKWList.txt` entries into `CardUtil.NON_STACKING_LIST` after trimming leading and
   trailing whitespace (internal whitespace is preserved; blank/whitespace-only and single-character
   entries are skipped). This defensively normalizes upstream entries such as `Split Second ` so
   `CardUtil.isStackingKeyword("Split Second")` is `false`.
4. Create per-bootstrap temporary directories for custom editions/formats and a neutral
   no-images path.
5. `ImageKeys.initializeDirs(...)` points all image lookup directories at the empty temp path so
   `forge-core` card/deck lookup tables are initialized without desktop constants or image
   services.
6. Create `CardStorageReader` for `cardsfolder` and `tokenscripts`; construct `StaticData` with
   the 12-argument headless constructor (no unknown cards, no custom-card conformance, no smart
   card art selection, `latest` art preference, `blockdata`, optional `setlookup` fallback).
7. Load `GameFormat.Collection` from `formats`, require `Commander`, install format predicates
   (including `StaticData.setCommanderPredicate(commanderFormat.getFilterRules())`).
8. Disable filtered hands and install the explicit mulligan rule.
9. Load AI profiles from `ai/` via `AiProfileUtil.loadAllProfiles`, sort and require at least one;
   turn AI sideboarding off.
10. Configure AI static lists (`AiCardLists.configure`, `ComboCatalog.configure`,
    `CardAiHints.setKeptForFlatMc`) using optional list files; missing optional lists leave lists
    empty and produce warnings rather than failures.
11. Record warnings for any missing optional resources and return `BootstrapContext`; temporary
    bootstrap directories are deleted in `finally`.

`HeadlessWorker` runs the whole preparation and execution sequence in one seeded worker thread
under the single end-to-end deadline: manifest validation, deck reading, bootstrap, profile and
deck resolution/validation, and gameplay. Deck structural parsing reads each deck file once,
hashes those exact bytes with SHA-256, and parses those same bytes through Forge's UTF-8
`FileUtil.readAllLines(Reader)` and `FileSection.parseSections(List<String>)` path, so the
recorded hash and parsed deck content cannot come from different reads. For gameplay it validates
every requested AI profile name, resolves/validates every Commander deck in seat order against
Forge's `DeckFormat.Commander` and the loaded Commander format, creates two or four direct
`LobbyPlayerAi` seats with explicit profiles, builds `GameRules(GameType.Commander)` with one game
per match, no AI sideboarding/ante, and `RegisteredPlayer.forCommander(deck)` (asserting 40
starting life for every seat), then runs `new Match(...)`, `match.createGame()`, and
`match.startGame(game)` synchronously to a terminal `GameOutcome`. Winner index/name is mapped
across the entire configured seat list (with lobby-player fallback), never with a hardcoded
two-player mapping.

## Resource manifest

`ResourceManifest` records logical names, relative paths, required/optional status, directory/file
type, and purpose. The worker reads the upstream tree (`forge-gui/res` during this proof) without
modifying or relocating it.

### Required (missing or invalid fails bootstrap with `INIT_FAILURE` / `missing-resource`)

| Logical name | Relative path | Type |
|---|---|---|
| `card-scripts` | `cardsfolder` | non-empty directory |
| `token-scripts` | `tokenscripts` | non-empty directory |
| `editions` | `editions` | non-empty directory |
| `formats` | `formats` | non-empty directory |
| `ai-profiles` | `ai` | non-empty directory containing at least one `.ai` file |
| `commander-format` | `formats/Casual/Commander.txt` | file |
| `english-localization` | `languages/en-US.properties` | file |
| `type-lists` | `lists/TypeLists.txt` | file |
| `non-stacking-keywords` | `lists/NonStackingKWList.txt` | file |

### Optional (missing reported in `resources.missing_optional` and `warnings`; bootstrap continues)

| Logical name | Relative path | Type |
|---|---|---|
| `print-tags` | `blockdata/printtags.txt` | file |
| `set-lookup` | `setlookup` | directory |
| `ai-card-roles` | `lists/ai-card-roles.txt` | file |
| `commander-bracket-combos` | `lists/commander-bracket-combos.txt` | file |
| `ai-commander-combos` | `lists/ai-commander-combos.txt` | file |
| `ai-combos` | `lists/ai-combos.txt` | file |

In the packaged `forge-gui/res` tree used for the proof, all required and optional entries were
reported present (`missing_required=[]`, `missing_optional=[]`, `bootstrap.warnings=[]`).

## Forge API and integration dependency map

No Forge source file was modified for this proof. The following APIs are the coupling surface;
"Internal" means the API is public Java but is part of Forge's internal initialization/runtime
sequence rather than a documented Goldforge contract. Tests in `forge-worker/src/test` are the
contract tests that will fail if behavior/signatures drift.

| Forge class / API | Why used | Public / internal | Forge modification needed? | Update risk and mitigation | Contract test(s) |
|---|---|---|---|---|---|
| `forge.ImageKeys.initializeDirs(String, Map, String, String, String, String, String, String, String)` | Required because `ImageKeys` static lookup tables (notably `CACHE_CARD_PICS_SUBDIR`) are normally initialized by `FModel`; without it deck/card set lookup throws `NullPointerException`. All image dirs point to an empty temp path. | Public static; internal initialization responsibility | No | Medium: static init signature or required fields can drift with upstream. Keep call isolated in `HeadlessBootstrap.initializeHeadlessImageKeys`; real-game and bootstrap tests catch drift. | `HeadlessBootstrapTest.successfulBootstrapLoadsEngineRulesAndProfiles`, `DeckValidationTest.validCommanderDecksResolveAndConform`, `HeadlessGameExecutionTest.runsCompleteTwoPlayerCommanderGameWithStructuredResult` |
| `forge.StaticData` 12-argument constructor plus `setFilteredHandsEnabled`, `setMulliganRule`, format predicate setters, `getCommanderPredicate` | Central card database, editions, block data, set lookup, formats, and rules configuration without `FModel`. | Public constructor/setters; internal initialization sequence | No | Medium-high: constructor argument order and predicate requirements are core engine setup. All setup is centralized in `HeadlessBootstrap`; bootstrap tests assert Commander predicate and formats. | `HeadlessBootstrapTest.successfulBootstrapLoadsEngineRulesAndProfiles`, `HeadlessBootstrapTest.syntheticBootstrapFailureIsClassifiedAsInitFailure` |
| `forge.CardStorageReader(String, ProgressObserver, boolean)` | Load card scripts and token scripts from resource dirs. | Public; reader behavior internal | No | Low-medium: constructor/load semantics. Covered by every real bootstrap/game. | `HeadlessBootstrapTest.successfulBootstrapLoadsEngineRulesAndProfiles`, `HeadlessGameExecutionTest.runsCompleteTwoPlayerCommanderGameWithStructuredResult` |
| `forge.game.GameFormat.Collection`, `GameFormat.Reader`, `getFormat`, `getFilterRules`, `getDeckConformanceProblem` | Load format definitions, require Commander, install format predicates, validate Commander legality. | Public; format loading internals | No | Medium: format file layout/metadata or predicate APIs can change. Manifest requires `formats/` and `formats/Casual/Commander.txt`; conformance tests cover legality. | `HeadlessBootstrapTest.successfulBootstrapLoadsEngineRulesAndProfiles`, `DeckValidationTest.validCommanderDecksResolveAndConform`, `DeckValidationTest.*Rejected*` |
| `forge.util.Lang.createInstance`, `Localizer.initialize`, `CardTranslation.preloadTranslation` | Explicit English localization required before parsing card/format names. | Public static initialization helpers; internal order | No | Low-medium: localization init signature/order. Bootstrap runs all three before data loading. | `HeadlessBootstrapTest.successfulBootstrapLoadsEngineRulesAndProfiles` |
| `forge.card.CardType` / `CardType.Helper.parseTypes`, `CardType.Constant.LOADED`, `forge.game.card.CardUtil.NON_STACKING_LIST`, `forge.util.FileSection.parseSections`, `forge.util.FileUtil.readAllLines(Reader)` | Dynamic card types and non-stacking keyword tables; resource list parsing; single-read deck line/section parsing from already-hashed bytes. | Public statics with mutable global state; internal init | No | Medium: global state must be loaded once and shared; `HeadlessBootstrap` checks/sets loaded sentinels and defensively trims `NonStackingKWList.txt` entries. `DeckValidationTest.recordedHashMatchesExactlyParsedDeckBytes` guards hash/parsed-byte consistency. | `HeadlessBootstrapTest.successfulBootstrapLoadsEngineRulesAndProfiles`, `HeadlessBootstrapTest.manifestReportsMissingOptionalResourcesWithoutFailing`, `NonStackingKeywordResourceTest.realResourceNormalizesSplitSecondAndClassifiesItAsNonStacking`, `DeckValidationTest.recordedHashMatchesExactlyParsedDeckBytes` |
| `forge.ai.AiProfileUtil.loadAllProfiles`, `getAvailableProfiles`, `setAiSideboardingMode` | Load explicit Forge AI profiles and require explicit selection; disable sideboarding. | Public static; internal AI configuration | No | Medium: profile file naming/loading and sideboarding enum can change. Unknown-profile test verifies available list is surfaced. | `HeadlessBootstrapTest.successfulBootstrapLoadsEngineRulesAndProfiles`, `DeckValidationTest.unknownAiProfileIsRejectedAfterBootstrap`, `HeadlessGameExecutionTest.runsCompleteTwoPlayerCommanderGameWithStructuredResult` |
| `forge.ai.simulation.AiCardLists.configure`, `ComboCatalog.configure`, `forge.card.CardAiHints.setKeptForFlatMc` | Initialize AI static data suppliers normally initialized from GUI/application startup; missing optional lists produce empty lists. | Public static configuration hooks; internal startup responsibility | No | Medium-high: static hook signatures/initialization requirements can drift. Isolated in `configureAiStaticData`; real game exercises interactions. | `HeadlessBootstrapTest.successfulBootstrapLoadsEngineRulesAndProfiles`, `HeadlessGameExecutionTest.runsCompleteTwoPlayerCommanderGameWithStructuredResult` |
| `forge.deck.DeckSerializer.fromSections`, `forge.deck.Deck`, `forge.deck.CardPool.processCardList`, `DeckSection.smartValueOf`, `forge.deck.DeckFormat.Commander.getDeckConformanceProblem` | Parse `.dck` sections, count cards, validate Commander deck conformance. | Public deck APIs; parser/format internals | No | Medium: `.dck` metadata/section and conformance rules may change. Structural tests run before bootstrap; conformance tests run after. | `DeckValidationTest.validCommanderDecksResolveAndConform`, `DeckValidationTest.*Rejected*`, `DeckValidationTest.*Malformed*` |
| `forge.card.CardDb.CardRequest.fromString`, `forge.card.CardRules.isUnsupported`, `forge.item.PaperCard.getRules` | Validate card request syntax and reject unknown/unsupported cards explicitly before substitution. | Public card model; internal card resolution | No | Medium: card model/unsupported rules semantics can change. Unknown/unsupported card test asserts `deck-unknown-card`. | `DeckValidationTest.unknownCardIsRejectedBeforeGameExecution`, `DeckValidationTest.validCommanderDecksResolveAndConform` |
| `forge.MulliganDefs.MulliganRule.valueOf`, `getMulliganRuleNames` | Validate explicit mulligan rule input. | Public enum | No | Low: enum names are user-visible contract; tests assert London/Paris selection and invalid rejection. | `HeadlessBootstrapTest.mulliganRuleSelectionIsExplicit`, `DeckValidationTest.workerRequestRejectsInvalidMulliganAndTimeout` |
| `forge.util.MyRandom.setRandom`, `getRandom` | Install caller seed on worker thread before bootstrap/deck/game; engine consumes this deterministic random stream. | Public static global | No | High for reproducibility: engine code must use `MyRandom` on the same thread and avoid unseeded sources. Deterministic rerun and seed-change tests guard the observed behavior. | `HeadlessGameExecutionTest.sameFixtureAndSeedAreDeterministicAcrossRuns`, `HeadlessGameExecutionTest.explicitSeedControlsWorkerThreadRandomness` |
| `forge.ai.LobbyPlayerAi(String, Set)`, `setAiProfile`, `setRotateProfileEachGame` | Direct GUI-free AI seat construction for two or four seats; avoids `GamePlayerUtil.createAiPlayer()` and desktop player construction. | Public AI lobby seat; internal lobby/player wiring | No | Medium: constructor/options or profile setter behavior can change. Real game + GUI-absence tests catch regressions. | `HeadlessGameExecutionTest.runsCompleteTwoPlayerCommanderGameWithStructuredResult`, `FourPlayerGameExecutionTest.runsCompleteFourPlayerCommanderGameWithStructuredResult`, `GuiIndependenceTest.forgeGuiEntryPointsAreAbsentFromClasspath` |
| `forge.game.Match`, `Match.createGame`, `Match.startGame`, `Match.getLastOutcome`, `forge.game.GameRules`, `GameType.Commander`, `forge.game.player.RegisteredPlayer.forCommander`, `setPlayer`, `getStartingLife` | Build two or four Commander seats at 40 life, configure one-game Commander match, run normal synchronous Forge game loop. | Public game/match APIs; internal lifecycle/threading | No | High: game loop lifecycle, outcome timing, and Commander rules are central engine contracts. Runner asserts terminal state, 40 life per seat, and valid outcome; real game tests cover both seat counts. | `HeadlessGameExecutionTest.runsCompleteTwoPlayerCommanderGameWithStructuredResult`, `FourPlayerGameExecutionTest.runsCompleteFourPlayerCommanderGameWithStructuredResult`, `HeadlessWorkerFailureTest.*` |
| `forge.game.Game`, `GameOutcome`, `GameEndReason` (`isDraw`, `getWinningPlayer`, `getWinningLobbyPlayer`, `getWinCondition`, `getLastTurnNumber`, `getLifeDelta`, `getOutcomeStrings`) | Determine genuine terminal win/draw, winner index/name across all seats, turn count, life delta, and outcome strings. | Public game result model | No | Medium: outcome accessors and win-condition enum/strings may change. Structured-result assertions cover all fields; `ForgeGameRunner.mapWinnerIndex` covers all four seats and lobby fallback. | `HeadlessGameExecutionTest.runsCompleteTwoPlayerCommanderGameWithStructuredResult`, `FourPlayerGameExecutionTest.runsCompleteFourPlayerCommanderGameWithStructuredResult`, `FourPlayerWorkerTest.forgeWinnerMappingCoversAllFourSeatsAndLobbyFallback` |
| `forge.util.BuildInfo.getVersionString` (plus `-Dgoldforge.engineRevision`) | Record engine version/revision provenance. | Public utility | No | Low: fallback may report a generic build label on classpath runs; caller can pass explicit revision property. | `HeadlessGameExecutionTest.explicitEngineRevisionPropertyIsRecorded` |

## GUI-independence evidence

Compile-time and source checks (`GuiIndependenceTest`, `forge-worker/pom.xml`, dependency graph):

- `forge-worker` depends only on `forge-ai` (transitively `forge-game`, `forge-core`) and TestNG
  test scope.
- `forge-worker`, `forge-ai`, `forge-game`, and `forge-core` POMs contain no dependency on
  `forge-gui`, `forge-gui-desktop`, or `forge-gui-mobile`.
- Worker main sources contain no imports of `forge.gui`, `forge.model`, `forge.localinstance`,
  `forge.player.GamePlayerUtil`, `forge.GuiDesktop`, `forge.GuiBase`, `javax.swing`, `java.awt`,
  `javafx`, `javax.imageio`, `javax.sound`, or `java.applet`.
- Runtime classpath inspection found no `forge-gui*` entries; classloader lookups for
  `forge/model/FModel.class`, `forge/gui/GuiBase.class`, `forge/gui/FThreads.class`,
  `forge/player/GamePlayerUtil.class`, `forge/GuiDesktop.class`, and
  `forge/localinstance/properties/ForgeConstants.class` returned null.
- Tests run with `java.awt.headless=true`; the test JVM asserts no AWT/Java2D/JavaFX-style
  desktop threads are alive.

Runtime proof (`-Djava.awt.headless=true -Dgoldforge.engineRevision=...` with
`-Xlog:class+load=info` during a real CLI Commander run, repeated after the review corrections):

- 4,616 class-load records were captured for the successful run.
- 0 loaded-class records matched any of: `forge.gui`, `forge.model`, `FModel`, `GuiBase`,
  `GuiDesktop`, `ForgeConstants`, `GamePlayerUtil`, `javax.swing`, `java.awt`, `sun.awt`,
  `javafx`, `java.applet`, `javax.imageio`, `javax.sound`, `org.lwjgl`.
- Loaded Forge classes were confined to core/game/AI/deck/util packages (for example
  `forge.game.*`, `forge.ai.*`, `forge.card.*`, `forge.deck.io.*`, `forge.util.*`), plus Guava,
  Commons, Tinylog, Sentry, JGraphT, and Apache math/rss libraries.

Residual coupling: Forge's authoritative card/format/AI resource tree is still read from the
upstream `forge-gui/res` directory; that directory is data only and was not modified, moved, or
removed.

## Validation results

### Automated tests (local execution)

Command:

```powershell
mvn -o -pl forge-worker -am clean test "-Dtest=goldforge.worker.*Test" -Dsurefire.failIfNoSpecifiedTests=false
```

Result on 2026-12-29 after additive 2-or-4-seat support: `Tests run: 69, Failures: 0, Errors: 0,
Skipped: 0`, `BUILD SUCCESS` (clean reactor build of all five modules; `forge-worker` TestNG suite
time 72.34 s, total 02:16 min; the reactor also ran 23 upstream `forge-game` tests with 0
failures/errors/skips). The test JVM ran with `-Djava.awt.headless=true`.

| Test class | Tests | Coverage |
|---|---:|---|
| `HeadlessBootstrapTest` | 7 | Successful bootstrap of engine/rules/profiles/predicates, missing optional manifest reporting, missing required manifest/resource failure, synthetic bootstrap and runtime bootstrap failures -> `INIT_FAILURE`, explicit mulligan rule. |
| `DeckValidationTest` | 11 | Valid preconstructed Commander decks resolve/conform; hash/parsed-content consistency from a single deck byte read; missing/empty/malformed decks rejected; unknown/unsupported card; wrong deck size; banned card; off-color card; unknown AI profile; invalid request/mulligan/timeout. Structural failures do not bootstrap/run a game. |
| `HeadlessGameExecutionTest` | 5 | Real two-player Commander game via CLI-facing worker API with structured result; deterministic rerun with same seed/fixture; explicit seed changes worker-thread randomness; explicit engine revision property; synthetic genuine-draw report maps to `COMPLETED` + `DRAW`. |
| `FourPlayerWorkerTest` | 21 | Four-player parser/request seat order and normalization; two/four valid configs; partial/missing/unknown third/fourth seat rejection before bootstrap/game; four-player CLI JSON with all seats; P1/P2/P3/P4 win classification; draw, timeout, execution failure, missing fourth deck, unknown fourth profile; four-player same-instance reuse rejection; all-four-seat winner index/lobby fallback mapping; unchanged two-player JSON (no seat-3/4 fields). |
| `FourPlayerGameExecutionTest` | 1 | Real four-player AI-vs-AI Commander game with the four M0.5.2 fixtures and seed `2001`; asserts exit 0, 4 decks with exact SHA-256/99+1/commanders, 40 starting life, four outcomes, winner mapping/index/name, turn count, and four-seat JSON fields. |
| `HeadlessWorkerFailureTest` | 9 | Game timeout, bootstrap timeout, manifest-validation preparation time and deck-preparation time counting toward the end-to-end deadline -> `TIMEOUT` (exit 5) with no progression to later stages; sequential second execution rejected (`worker-reuse-rejected`); concurrent second invocation rejected without disrupting the first job; caller interruption -> `CANCELLED` (exit 6); game exception and null game report -> `EXECUTION_FAILURE` (exit 4). Timeout/cancellation remain best-effort cooperative interruption. |
| `CliTest` | 8 | Named/equals options, defaults, `--help`, invalid/missing/unknown options as structured JSON exit 2, stdout single JSON with clean capture, `--output` + `--verbose` forwarding, missing deck contract. |
| `GuiIndependenceTest` | 5 | No GUI modules on classpath, GUI entry points absent, no forbidden source imports, POM dependency absence, headless/no desktop threads. |
| `JsonTest` | 2 | JSON escaping and structured serialization. |

Rerun difference captured by `HeadlessGameExecutionTest.sameFixtureAndSeedAreDeterministicAcrossRuns`
in the same JVM (shared bootstrap context; values from the clean test run): identical game outcome
and all non-timing fields; only `job_id`, `game.play_duration_ms` (`12790` vs `4825` ms), and
`duration_ms` (`13316` vs `4850` ms) differed. The synthetic draw test verifies draw classification
mechanics; the observed real proof games ended in wins. The four-player real test prints its full
JSON result (`GOLDFORGE_FOUR_PLAYER_RESULT=...`) to the Surefire report; its winner was player 3
(`Ai(3)-Ahoy Mateys [LCC] [2023]`) with 46 raw turn count, life delta 68, 40 starting life, and
four seat outcomes.

### Two-player real CLI regression proof (fresh JVM)

Fixture decks (upstream, unmodified):

- Player 1: `forge-gui/res/quest/commanderprecons/Adaptive Enchantment [C18] [2018].dck`
  - SHA-256 `a7553f18cf544a6440d67ce8698d9283566463533b33f838a4ce8d5d60b1821b`
  - 99 main + 1 commander (`Estrid, the Masked`), 0 sideboard
- Player 2: `forge-gui/res/quest/commanderprecons/Vampiric Bloodlust [C17] [2017].dck`
  - SHA-256 `58357e4fab627cfbf001f0a3b694a810dfe6d4a8768f8aba123384e20b723061`
  - 99 main + 1 commander (`Edgar Markov`), 0 sideboard

Invocation (fresh JVM, isolated `APPDATA`/`LOCALAPPDATA`, run on 2026-12-29 after additive
2-or-4-seat support):

```powershell
java -Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633 `
  -cp "<worker runtime classpath>" goldforge.worker.GoldforgeWorkerCli `
  --job-id m052-two-player-regression --resources forge-gui/res `
  --deck1 "forge-gui/res/quest/commanderprecons/Adaptive Enchantment [C18] [2018].dck" --profile1 Default `
  --deck2 "forge-gui/res/quest/commanderprecons/Vampiric Bloodlust [C17] [2017].dck" --profile2 Hard `
  --seed 1001 --timeout-ms 300000
```

Observed: exit `0`; `status=COMPLETED`, `completed=true`, `game_type=Commander`,
`player_count=2`, `mulligan=London`, `seed=1001`, `timeout_ms=300000`;
`engine.revision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`, `engine.version=GIT`, Java
`17.0.21.1`, Windows 11; profiles `Default`/`Hard`; both decks 99 main + 1 commander + 0
sideboard with matching SHA-256; `resources.ok=true`; `bootstrap` available profiles
`Cautious, Default, Experimental, Hard, Hardest, Reckless`; warnings empty. Game:
`classification=WIN`, `draw=false`, winner player 2
`Ai(2)-Vampiric Bloodlust [C17] [2017]`, `win_condition=AllOpponentsLost`, `turn_count=18`,
`life_delta=15`, `starting_life=40`, player 1 lost at 0 life. Timing for this run:
`duration_ms=19448` (`bootstrap=8062`, `game=10475`). This matches the earlier two-player proof
outcome/turn/life fields. Two-player JSON remains `goldforge.worker.result.v1` with only
`ai_profiles.player1`/`player2` and `decks.deck1`/`deck2`; no `player3`, `player4`, `deck3`, or
`deck4` strings appear. Local artifact:
`C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\two-player-jvm-run\result.json`
(exit code and raw stdout/stderr alongside it).

### Four-player real CLI proof (two fresh JVMs)

Fixtures (upstream, unmodified; exact pod order also used by the M0.5.2 seed-2001 baseline):

| Seat | Deck file | SHA-256 | Commander | Cards |
|---:|---|---|---|---|
| 1 | `Abzan Armor [TDC] [2025].dck` | `03412144b6f363f83873aa012e3ac77e5ecea84c45d944b497190362195b8903` | Felothar the Steadfast | 99 main + 1 commander + 0 sideboard |
| 2 | `Adaptive Enchantment [C18] [2018].dck` | `a7553f18cf544a6440d67ce8698d9283566463533b33f838a4ce8d5d60b1821b` | Estrid, the Masked | 99 main + 1 commander + 0 sideboard |
| 3 | `Ahoy Mateys [LCC] [2023].dck` | `a9f79c6ad83febb330dacfa3f7b9d839cb3403615e406365fb47f4fd486a6c98` | Admiral Brass, Unsinkable | 99 main + 1 commander + 0 sideboard |
| 4 | `Animated Army [BLC] [2024].dck` | `5e7ed7f8587387d2765915bc5b490d660b8c49fe9d8be83c2a744d29975f238f` | Bello, Bard of the Brambles | 99 main + 1 commander + 0 sideboard |

Invocation for each fresh JVM, with isolated per-run `APPDATA`/`LOCALAPPDATA` directories (run 1
shown; run 2 used `--job-id m052-four-player-run-2` and a separate directory pair):

```powershell
java -Djava.awt.headless=true -Dgoldforge.engineRevision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633 `
  -cp "<worker runtime classpath>" goldforge.worker.GoldforgeWorkerCli `
  --job-id m052-four-player-run-1 --resources forge-gui/res `
  --deck1 "forge-gui/res/quest/commanderprecons/Abzan Armor [TDC] [2025].dck" --profile1 Default `
  --deck2 "forge-gui/res/quest/commanderprecons/Adaptive Enchantment [C18] [2018].dck" --profile2 Default `
  --deck3 "forge-gui/res/quest/commanderprecons/Ahoy Mateys [LCC] [2023].dck" --profile3 Default `
  --deck4 "forge-gui/res/quest/commanderprecons/Animated Army [BLC] [2024].dck" --profile4 Default `
  --seed 2001 --timeout-ms 300000
```

Observed in both runs: exit `0`, empty stderr, stdout one UTF-8 JSON line (4,436 bytes);
`status=COMPLETED`, `completed=true`, `exit_code=0`, `game_type=Commander`, `player_count=4`,
`seed=2001`, `mulligan=London`, `timeout_ms=300000`; `engine.revision=fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`,
`engine.version=GIT`, Java `17.0.21.1`, Windows 11; profiles all `Default`; all four deck hashes
above, 99 main + 1 commander + 0 sideboard each; `resources.ok=true`, no missing required/optional
entries, bootstrap warnings empty; `bootstrap.available_profiles` =
`Cautious, Default, Experimental, Hard, Hardest, Reckless`. Game:
`classification=WIN`, `draw=false`, `winner.player_index=3`,
`winner.player_name=Ai(3)-Ahoy Mateys [LCC] [2023]`, `win_condition=AllOpponentsLost`,
`turn_count=46`, `life_delta=68`, `starting_life=40`; outcomes are player 1, 2, and 4 lost at 0
life and player 3 won because all opponents lost.

| Observed field | Run 1 | Run 2 |
|---|---:|---:|
| Exit code | 0 | 0 |
| `duration_ms` | 53,984 | 49,552 |
| `bootstrap.duration_ms` | 8,463 | 7,631 |
| `game.play_duration_ms` | 44,565 | 41,006 |
| `status` / `game.classification` | `COMPLETED` / `WIN` | `COMPLETED` / `WIN` |
| Winner | player 3, Ahoy Mateys | player 3, Ahoy Mateys |
| `turn_count` / `life_delta` | 46 / 68 | 46 / 68 |

Local artifacts:
`C:\Users\C15jo\AppData\Local\Temp\opencode\m052-worker-validation\four-player-jvm-runs\run-1\result.json`
and `...\run-2\result.json` (with `exit_code.txt`, `wall_ms.txt`, `stderr.txt`, and isolated
`appdata`/`localappdata` directories alongside each).

**Reproducibility comparison:** the complete JSON documents differed at exactly four leaf paths:
`job_id` (`m052-four-player-run-1` vs `m052-four-player-run-2`), `duration_ms`,
`bootstrap.duration_ms`, and `game.play_duration_ms`. After removing those job/timing fields the
documents were deeply equal (`STABLE_DIFF_COUNT=0`,
`STABLE_EQUAL_EXCLUDING_JOB_AND_TIMING=True`); winner, outcomes, turn count, life delta, profiles,
deck hashes, resources, revision, and errors were identical. This demonstrates reproducible
worker output for this fixture/seed pair across two fresh isolated JVMs, not universal
determinism across all seeds or configurations.

### M0.5.2 benchmark-equivalence investigation

The authoritative Forge `sim` baseline is `cold-4p-seed2001` on branch
`m05/commander-performance-benchmark` at `0ea573700a8` (`docs/benchmarks/m0.5.2/REPORT.md`,
`raw/raw_runs.json`), engine revision `fa3a4c4c2208ea7bcf7d68fc4c631ce4d8dbe633`: exit 0, winner
`Ai(3)-Ahoy Mateys [LCC] [2023]`, displayed `Turn 23`, game `43,916 ms`, wall `80.012 s`, startup
`35.851 s`, peak RSS `888.0 MB`, effective profiles `Default`. Source inspection and the observed
worker runs found:

- **Observed outcome/turn match for seed 2001:** the worker produced the same winner, same four
  outcome strings, and 46 raw `GameOutcome.getLastTurnNumber()` turns. Forge's
  `GameLogFormatter` displays `ceil(lastTurnNumber / 2.0)` (`forge-game/.../GameLogFormatter.java`),
  so baseline `Turn 23` corresponds to worker `turn_count=46`. This is evidence for this one
  fixture/seed, not proof that the two runners are equivalent for all seeds/decks.
- **Seed timing differs:** `SimulateMatch.simulate` calls `FModel.initialize(null, null)` at line
  45, then calls `MyRandom.setRandom(new Random(seed))` at line 120 after argument parsing and
  desktop initialization. The worker calls `MyRandom.setRandom(new Random(request.seed()))` at the
  start of `HeadlessWorker.runTask` before manifest validation, deck reads, and headless bootstrap.
- **AI construction differs:** baseline `sim` calls `GamePlayerUtil.createAiPlayer(name, i - 1,
  profile)` with an empty profile string, which reads `FModel.getPreferences()` (fresh isolated
  preferences resolve to `Default`) and consumes `MyRandom` for a random sleeve index per seat
  (`GamePlayerUtil.java`). The worker constructs `new LobbyPlayerAi(name, emptySet())` directly,
  sets the explicit profile, calls `setRotateProfileEachGame(false)`, and does not touch
  avatar/sleeve state or consume that random draw. Baseline `simulateSingleMatch` also calls
  `g1.setNoGUIUser()` (`SimulateMatch.java:247`); the worker does not (source search shows this
  flag used for `Card` view text, not rules/AI decisions). Both run standard heuristic AI with
  Flat Monte Carlo off by default in `sim`.
- **Timeout semantics differ:** baseline `-c 120` calls `TimeLimitedCodeBlock.runWithTimeout` around
  each game and on timeout calls `g1.setGameOver(GameEndReason.Draw)` in `finally`
  (`SimulateMatch.java:254-268`), making an in-game timeout a game draw. Worker `--timeout-ms` is
  one whole-job deadline (preparation plus game) that returns `TIMEOUT`/exit 5 with `game=null`;
  it sets no in-game `TimeLimitedCodeBlock` deadline. The two timeout signals are not equivalent.
- **Startup/runtime measurement context differs:** baseline ran the desktop fat jar with
  `-Xmx4096m -Dio.netty.tryReflectionSetAccessible=true -Dfile.encoding=UTF-8` and desktop
  `FModel` initialization (`35.851 s` startup); worker CLI ran the headless classpath with
  `-Djava.awt.headless=true` and headless bootstrap (`7.6–8.5 s`). Worker game durations
  (`41.0–44.6 s`) were broadly near baseline (`43.9 s`), but these are single-run proof timings,
  not an equivalent performance benchmark.
- **Fixture/revision sufficiency:** all four deck hashes match the baseline, and `git diff` shows
  no changes in `forge-core`, `forge-game`, `forge-ai`, `forge-gui`, `forge-gui-desktop`, or
  `forge-gui-mobile` relative to `fa3a4c4c...`; `forge-gui/res` is unchanged. Worker
  `engine.revision` is caller-provided `-Dgoldforge.engineRevision` metadata (local classpath
  `version` remains `GIT`), not a binary hash; the baseline's desktop jar hash is recorded in
  M0.5.2 docs. Revision labeling alone does not prove artifact identity.
- **Conclusion/recommendation:** do not change worker seeding, bootstrap ordering, lifecycle, or
  timeout solely to imitate `sim`. Establish a separate `forge-worker` performance baseline with
  worker-native startup/game/whole-job timings, explicit profile/seed, and worker timeout
  semantics; retain the Forge `sim` baseline as the desktop reference and document any future
  compatibility mode as a deliberate decision. No broad benchmark was run in this validation.

CLI smoke coverage in tests verifies invalid/missing/unknown options return exit 2 with one
structured JSON error; `--help` returns exit 0 and lists the four optional seat flags.

## Scope limitations and deliberately unchanged items

- Two- or four-player Commander proof only (exactly two or four complete seats); no arbitrary
  player counts, worker pool, multi-worker scheduling, retries, concurrent jobs in one JVM,
  multiple jobs per instance, persistence, telemetry, UI, or web API.
- One `HeadlessWorker` instance accepts exactly one execution, and reuse of that same instance is
  rejected. The class does not enforce a JVM-wide single-job restriction, and multiple worker
  instances in one JVM are not supported or validated. Callers embedding the worker must provide
  process isolation themselves; one CLI process handles one request and exits, making separate
  worker JVMs the intended isolation boundary. Forge process-global state is never reset.
- Timeout/cancellation interruption is best-effort and cooperative; a running engine/game call
  may ignore interruption. The parent process is responsible for terminating an unresponsive
  worker JVM at a hard deadline. Process-kill/reaping/recovery supervision is not implemented yet
  and remains follow-up work.
- No performance/concurrency benchmark was run; observed durations are single-run proof timings,
  not throughput claims. Benchmark equivalence with Forge `sim` is investigated above but not
  established; a separate worker performance baseline remains follow-up work.
- Forge source (`forge-core`, `forge-game`, `forge-ai`, `forge-gui`) and `forge-gui/res` were not
  modified. The proof covers the narrow two-/four-player headless worker/adapter slice, not the
  full M0.5 architecture audit or broad extraction.
- The worker does not load card images, audio, or network resources; `ImageKeys` lookups return
  no image paths because all image directories point at an empty temp directory.
- Real-game proof runs ended in wins; genuine draw classification was tested with synthetic
  `GameRunReport` values, and timeout/cancellation with injected blocking runners. No real-game
  OS-level hard-kill/recovery proof was run.
- No broad architecture audit completion is claimed for M0.5.1, M0.5.3, M0.5.4, M0.5.5, #26,
  #27, or #32; remaining performance, concurrency, process supervision, resource-versioning,
  provenance, telemetry, controller, and browser work is still open. No issue is auto-closed.
