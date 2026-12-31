# Atlas Anticheat

Packet-aware anticheat plugin for Bukkit-compatible Minecraft servers.

**Author:** KingBrezz  
**Version:** 1.0.0  
**Build:** Maven / Java 17

## Build

```bash
mvn -B clean verify
```

The shaded plugin JAR is generated at `target/Atlas-1.0.0.jar`. Install it in the server `plugins/` directory.

## Automated builds

GitHub Actions runs Maven verification on pushes and pull requests. Successful builds upload the JAR as a workflow artifact.

## Compatibility note

The project source targets the Paper API 1.20.4 and declares Folia support through its scheduler bridge. Actual compatibility with each server version and platform must be validated on that server; the workflow only verifies compilation and unit tests.

## Project status

This repository was assembled from the supplied `text.txt` source specification. Some language files are English fallbacks, and the original source notes identify unverified runtime/platform behavior. Do not treat a successful compile as proof of anticheat detection accuracy or production readiness.
