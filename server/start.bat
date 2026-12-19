@echo off
setlocal EnableExtensions
chcp 65001 >nul
title CITY: AWAKENING - Paper 1.21.1

pushd "%~dp0"
if errorlevel 1 goto :path_error

echo ==================================================
echo            CITY: AWAKENING v0.9.12
echo              Paper 1.21.1 Server
echo ==================================================
echo.

echo [1/7] Checking Java 21...
where java >nul 2>nul
if errorlevel 1 goto :java_missing

set "JAVA_SPEC="
for /f "tokens=3" %%V in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /c:"java.specification.version ="') do set "JAVA_SPEC=%%V"
if not "%JAVA_SPEC%"=="21" goto :java_wrong

echo [2/7] Checking Paper server...
if not exist "paper-1.21.1.jar" goto :paper_missing

echo [3/7] Checking CITY plugin...
if not exist "plugins\CITY-AWAKENING-0.9.12.jar" goto :city_plugin_missing

echo [4/7] Checking required support plugins...
if not exist "plugins\worldedit-bukkit-7.3.8.jar" goto :worldedit_missing
if not exist "plugins\worldguard-bukkit-7.0.12.jar" goto :worldguard_missing

echo [5/7] Checking city world...
if not exist "city_build\level.dat" goto :world_missing
if not exist "city_build\region\r.0.0.mca" goto :world_region_missing
if not exist "city_build\CITY-AWAKENING-GENERATED" goto :world_marker_missing

echo [6/7] Checking resource pack...
if not exist "resourcepacks\CITY-AWAKENING-ResourcePack.zip" (
    if exist "CITY-AWAKENING-ResourcePack-v0.9.12.zip" (
        if not exist "resourcepacks" mkdir "resourcepacks"
        copy /y "CITY-AWAKENING-ResourcePack-v0.9.12.zip" "resourcepacks\CITY-AWAKENING-ResourcePack.zip" >nul
    )
)
if not exist "resourcepacks\CITY-AWAKENING-ResourcePack.zip" goto :resourcepack_missing

echo [7/7] Checking Minecraft EULA...
if not exist "eula.txt" goto :eula_missing
findstr /i /r /c:"^[ ]*eula[ ]*=[ ]*true[ ]*$" "eula.txt" >nul 2>nul
if not errorlevel 1 goto :eula_ok

echo.
echo The Minecraft EULA must be read before accepting it.
echo EULA: https://aka.ms/MinecraftEULA
echo.
choice /c YN /n /m "Have you read and agree to the Minecraft EULA? Press Y or N: "
if errorlevel 2 goto :eula_declined
> "eula.txt" echo eula=true
findstr /i /r /c:"^[ ]*eula[ ]*=[ ]*true[ ]*$" "eula.txt" >nul 2>nul
if errorlevel 1 goto :eula_write_failed

echo [OK] EULA acceptance saved after your confirmation.

:eula_ok
echo.
echo [OK] All local checks passed.
echo [INFO] Starting Paper. The first launch needs internet access so Paper can download the official Minecraft 1.21.1 server file.
echo [INFO] When the console shows Done, connect to localhost.
echo [INFO] To stop safely, type stop in the server console.
echo.
java -Dfile.encoding=UTF-8 -Xms2G -Xmx6G -jar "paper-1.21.1.jar" --nogui
set "SERVER_EXIT=%ERRORLEVEL%"
echo.
echo ==================================================
echo Server process ended. Exit code: %SERVER_EXIT%
echo ==================================================
if not "%SERVER_EXIT%"=="0" (
    if exist "logs\latest.log" (
        echo.
        echo Last lines from logs\latest.log:
        powershell -NoProfile -Command "Get-Content -LiteralPath 'logs/latest.log' -Tail 50"
    )
)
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
echo [ERROR] Java 21 is required. Detected: %JAVA_SPEC%
java -version
goto :failed
:paper_missing
echo [ERROR] paper-1.21.1.jar is missing.
goto :failed
:city_plugin_missing
echo [ERROR] plugins\CITY-AWAKENING-0.9.12.jar is missing.
goto :failed
:worldedit_missing
echo [ERROR] WorldEdit 7.3.8 is missing from plugins\.
goto :failed
:worldguard_missing
echo [ERROR] WorldGuard 7.0.12 is missing from plugins\.
goto :failed
:world_missing
echo [ERROR] city_build\level.dat is missing.
goto :failed
:world_region_missing
echo [ERROR] city_build\region data is missing.
goto :failed
:world_marker_missing
echo [ERROR] City world generation marker is missing.
goto :failed
:resourcepack_missing
echo [ERROR] Resource pack ZIP is missing. Re-extract the complete server ZIP.
goto :failed
:eula_missing
echo [ERROR] eula.txt is missing.
goto :failed
:eula_declined
echo [STOP] The EULA was not accepted. The server will not start.
goto :failed
:eula_write_failed
echo [ERROR] Could not save or verify eula=true in eula.txt.
goto :failed
:failed
echo.
echo Startup stopped. No server process was started.
pause
popd
exit /b 1
