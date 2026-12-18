# Open-source map-building tools

The server package includes the following upstream plugins for Paper 1.21.1.

## WorldEdit 7.3.8
Use it to build the city and arena with selections, block fills, copy/paste and schematics.

Typical operator workflow:
1. `//wand` — get the selection wand.
2. Select two corners with left/right click.
3. `//set <block>` — fill the selected region.
4. `//copy` then `//paste` — duplicate building sections.
5. `//schem save city_block` — save a schematic.
6. `//schem load city_block` then `//paste` — reuse a saved structure.

Official project: https://github.com/EngineHub/WorldEdit
Version for this server: 7.3.8, compatible with Bukkit/Paper 1.21.1.
License: GPL-3.0-only.

## WorldGuard 7.0.12
Use it after the map exists to protect the lobby and administrative areas.

Example:
1. Select the lobby cuboid with WorldEdit.
2. `/rg define lobby`
3. `/rg flag lobby pvp deny`
4. `/rg flag lobby build deny`

Create separate regions for the lobby, spawn, and protected backstage areas. Do not apply a global build-deny rule until the actual arena and map-editing workflow is understood.

Official project: https://github.com/EngineHub/WorldGuard
Version for this server: 7.0.12, compatible with Minecraft 1.21-1.21.1.
License: LGPL-3.0-only.

## Why these tools
WorldEdit provides reliable selection/schematic operations; WorldGuard adds region-level protection. This is safer than hand-writing all map placement operations and makes it easier to build and revise the city in repeatable chunks.

These tools do not generate the CITY: AWAKENING city map automatically. The actual map layout still needs to be designed, built, and visually checked.
