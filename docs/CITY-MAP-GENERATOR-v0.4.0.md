# CITY: AWAKENING — City Generator v0.11.0

## Current implementation

- Target: Minecraft Java 1.21.1 / Paper 1.21.1 / Java 21.
- World: dedicated `city_build` void world.
- Footprint: 448×448 blocks (X/Z -224..223).
- Vertical build volume: local Y 0..79, placed at world Y=100..179.
- Geometry source: `CityBlueprint.create()`, a deterministic coordinate-based cuboid blueprint.
- Construction rate: 1,200 block placements per server tick.
- Safety: the full 448×448×80 target volume is scanned first; any non-air block aborts the build.
- Completion marker: `CITY-AWAKENING-GENERATED`, written after all planned cuboids are placed.
- An owner logout stops an owner-started build; `/city buildcancel` stops the active generation.

## Build steps

1. Install the current plugin into Paper 1.21.1 and start with Java 21.
2. Make sure `city_build` is a new, empty dedicated world.
3. Run `/city build` as an operator (or use the console build command).
4. Wait for the 448×448×80 air-volume scan to finish.
5. Let the coordinate build complete. Do not disconnect the administrator during a player-owned build.
6. Visit the result with `/city visit`.
7. Stop the server cleanly to ensure the generated Anvil region data is saved.

## Current map composition

- 38 distinct building lots across 18 architectural styles.
- Central civic plaza and fountain.
- Stadium, neighborhood park and six individually styled small homes.
- Four kiosks and four bus shelters.
- 7-block primary carriageways, 5-block district avenues, 3-block local streets and a 5-block ring road, with curbs, pedestrian strips, crosswalks and road markings.
- Mountain ridges, grass apron, retaining edges and two spruce belts around the map.
- No flower or flower-pot decoration. Tree/roof greenery uses leaves and moss blocks.

Buildings include individual material palettes, front orientations, floor layouts, facade/window details, entrance openings, signs, stairwells, ceiling lights, style-specific interiors and varied roof features.

## Automated verification

The current test suite checks building count/style coverage, footprint overlap, road corridors, special landmarks, home/kiosk/bus-stop positions, emitted cuboid bounds, height limits, stairwell/interior/lighting wiring and the 7-block primary avenue / no-flower rules.

Paper integration automation has also started the server, generated the city world and exercised the match flow with protocol clients. That automation is not a substitute for human visual inspection in the Minecraft client.

## Known unverified items

The source and automated geometry tests do not prove that every room, roof, door, stairwell, corridor and route feels correct when played. A human client-side pass is still required for:
- Four-quadrant visual inspection and all building floors.
- Roof seams, floating blocks, wall/window openings and collision.
- Night lighting and interior brightness.
- Mountain/tree edge coverage from ground level and elevated rooftops.
- Navigation, combat routes and 2–16 player performance.
- Final export of a cleanly saved world into the server package.

Do not treat the generator marker, source checks or CI protocol success as a completed visual map review.
