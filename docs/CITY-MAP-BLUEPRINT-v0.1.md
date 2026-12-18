# CITY: AWAKENING — City Map Blueprint v0.1

## Goal
A compact, fully traversable futuristic combat city for Minecraft Java 1.21.1 / Paper. The city is designed as a deterministic voxel build: every district, building, floor, room, corridor, stairwell, facade, roof, and light is defined by coordinates and generated in a repeatable order.

## Hard requirements
- No flowers or flower pots are used as decoration.
- Buildings must have usable interiors, not hollow shells.
- Every major building has a roof, accessible entrance, floor-to-floor circulation, and lighting.
- Keep routes readable for combat: multiple entrances, windows, alleys, roof access, and cover.
- Use controlled asymmetry in facade details while preserving structural symmetry where intended.
- Build in bounded batches to avoid freezing the Paper main thread.
- Never overwrite existing terrain without an explicit confirmation or a dedicated empty-world build target.

## Coordinate plan
- Build origin: the admin's current block position, snapped to chunk-aligned X/Z.
- Footprint: 256 x 256 blocks, from origin (-128, -128) to (+127, +127).
- Ground plane: Y=80 (configurable); the generator first checks the selected build area and refuses if it is not an approved empty build world/area.
- Main north-south boulevard: X=-10..10.
- Main east-west avenue: Z=-10..10.
- Central plaza: X=-30..30, Z=-30..30.
- Four combat districts occupy the NW, NE, SW, SE quadrants.
- Perimeter roads and alleys connect every district.

## Districts and buildings
1. Central transit / command hub (center): 39 x 31 footprint, 3 floors plus rooftop, large atrium, reception, ticket/control desks, side corridors, stairwells, roof access.
2. NW office tower: 27 x 27 footprint, 7 floors, lobby, open office floors, meeting rooms, service core, roof machinery.
3. NE shopping / food hall: 35 x 25 footprint, 2 floors, storefronts, counters, storage, seating, back corridors. No flower displays.
4. SW residential block: 29 x 25 footprint, 5 floors, apartments with doors, beds, tables, kitchens, bathrooms, shared stairwell.
5. SE research / medical center: 31 x 27 footprint, 4 floors, reception, labs, treatment rooms, storage, observation rooms, roof plant.
6. West parking / service garage: 35 x 23 footprint, 3 levels, ramps, pillars, parking bays, maintenance room.
7. East security / utilities building: 25 x 21 footprint, 3 floors, control room, equipment room, generator room.
8. Four small alley structures: kiosks, maintenance sheds, and connecting passages.

## Construction layers
1. Validate target world, height limits, chunk availability, and protected-region constraints.
2. Clear only the approved footprint.
3. Lay foundation and street subgrade.
4. Lay roads, sidewalks, curbs, crosswalks, plaza hardscape, and drainage.
5. Construct building foundations and floor slabs.
6. Construct load-bearing columns, perimeter walls, facade modules, and windows.
7. Construct interior partitions, doors, stairs, corridors, and service shafts.
8. Place functional interior furniture and cover objects.
9. Construct roofs, parapets, rooftop access, and HVAC details.
10. Add street lights, ceiling lights, signage, and navigation landmarks.
11. Run geometric and lighting validation; produce a report.

## Material palette
- Primary structure: stone bricks, smooth stone, polished andesite, deepslate tiles.
- Futuristic facade: cyan/light-blue stained glass, tinted glass, iron blocks, smooth quartz, gray concrete.
- Accent: cyan concrete, blue concrete, copper details, sea lanterns, end rods.
- Interior: smooth quartz, light gray concrete, polished diorite, dark oak, iron doors, glass panes.
- Road: black concrete, gray concrete, smooth stone, yellow/white concrete markings.
- No flowers, flower pots, leaf hedges, or decorative plant beds in this first pass.

## Validation gates
- All building footprints fit within the 256 x 256 boundary.
- Every building has a roof and at least one accessible entrance.
- Every floor is connected by stairs.
- Interior rooms have at least one light source; no intentionally dark rooms.
- Walkable corridors are at least 2 blocks wide where practical.
- No floating blocks or unsupported decorative clusters.
- Check facade symmetry and deliberate asymmetry separately.
- Check roof coverage, doors, windows, and collision clearance.
- Verify no flower / flower-pot blocks exist in the generated footprint.
- Test navigation from all four perimeter approaches to the central plaza.
- Test combat routes between every district and at least two roof routes.

## Delivery policy
The first implementation is a generator-driven build in a dedicated empty world, not a claim that a finished world file already exists. A world export is only deliverable after the generator has run on a Paper server, the resulting world has been inspected, and the server has been stopped cleanly.
