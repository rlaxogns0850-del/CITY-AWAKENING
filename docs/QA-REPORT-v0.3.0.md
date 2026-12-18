# CITY: AWAKENING v0.3.0 — QA Report

Date: 2026-12-18
Source commit: 2ec77493fef67ac439262bcae705320f8646ac16
Workflow run: https://github.com/rlaxogns0850-del/CITY-AWAKENING/actions/runs/50203103477

## Review passes

### Pass 1 — Source and compilation
- Java 21 toolchain used by CI: Temurin 21.0.13.1.
- Gradle 8.10.2.
- `gradle --no-daemon clean test build`: passed.
- Unit tests in TeamBalancerTest: 3 test methods passed as part of the successful Gradle test task.

### Pass 2 — Plugin artifact
- Plugin JAR exists: `CITY-AWAKENING-0.3.0.jar`.
- `plugin.yml` exists and declares version 0.3.0 and API version 1.21.
- JAR contains CityAwakeningPlugin, CityCommand, MatchManager, MatchListener, TeamManager, TeamBalancer and MatchTeam classes.

### Pass 3 — Paper integration
- Paper 1.21.1 downloaded from the official Paper Fill API.
- CI started a temporary Paper server.
- Startup reached the Paper `Done (` marker.
- CITY: AWAKENING enabled marker found.
- WorldEdit 7.3.8 and WorldGuard 7.0.12 were both detected during startup.
- This verifies startup/plugin loading, not multi-client gameplay.

### Pass 4 — Resource pack and settings
- `pack.mcmeta` JSON parses.
- Korean language JSON parses.
- Resource pack format is 34 for the 1.21.1 target.
- The resource pack is currently only a valid starter shell; it does not yet contain the 50 ability models/textures.
- EULA remains false in the distributed server folder.
- Windows launcher EULA matching was tightened to an exact `eula=true` line; Java 21 check was added.

### Pass 5 — Final server package
- Final server ZIP passed `unzip -t`.
- Included Paper JAR, CITY plugin JAR, WorldEdit, WorldGuard, launcher scripts, properties, EULA and notices.
- Final ZIP SHA-256: `28d33621b0f3f0924fa7ae7f0ddf66a1672604ae17d051bd58b3bb779aaf6930`.

## Known limitations / not yet verified
- No real multi-client session was run; friendly-fire behavior is compiled and wired to Bukkit events but still needs in-game PvP testing.
- No Windows machine executed start.bat in this validation pass; the script was inspected statically.
- No 16-player load/performance test.
- No finished city map or match arena.
- No ability draft, ability effects, win condition, shrinking border, supply drops, down/revive, score or statistics.
- The resource pack has no finished ability-specific textures/models.
- WorldGuard is installed but regions/flags are not preconfigured; the operator must define them after building the map.

## Verdict
The v0.3.0 server package compiles and passes CI startup/plugin integration checks. It is a testable development server, not the completed game release.
