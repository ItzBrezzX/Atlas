# Atlas 1.0 → 1.2 integration report

## Preserved and integrated
- Atlas 1.2 remains the active runtime architecture (Bukkit events + reflective Netty integration, without the old PacketEvents bootstrap).
- Existing 1.0 operational features have corresponding 1.2 systems: alerts, verbose output, punishments, setbacks/interventions, Discord webhook, proxy bridge, history/log queries, player profiles, violations, CPS, connection details, and check administration.
- Added the legacy `dev.kingbrezz.atlas.api.AtlasEvents` event names and wired both old and current flag/punishment events.
- Added one-time migration of legacy `config.yml` `checks:` entries into `checks.yml`. Directly matching checks and explicit renames are migrated; `world` settings are mapped to the new `player` category, while legacy `crash` and `spam` settings move to `exploit.crasher` and `exploit.packetflood`.
- Restored the bStats platform chart and included the MySQL JDBC driver for the existing MySQL history backend.

## Manual review required
- Atlas 1.0 split checks (`Aim A/B/C`, `Killaura A-F`, `AutoClicker A/B`) were consolidated in 1.2. Their individual settings are not arbitrarily merged; they are reported as unmapped in `plugins/Atlas/data/config-v1-migrated.yml`.
- Checks without a direct 1.2 equivalent (including legacy `post`, `nuker`, `farplace`, and `rotationplace`) are not silently re-created.
- The old PacketEvents implementation was replaced by the 1.2 Netty/event architecture. Third-party integrations compiled directly against the old `AtlasPlugin` class or internal implementation classes may need recompilation/adaptation.

## Verification limits
- YAML and source-structure checks can be run locally; a successful Maven compile and live Paper/Folia test are still required before production use.
- Automatic punishment thresholds should be validated on a staging server with punishments disabled first.
