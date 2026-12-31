# Atlas 1.2.0 — Source Integrity & Review

## Assembly integrity

- Source input: supplied `update1.2.txt` (153,493 bytes; 2,262 lines).
- All 50 fenced code blocks were balanced; all base project blocks were extracted.
- Applied the final replacement patches for `MovementListener`, `CombatListener`, `ExploitListener`, `AtlasCommand`, `TickEngine`, `PlayerData`, `Intervention`, `Atlas` listener registration, and `NettyInjector`.
- Generated resources using both project generators: 54 check entries, `codex.json`, and 12 language packs.
- Archive contents after integration: 60 files, including 32 production Java classes, 1 test class, 17 plugin YAML resources, 2 Python generators, Maven metadata, GitHub Actions workflow and migration documentation.
- YAML resources parsed successfully and the ZIP integrity check passed.

## Atlas 1.0 integration

- Kept the 1.2 runtime architecture as the single active implementation; the old PacketEvents bootstrap was not duplicated.
- Retained the 1.0 operator-facing systems through their 1.2 replacements: staff alerts, verbose output, punishments, setbacks/interventions, Discord, proxy bridge, persistent history, `/atlas logs`, `/atlas top`, profiles, violations, CPS and connection information.
- Restored the 1.0 `AtlasEvents.FlagEvent` and `AtlasEvents.PunishEvent` names and dispatches alongside the 1.2 `AtlasAPI` events.
- Added a one-time migration for the legacy `config.yml` `checks:` tree into `checks.yml`, including category/name moves for `world` → `player`, `fly` → `flight`, `simulation` → `predictive`, and the legacy crash/spam checks into the exploit category.
- The migration maps 20 legacy check entries. Eight entries need manual review: split checks (`Aim A/B/C`, `Killaura A-F`, `AutoClicker A/B`, and `BadPackets A-D`) plus `Post`, `Nuker`, `FarPlace`, and `RotationPlace`. They are not merged with arbitrary thresholds.
- Restored the bStats platform chart and included the MySQL JDBC driver for the configured MySQL history backend.
- Binary compatibility with third-party plugins compiled directly against the old `AtlasPlugin` class or internal implementation classes is not guaranteed; see `MIGRATION-REPORT.md`.

## Corrections made during review

1. Fixed Bukkit scheduler cancellation so a task handle cancels the actual scheduled task instead of creating and cancelling a new task.
2. Moved packet-flood violation processing onto the player's scheduler instead of calling Bukkit-backed check/punishment code directly from the Netty event-loop thread.
3. Cached the packet threshold and refresh it after `/atlas reload`, avoiding configuration reads from the Netty thread.
4. Uninjects the Netty handler for online players during plugin shutdown.
5. Added null/world guards and complete coordinate bounds to movement event handling.
6. Removed the obsolete shared target-history list; combat reach history is now stored per entity.

## Findings still requiring implementation or runtime validation

### Registered checks without a direct firing hook

The generator registers 54 checks, but the current source has no direct detection/firing path for these 17 entries:

`Motion`, `Strafe`, `Sprint`, `VClip`, `FastClimb`, `WallClimb`, `Elytra`, `BoatFly`, `EntityFlight`, `EntitySpeed`, `AntiLevitation`, `NoSaddle`, `Jump`, `Tower`, `GhostHand`, `Baritone`, `PayloadExploit`.

They currently appear in the registry/config/codex, but should not be advertised as fully implemented detections until their logic is added and tested.

### Compatibility

- Maven compiles against Paper API `1.20.4-R0.1-SNAPSHOT` with Java 17.
- `plugin.yml` advertises Folia support and a broad Minecraft range, but no server-matrix runtime tests were available during this review.
- Netty injection is reflective and best-effort; it may fail on server internals that differ. Event-based checks are the fallback.
- The scheduler's Folia reflection path has not been runtime-tested on Folia.

### Anticheat quality

Movement/combat thresholds are heuristic. A passing compile or unit test does not establish reliable detection, low false-positive rates, or safe automatic punishment thresholds. Run a staging server with punishments disabled before production use.

## Verification performed here

| Check | Result |
|---|---|
| Code-fence balance in source | Passed (50 blocks) |
| Source extraction / patch application | Passed |
| Python generators | Passed (54 checks, 12 language packs) |
| YAML parsing | Passed (all 18 YAML files, including workflow) |
| Java brace-balance sanity check | Passed (33 Java files) |
| 1.0 config migration mapping review | Passed (mapped and unmapped legacy checks are explicitly reported) |
| ZIP integrity | Passed |
| Maven compile / unit tests | Not run — Maven is not installed in this environment and network access is unavailable |
| Paper / Spigot / Purpur / Folia runtime tests | Not run |

**Status:** source archive assembled and statically reviewed; compilation and server runtime remain unverified. The GitHub Actions workflow is included to run `mvn clean verify` when this repository is pushed to GitHub.
