# CITY: AWAKENING v0.9.12 StartupFix2 — QA Report

## Passed static/package checks
- Server package ZIP integrity: passed.
- Embedded resource-pack ZIP integrity: passed.
- Root recovery copy and embedded resource-pack SHA-256 equality: checked by build script.
- Paper JAR present; package identifies Paper 1.21.1 build 133.
- CITY plugin JAR contains plugin.yml and its declared main class.
- CITY plugin class-file major version 65 (Java 21).
- WorldEdit and WorldGuard JARs contain plugin metadata.
- Resource pack: pack_format 34; 50 item model JSON files; Korean language file present.
- City world: level.dat and four MCA region files present; occupied chunk payloads decompressed successfully.
- Windows start.bat: UTF-8 BOM absent; CRLF line endings present; first line is exactly `@echo off`.
- Launcher checks Java 21, Paper, all three plugins, city world, resource pack, and EULA.
- EULA remains false in the distributed package. The launcher requests explicit Y/N confirmation; it writes eula=true only after Y.

## Runtime check attempted
- The Paper JAR was launched under Java 21 in an isolated temporary test folder with a temporary test-only EULA flag. Paperclip attempted to download `mojang_1.21.1.jar` and failed with `java.net.UnknownHostException: piston-data.mojang.com` because this build environment has no usable DNS/network access.
- This was an environmental download failure before the Paper server boot phase, not proof that the plugin or Paper runtime starts successfully.

## Not verified
- Complete Paper boot and plugin runtime loading.
- Client connection, resource-pack rendering, `/city` commands in-game, and 2+ player match flow.
- User PC network access and available memory.

## Operator action required
- Read https://aka.ms/MinecraftEULA. On first run, press Y only if you agree. Press N otherwise; server startup will stop.
- First Paper launch needs internet access to fetch the official Minecraft 1.21.1 server file.
