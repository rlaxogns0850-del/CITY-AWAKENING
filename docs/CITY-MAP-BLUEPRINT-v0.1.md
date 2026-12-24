# CITY: AWAKENING — City Map Blueprint v0.11.0

## Confirmed implementation

This document describes the current Paper 1.21.1 city generator, not the superseded 256×256 concept sketch.

- Build target: dedicated void world `city_build`.
- Footprint: 448×448 blocks, local X/Z from -224 through 223.
- Build volume: 80 blocks high, placed at world Y=100 through Y=179.
- Construction: deterministic coordinate cuboids, written in bounded batches of 1,200 blocks per server tick.
- Before construction, the generator scans the entire 448×448×80 volume and aborts if any block is not air.
- The city is rebuilt as a new plan. Existing city/world terrain is not silently overwritten.
- No flowers or flower pots are used as decorative items. The small-home planter/pot detail was replaced with a lantern.

## Street plan

The road grid is deliberately sized for player-scale movement.

| Road type | Width | Implementation |
|---|---:|---|
| Primary north/south and east/west carriageway | 7 blocks | Black-concrete lanes, center dash markings |
| Primary avenue curb strips | 2 blocks each side | Smooth stone |
| Primary avenue pedestrian edge strips | 2 blocks each side | Light-gray concrete |
| District avenues | 5 blocks | At X/Z = -98 and 98 |
| Local streets | 3 blocks | Fine neighborhood grid |
| Perimeter ring road | 5 blocks | Continuous four-sided route |

Crosswalks, curb ramps, lane markings, bus shelters, taxi pull-ins, street lamps, benches and kiosks break up the road grid. The avenue was narrowed from the earlier 11-block carriageway.

## Districts and architecture

The current blueprint places 38 named building lots using 18 architectural styles:

- Office, museum, school, library, transit, hospital, laboratory and hotel.
- Residential, fire station, arcade, cinema, market, parking and police.
- Mansion, civic hall and restaurant.

Each building is generated with a style palette, front orientation, facade window rhythm, corner columns/fins, signage, entrance opening, floor slabs, ceiling lights, a rear stairwell, purpose-oriented interior furniture and a roof treatment. Rooftop treatment varies by plot variant; residential buildings can receive balconies.

Special landmarks include:
- A central civic square and multi-level fountain.
- A multi-tier stadium with seating decks, pitch, roof ring and light towers.
- A neighborhood park with pond, bridges, pavilion, observation deck, court and trees.
- Six small homes with different wall/roof/trim palettes.
- Four kiosks and four bus shelters.
- Four-sided mountain ridges, a continuous grass apron, retaining wall/lookout edge and two staggered spruce belts to hide the distant void.

The outer ridges are generated as layered stone/andesite with dirt and grass caps; spruce trunks and canopies sit between the ring road and ridge. Street and rooftop greenery uses leaves/moss blocks rather than flowers.

## Generation and safety

`CityMapBuilder` creates or loads `city_build` using the custom void generator. It scans the complete build volume for air before placing any blocks. Construction is spread across ticks; the administrator can cancel the operation, and an owner disconnect stops an owned build. The completed world receives a `CITY-AWAKENING-GENERATED` marker and is saved by Minecraft on clean server shutdown.

The marker is a generator-completion marker, not proof of a visual QA pass.

## Validation gates

Automated tests check:
- All 38 building footprints are unique and stay within the 448×448 map.
- Buildings, stadium, park, homes, kiosks and bus stops do not overlap tested road corridors or each other.
- The 18 architectural styles, entrances, facade details, interior systems and lighting systems are present.
- All emitted cuboids fit within X/Z -224..223 and local Y 0..79.
- The natural ridge skyline remains within the build volume and rises above the tallest modeled roof details.
- Primary carriageways remain 7 blocks wide and flower/flower-pot decoration is absent.

Still requiring human Minecraft-client inspection:
- All building floors, doors, stairs and corridor clearances.
- Roof coverage, facade appearance, collision, lighting at night and in interiors.
- Whether the mountain/tree perimeter completely hides the void from every playable view.
- Movement/combat routes and performance during a real 2–16 player session.

No map is called visually complete until those client-side checks have been performed.
