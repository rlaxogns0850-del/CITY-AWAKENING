@echo off
setlocal EnableExtensions
title CITY: AWAKENING - Paper 1.21.1

pushd "%~dp0"
if errorlevel 1 goto :path_error

echo ==================================================
echo           CITY: AWAKENING v0.11.0
echo             Paper 1.21.1 Server
echo ==================================================
echo.

echo [1/8] Checking Java 21...
where java >nul 2>nul
if errorlevel 1 goto :java_missing
set "JAVA_SPEC="
for /f "tokens=3" %%V in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /c:"java.specification.version ="') do set "JAVA_SPEC=%%V"
if not "%JAVA_SPEC%"=="21" goto :java_wrong

echo [2/8] Checking Paper server...
if not exist "paper-1.21.1.jar" goto :paper_missing

echo [3/8] Checking CITY plugin...
if not exist "plugins\CITY-AWAKENING-0.11.0.jar" goto :city_plugin_missing

echo [4/8] Checking required plugins...
if not exist "plugins\worldedit-bukkit-7.3.8.jar" goto :worldedit_missing
if not exist "plugins\worldguard-bukkit-7.0.12.jar" goto :worldguard_missing

echo [5/8] Checking 448x448 city world...
if not exist "city_build\level.dat" goto :world_missing
if not exist "city_build\region" goto :world_region_missing
if not exist "city_build\CITY-AWAKENING-GENERATED" goto :world_marker_missing
findstr /c:"human-scale-parcel-plan-448x448" "city_build\CITY-AWAKENING-GENERATED" >nul
if errorlevel 1 goto :old_world

echo [6/8] Checking floating lobby world...
if not exist "city_lobby\level.dat" goto :lobby_world_missing
if not exist "city_lobby\region" goto :lobby_region_missing
if not exist "city_lobby\CITY-LOBBY-GENERATED" goto :lobby_marker_missing
findstr /c:"floating lobby v0.11.0" "city_lobby\CITY-LOBBY-GENERATED" >nul
if errorlevel 1 goto :old_lobby

echo [7/8] Checking resource pack...
if not exist "resourcepacks\CITY-AWAKENING-ResourcePack.zip" (
  if exist "CITY-AWAKENING-ResourcePack-v0.11.0.zip" (
    if not exist "resourcepacks" mkdir "resourcepacks"
    copy /y "CITY-AWAKENING-ResourcePack-v0.11.0.zip" "resourcepacks\CITY-AWAKENING-ResourcePack.zip" >nul
  )
)
if not exist "resourcepacks\CITY-AWAKENING-ResourcePack.zip" goto :resourcepack_missing

echo [8/8] Checking Minecraft EULA...
if not exist "eula.txt" goto :eula_missing
findstr /i /r /c:"^eula=true$" "eula.txt" >nul 2>nul
if not errorlevel 1 goto :eula_ok
echo.
echo Read the Minecraft EULA first: https://aka.ms/MinecraftEULA
choice /c YN /n /m "Have you read and accepted the EULA? Y/N: "
if errorlevel 2 goto :eula_declined
> "eula.txt" echo eula=true
findstr /i /r /c:"^eula=true$" "eula.txt" >nul 2>nul
if errorlevel 1 goto :eula_write_failed
echo [OK] EULA acceptance saved after your confirmation.

:eula_ok
echo.
echo [OK] All pre-launch checks passed.
echo [INFO] Starting server. Type stop in the console to shut it down.
echo.
java -Dfile.encoding=UTF-8 -Xms2G -Xmx6G -jar "paper-1.21.1.jar" --nogui
set "SERVER_EXIT=%ERRORLEVEL%"
echo.
echo Server stopped. Exit code: %SERVER_EXIT%
if not "%SERVER_EXIT%"=="0" if exist "logs\latest.log" powershell -NoProfile -Command "Get-Content -LiteralPath 'logs/latest.log' -Tail 50"
pause
popd
exit /b %SERVER_EXIT%

:path_error
echo [ERROR] Could not open the server folder.
goto :failed
:java_missing
echo [ERROR] Java was not found. Install Java 21 and check PATH.
goto :failed
:java_wrong
echo [ERROR] Java 21 is required. Detected version: %JAVA_SPEC%
java -version
goto :failed
:paper_missing
echo [ERROR] paper-1.21.1.jar is missing.
goto :failed
:city_plugin_missing
echo [ERROR] plugins\CITY-AWAKENING-0.11.0.jar is missing.
goto :failed
:worldedit_missing
echo [ERROR] WorldEdit 7.3.8 is missing.
goto :failed
:worldguard_missing
echo [ERROR] WorldGuard 7.0.12 is missing.
goto :failed
:world_missing
echo [ERROR] city_build\level.dat is missing.
goto :failed
:world_region_missing
echo [ERROR] city_build\region is missing.
goto :failed
:world_marker_missing
echo [ERROR] City world marker is missing.
goto :failed
:old_world
echo [ERROR] Replace city_build with the v0.13.0 city world from this server pack.
goto :failed
:lobby_world_missing
echo [ERROR] city_lobby\level.dat is missing.
goto :failed
:lobby_region_missing
echo [ERROR] city_lobby\region is missing.
goto :failed
:lobby_marker_missing
echo [ERROR] Lobby world marker is missing.
goto :failed
:old_lobby
echo [ERROR] Replace city_lobby with the v0.11.0 lobby world from this server pack.
goto :failed
:resourcepack_missing
echo [ERROR] The resource pack ZIP is missing. Extract the complete server pack again.
goto :failed
:eula_missing
echo [ERROR] eula.txt is missing.
goto :failed
:eula_declined
echo [STOPPED] The server will not run without your EULA acceptance.
goto :failed
:eula_write_failed
echo [ERROR] Could not save or verify eula=true in eula.txt.
goto :failed
:failed
echo.
echo Server startup was stopped. Check the error above.
pause
popd
exit /b 1
