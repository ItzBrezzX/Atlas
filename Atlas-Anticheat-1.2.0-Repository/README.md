# Atlas Anticheat

Packet-aware Minecraft anticheat plugin by **KingBrezz**.

- Project version: `1.2.0`
- Build: Maven / Java 17
- API baseline in `pom.xml`: Paper API `1.20.4`
- Main class: `dev.kingbrezz.atlas.Atlas`
- Generated resources: check registry, codex and language packs

## Build

```bash
python gen_checks.py
python gen_langs.py
mvn clean verify
```

The distributable JAR is written to `target/Atlas-1.2.0.jar`.

## GitHub Actions

The workflow in `.github/workflows/build.yml` generates the resources, runs Maven verification, and uploads the JAR as a workflow artifact.

## Upgrading from Atlas 1.0

On first startup, Atlas 1.2 checks the old `config.yml` for its legacy `checks:` section and migrates supported check settings into `checks.yml`. A marker is written to `plugins/Atlas/data/config-v1-migrated.yml` so the migration runs only once. Review that marker and [`MIGRATION-REPORT.md`](MIGRATION-REPORT.md) for any legacy checks that need manual attention.

The 1.2 runtime replaces the old PacketEvents implementation. Integrations using the 1.0 `AtlasEvents` event names are retained, but binary compatibility with plugins compiled against the old `AtlasPlugin` class or internal classes is not guaranteed.

## Compatibility note

The source targets the Paper API baseline declared in `pom.xml`. Compatibility with newer Paper, Purpur, Spigot or Folia versions must be verified on those server builds. The reflective Netty injector is best-effort and the event-based checks remain the fallback.

## Review status

See [`AUDIT-REPORT.md`](AUDIT-REPORT.md) for source-integrity checks, known unimplemented checks, and compatibility limitations.

## Important testing note

A successful Maven build verifies compilation and unit tests only. It does not establish anticheat detection accuracy or false-positive rates. Test on a staging server before production use, and keep automatic punishments disabled until thresholds are calibrated.
