# CITY: AWAKENING v0.12 — System Expansion Plan

> Status: design specification only. This document does not claim that the systems below are implemented.

## Goals
1. Make kill-based growth apply to all 50 weapon/ability choices, not a hand-picked subset.
2. Give a solo player a complete PvE route without weakening existing SOLO/TEAM PvP rules.
3. Expand the city with planned districts and distinct building footprints/interiors.
4. Add replayable progression without endless stat inflation.

## 1. Universal weapon awakening

Every registered ability ID receives the same progression contract. The current roster is registered in AbilityManager; progression must key off the selected ability ID, not weapon material or a short whitelist.

| Match eliminations / PvE score | Rank | Global effect |
|---:|---|---|
| 0–2 | Dormant | Base weapon and ability values |
| 3–5 | Awakened I | Weapon damage +8%, active effect strength +8% |
| 6–9 | Awakened II | Weapon damage +16%, active effect strength +16%, active cooldown -8% |
| 10+ | Transcendent | Weapon damage +24%, active effect strength +24%, active cooldown -12%, ultimate cooldown -10% |

Clamp all multipliers and cooldowns. Healing, shields, movement, scan duration/radius, crowd control, damage, and summon/zone effects all count as effect strength. A damage-only multiplier is not a complete implementation.

### Ability-specific signature evolution

In addition to universal scaling, each of the 50 IDs evolves in a way that matches its mythic identity. Examples:
- Ares: wider war arc and a short combat-rage reward.
- Athena: stronger protection and a brief ally-protection pulse.
- Hermes: longer dash with a controlled landing window.
- Artemis: longer reveal and a stronger marked-target bonus.
- Thor / Indra: an additional lightning chain at the top rank.
- Hades / Anubis: improved soul-pull or marked-target payoff.
- Healer/support abilities: improved healing and protection, not merely more damage.

Signature upgrades are data-driven by ability ID and archetype. Every ID needs a tested mapping; unknown IDs fall back to universal scaling and emit a development warning.

### Progress rules and anti-farming
- Progress belongs to a player for the current match only and resets on match end/abort.
- PvP: credit the actual elimination once; never reward self-kills or friendly fire.
- PvE: only designated match enemies count. Tag spawned enemies with match UUID and reward ID; repeated farming of the same spawn must be impossible.
- Suggested score weights: normal enemy 1, elite 2, boss 5. PvP elimination 1.
- Damage assists may grant a small score only after a minimum contribution threshold; they must not duplicate the killer reward.
- Disconnect/rejoin must not duplicate or erase live-match progress.
- UI shows current score, awakening rank, and next threshold.

## 2. Solo PvE expedition mode

Add a separate PVE mode. Do not redefine SOLO: SOLO remains solo battle-royale PvP and retains its two-player minimum.

PvE flow:
1. One player can start from the lobby.
2. Select class, then draft one of three abilities as in the existing flow.
3. Teleport to the expedition start point and receive the existing match loadout.
4. Clear staged waves with short preparation breaks.
5. Each district/wave introduces a readable enemy composition and one elite modifier.
6. Finish with a myth-themed boss encounter.
7. Win grants a match summary/rewards and returns the player to the lobby; defeat ends the run cleanly and restores saved inventory/state.

Initial tuning target: 5 waves plus a final boss, 1–2 minute preparation breaks, and difficulty scaling by wave number rather than player count. Mob roster, spawn points, and boss abilities belong in config/data files and must be validated against Paper 1.21.1.

Required safety: cap active mobs, clean up match-owned entities on stop/restart, prevent natural-spawn interference, persist player snapshots before mutating inventory, and never let PvE mobs count as PvP eliminations.

## 3. City expansion

Before placing blocks, produce a parcel/road plan with player-scale measurements. Then build each structure as a reusable 3D coordinate plan with a distinct exterior and functional interior.

Priority districts:
1. Civic: police station, fire station, hospital.
2. Commercial: shopping arcade, convenience store, office tower lobby.
3. Transit: subway entrance, bus stop, underground platform.
4. Residential: low-rise apartments, detached homes, small courtyard.
5. Public space: park, plaza, sports court.

Quality rules:
- Narrow pedestrian-scale roads; avoid oversized empty road slabs.
- Vary building width, height, roofline, facade material, window rhythm, and entrance placement.
- Every public building has a recognizable entrance and navigable interior.
- No floating lamps, roofs, props, or unsupported geometry.
- Close the playable boundary with hills/forest/terrain so void is not visible.
- Keep a coordinate manifest and run overlap, support, void-exposure, and walkability checks after generation.

## 4. Additional systems worth adding (ordered)

### P0 — required for a reliable playable loop
- Match phase controller: lobby → draft → active → victory/defeat → cleanup.
- Match-owned entity registry and guaranteed cleanup.
- Kill/awakening HUD and post-match report.
- PvE wave/boss controller and configurable spawn points.
- Automated tests for solo population, PvP population, score thresholds, friendly-fire rejection, and reset behavior.

### P1 — adds meaningful replay value
- Mythic relics: choose one of two temporary run modifiers at selected wave breaks.
- Optional side objectives: rescue an NPC, secure a supply cache, disable a beacon.
- District events: blackout, toxic fog, storm, or enemy reinforcement with clear warning and counterplay.
- Boss phase changes with telegraphed attacks and weak points.
- Daily/weekly challenge definitions, but no pay-to-win progression.

### P2 — polish after balance is proven
- Ability mastery records across matches (cosmetic titles/weapon trims only).
- Best-time, highest-wave, and no-death records.
- Spectator/observer quality-of-life and replay-friendly match logs.
- Accessibility settings for HUD density, combat text, and warning sounds.

## 5. Architecture and acceptance gates

Suggested components:
- AbilityProgressionManager: match-scoped score, rank, thresholds, anti-duplicate reward IDs.
- AbilityUpgradeProfile: per-ability signature evolution metadata for all 50 IDs.
- PveExpeditionManager: wave schedule, mob tags, boss phases, victory/defeat.
- MatchEntityRegistry: ownership and cleanup for all spawned match entities.
- CityDistrictPlan: parcel layout, building manifests, and validation metadata.

Do not put all progression math directly into MatchManager. MatchManager should orchestrate lifecycle and delegate scoring/upgrade behavior.

Acceptance checklist:
- [ ] All 50 IDs resolve to an upgrade profile.
- [ ] All 50 active skills scale at each rank; all ultimates are checked.
- [ ] Weapon hit bonus, cooldown, healing, shield, movement, reveal, pull, and damage are verified in a live Paper 1.21.1 test.
- [ ] PvP SOLO still requires at least 2 players; TEAM rules remain unchanged.
- [ ] PVE starts with exactly 1 player and completes a full run.
- [ ] Enemy farming, duplicate deaths, team kills, disconnects, and match cleanup are tested.
- [ ] Player inventory, armor, effects, game mode, location, and health are restored on every exit path.
- [ ] City parcel/build validation passes before a server ZIP is called ready.
- [ ] Full server package and resource pack are built and tested together.

## Implementation order
1. Universal awakening manager + tests and HUD.
2. Wire actual ability effects for every ability ID.
3. PVE mode and wave/boss lifecycle.
4. Match entity ownership/cleanup and reconnect safety.
5. District plan, unique buildings, and geometry validation.
6. Balance pass, full server build, clean boot, and playable end-to-end test.

A feature is complete only after its acceptance checks pass; a roadmap entry is not evidence of implementation.
