# CITY: AWAKENING — City Generator v0.4.0

## Implemented in source
- `/city build` creates or loads the dedicated `city_build` world, teleports the administrator to its build origin, and starts the build.
- `/city visit` loads the completed city world and teleports any player with `cityawakening.visit` permission (default true).
- A custom void chunk generator is used when `city_build` does not exist.
- Before writing any city blocks, the generator checks the full 256 x 256 x 52 build volume for air. Existing blocks cause a safe abort.
- The build is split into 1,200 block writes per server tick to reduce long main-thread stalls.
- `/city buildcancel` stops the current operation. If cancelled after block placement starts, already placed blocks remain; the world must be recreated manually before a fresh build.
- The builder stops if its owner disconnects or the plugin shuts down.
- The administrator receives temporary flight during generation to avoid falling into the void; previous flight settings are restored on completion/cancellation.
- No flowers, flower pots, leaves, or decorative plant beds are part of the build plan.

## Planned city layout
- 256 x 256 block footprint, with a central hardscape plaza and primary/secondary roads.
- Central transit/command hub.
- Seven-floor office tower.
- Two-floor shopping/food hall.
- Five-floor residential building.
- Four-floor research/medical building.
- Three-level parking garage.
- Three-floor security/utilities building.
- Four small service kiosks.
- Repeating facade window bands, rooftop parapets, stair cores, furniture/fixtures, and interior ceiling lights.

## How to use
1. Install the v0.4.0 plugin in a Paper 1.21.1 server running Java 21.
2. Join as an operator.
3. Run `/city build`.
4. Wait for the empty-volume scan and batched construction to finish. Do not disconnect or stop the server during generation.
5. The resulting world is named `city_build` and is saved by Minecraft when the server shuts down cleanly.

## Important limitations — not yet verified
- Source code, a successful server boot, and a generated world are verified separately. The CI run generated the city world and cleanly saved it.
- A real `city_build` world was generated in the Paper 1.21.1 CI smoke test and included in the v0.4.0 server-pack artifact. The generated world contains four Anvil region files and a saved `level.dat`.
- The generated build placed 159,371 blocks. No human in-game visual inspection has yet been performed for interiors, roof coverage, lighting, collision, stair navigation, or combat routes.
- Some furniture and interior partitions are first-pass block arrangements, not polished room-by-room architecture.
- No real multiplayer combat session has been tested on the city map.
- If generation is interrupted after placement begins, the partial world is not automatically rolled back.

## Required QA before calling the map complete
- Build the world on Paper 1.21.1 and wait for the completion message.
- Inspect all four city quadrants and every building floor.
- Check all roofs, entrances, stairwells, corridors, and windows.
- Check for dark spots at night and inside every room.
- Confirm no flowers/flower pots are present.
- Test all major routes and rooftop access in survival/adventure movement.
- Run a 2–16 player movement/combat test and profile server tick time.
- Export and archive the actual world only after clean shutdown and successful inspection.
