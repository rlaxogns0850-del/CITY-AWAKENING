CITY: AWAKENING — PAPER SERVER PACK v0.9.12 (STARTUP FIX 2 + ARENA 255)
===============================================================

SUPPORTED ENVIRONMENT
- Minecraft Java Edition 1.21.1
- Paper 1.21.1 build 133
- Java 21
- Server memory: 2 GB minimum heap / 6 GB maximum heap
- Default port: TCP 25565

FIRST START — WINDOWS
1. Extract the entire ZIP. Do not extract only selected files; keep the folder structure.
2. Install Java 21 and make sure `java -version` reports 21.
3. Read the Minecraft EULA: https://aka.ms/MinecraftEULA
4. Run start.bat.
5. If eula.txt is not already accepted, the launcher asks for Y/N. Press Y only if you have read and agree to the EULA. The launcher then writes and verifies `eula=true` in ASCII. Pressing N stops without starting the server.
6. The first Paper launch requires an internet connection so Paperclip can download the official Minecraft 1.21.1 server file from Mojang. Keep the network available until the first launch completes.
7. Wait until the console prints `Done`; then connect to `localhost` on the same PC.

The launcher does not accept the EULA on the operator's behalf. It records acceptance only after the operator explicitly presses Y in response to the prompt.

WHAT IS INCLUDED
- Paper 1.21.1 build 133
- CITY: AWAKENING plugin 0.9.12
- WorldEdit 7.3.8
- WorldGuard 7.0.12
- Pre-generated city_build world
- resourcepacks/CITY-AWAKENING-ResourcePack.zip
- A duplicate root-level resource pack copy for recovery if the resourcepacks folder was moved.

STARTUP CHECKS
- Java version, Paper JAR, CITY plugin JAR, WorldEdit, WorldGuard, city world data, and resource pack are checked before start.
- The Windows launcher is saved as UTF-8 without BOM so cmd.exe can execute the initial `@echo off` line correctly.
- If resourcepacks/CITY-AWAKENING-ResourcePack.zip is missing but the root-level recovery copy exists, start.bat restores it automatically.
- If the server exits with an error, start.bat prints the last 50 lines from logs/latest.log when available.

FIRST JOIN
- Connect to localhost.
- Confirm `/plugins` lists CityAwakening, WorldEdit, and WorldGuard as enabled.
- Run `/city status` to inspect game status.
- Run `/city visit` to load/visit the city world.
- For a first admin login, grant OP from the server console with `op <your Minecraft name>`.
- Stand at the intended lobby location and run `/city setlobby`.

CITY COMMANDS
- /city visit — load and visit the city world
- /city status — check server/match status
- /city stats [player|top] — check stats
- /city mode solo|team — choose match mode
- /city start — start a match
- /city cancel or /city stop — stop a match
- /city setlobby — set current position as lobby (admin)
- /city build — start city build operation (admin)
- /city buildcancel — cancel build operation (admin)
- /city reload — reload plugin settings

RESOURCE PACK
- Use the included resourcepacks/CITY-AWAKENING-ResourcePack.zip.
- For manual client installation, copy it to the client's `.minecraft/resourcepacks` folder and enable it in Options > Resource Packs.
- The current server.properties does not contain a public HTTPS resource-pack URL. Therefore the server does not automatically distribute the pack to clients. Automatic delivery needs a stable HTTPS host and the matching SHA-1 configured in server.properties.

CITY WORLD
- The pre-generated world is stored in city_build/.
- Game-start border: 255 x 255 blocks, centered at X=0, Z=0, matching opposite corner blocks (127, 101, -127) and (-127, 101, 127).
- Final shrinking border remains 24 blocks over 600 seconds.
- For an existing installation, stop the server and set `match.arena.border-start-size: 255` in `plugins/CityAwakening/config.yml`, then restart.
- Keep the city_build folder and all region/*.mca files together. Do not rename or overwrite it.
- Back up the folder before making world edits.

NETWORK
- Default port: TCP 25565.
- Local test: localhost.
- Remote players may need Windows Firewall permission and router port forwarding.
- Keep online-mode=true for a public server.

VERIFICATION LIMITS
- Verified in this build: ZIP integrity, resource-pack ZIP integrity and matching duplicate, plugin metadata/main class, Java 21 class-file version, support plugin metadata, 50 item model JSON files, Korean language file, and the city world's MCA chunk payloads.
- The Paper server process was launched in the build environment for a runtime test, but Paperclip could not download the official Mojang 1.21.1 server file because that environment cannot resolve piston-data.mojang.com (UnknownHostException). Thus a complete Paper startup, plugin runtime loading, client rendering, and multiplayer match have NOT been verified here.
- On the user's PC, first startup requires working internet access. If it fails, capture the full console output and logs/latest.log.

VERSION NOTES
- The CITY: AWAKENING plugin binary remains unchanged at 0.9.12.
- This packaging revision changes only startup handling, EULA confirmation flow, resource-pack recovery, and documentation.
