# PvE expedition balance update

This change tunes cooperative PvE without changing SOLO or TEAM PvP balance.

- Expeditions begin at midnight (world time 18000) and pause the daylight cycle for the duration of the run.
- The arena's original time and daylight-cycle gamerule are restored when the expedition ends or is stopped.
- Player-attributed damage against tagged expedition enemies is multiplied by 1.30. This covers direct melee, player-fired projectiles, and ability damage attributed to the player.
- Incoming damage to active expedition members is multiplied by 0.75.
- Wave 5 is reduced from 13 enemies for solo / 19 for four players to 8 / 11 respectively.
- Wave 5 now has one elite captain and one Ravager; the remaining enemies alternate between Vindicators and Pillagers.
- PvE tuning is configurable in `plugins/CityAwakening/config.yml` under `pve`.

Regression tests cover the wave-five party scaling and combat multiplier bounds. Paper integration verification remains required before treating the change as fully validated in-game.
