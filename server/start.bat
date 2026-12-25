@echo off
setlocal EnableExtensions
chcp 65001 >nul
title CITY: AWAKENING - Paper 1.21.1

pushd "%~dp0"
if errorlevel 1 goto :path_error

echo ==================================================
echo            CITY: AWAKENING v0.11.0
echo              Paper 1.21.1 Server
echo ==================================================
echo.

echo [1/7] Java 21 확인 중...
where java >nul 2>nul
if errorlevel 1 goto :java_missing
set "JAVA_SPEC="
for /f "tokens=3" %%V in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /c:"java.specification.version ="') do set "JAVA_SPEC=%%V"
if not "%JAVA_SPEC%"=="21" goto :java_wrong

echo [2/7] Paper 서버 확인 중...
if not exist "paper-1.21.1.jar" goto :paper_missing

echo [3/7] CITY 플러그인 확인 중...
if not exist "plugins\CITY-AWAKENING-0.11.0.jar" goto :city_plugin_missing

echo [4/7] 필수 보조 플러그인 확인 중...
if not exist "plugins\worldedit-bukkit-7.3.8.jar" goto :worldedit_missing
if not exist "plugins\worldguard-bukkit-7.0.12.jar" goto :worldguard_missing

echo [5/7] 448x448 도시 월드 확인 중...
if not exist "city_build\level.dat" goto :world_missing
if not exist "city_build\region" goto :world_region_missing
if not exist "city_build\CITY-AWAKENING-GENERATED" goto :world_marker_missing
findstr /c:"human-scale-parcel-plan-448x448" "city_build\CITY-AWAKENING-GENERATED" >nul
if errorlevel 1 goto :old_world

echo [6/8] 전용 대기실 월드 확인 중...
if not exist "city_lobby\level.dat" goto :lobby_world_missing
if not exist "city_lobby\region" goto :lobby_region_missing
if not exist "city_lobby\CITY-LOBBY-GENERATED" goto :lobby_marker_missing
findstr /c:"floating lobby v0.11.0" "city_lobby\CITY-LOBBY-GENERATED" >nul
if errorlevel 1 goto :old_lobby

echo [7/8] 리소스팩 확인 중...
if not exist "resourcepacks\CITY-AWAKENING-ResourcePack.zip" (
  if exist "CITY-AWAKENING-ResourcePack-v0.11.0.zip" (
    if not exist "resourcepacks" mkdir "resourcepacks"
    copy /y "CITY-AWAKENING-ResourcePack-v0.11.0.zip" "resourcepacks\CITY-AWAKENING-ResourcePack.zip" >nul
  )
)
if not exist "resourcepacks\CITY-AWAKENING-ResourcePack.zip" goto :lobby_world_missing
echo [ERROR] city_lobby\level.dat 파일이 없습니다.
goto :failed
:lobby_region_missing
echo [ERROR] city_lobby\region 폴더가 없습니다.
goto :failed
:lobby_marker_missing
echo [ERROR] 대기실 월드 생성 마커가 없습니다.
goto :failed
:old_lobby
echo [ERROR] 이전 버전 대기실 월드입니다. v0.11.0 패키지의 city_lobby 폴더로 교체하세요.
goto :failed
:resourcepack_missing

echo [8/8] Minecraft EULA 확인 중...
if not exist "eula.txt" goto :eula_missing
findstr /i /r /c:"^eula=true$" "eula.txt" >nul 2>nul
if not errorlevel 1 goto :eula_ok
echo.
echo Minecraft EULA를 먼저 읽어 주세요: https://aka.ms/MinecraftEULA
choice /c YN /n /m "EULA를 읽고 동의하셨습니까? Y 또는 N: "
if errorlevel 2 goto :eula_declined
> "eula.txt" echo eula=true
findstr /i /r /c:"^eula=true$" "eula.txt" >nul 2>nul
if errorlevel 1 goto :eula_write_failed
echo [OK] 사용자 확인 후 EULA 동의 설정을 저장했습니다.

:eula_ok
echo.
echo [OK] 모든 사전 검사를 통과했습니다.
echo [INFO] 서버를 시작합니다. 종료하려면 콘솔에 stop을 입력하세요.
echo.
java -Dfile.encoding=UTF-8 -Xms2G -Xmx6G -jar "paper-1.21.1.jar" --nogui
set "SERVER_EXIT=%ERRORLEVEL%"
echo.
echo 서버가 종료되었습니다. 종료 코드: %SERVER_EXIT%
if not "%SERVER_EXIT%"=="0" if exist "logs\latest.log" powershell -NoProfile -Command "Get-Content -LiteralPath 'logs/latest.log' -Tail 50"
pause
popd
exit /b %SERVER_EXIT%

:path_error
echo [ERROR] 서버 폴더를 열 수 없습니다.
goto :failed
:java_missing
echo [ERROR] Java를 찾을 수 없습니다. Java 21 설치와 PATH를 확인하세요.
goto :failed
:java_wrong
echo [ERROR] Java 21이 필요합니다. 현재 버전: %JAVA_SPEC%
java -version
goto :failed
:paper_missing
echo [ERROR] paper-1.21.1.jar 파일이 없습니다.
goto :failed
:city_plugin_missing
echo [ERROR] CITY-AWAKENING-0.11.0.jar 파일이 없습니다.
goto :failed
:worldedit_missing
echo [ERROR] WorldEdit 7.3.8이 없습니다.
goto :failed
:worldguard_missing
echo [ERROR] WorldGuard 7.0.12가 없습니다.
goto :failed
:world_missing
echo [ERROR] city_build\level.dat 파일이 없습니다.
goto :failed
:world_region_missing
echo [ERROR] city_build\region 폴더가 없습니다.
goto :failed
:world_marker_missing
echo [ERROR] 도시 생성 마커가 없습니다.
goto :failed
:old_world
echo [ERROR] 이전 도시 월드입니다. v0.11.0 패키지의 v0.13.0 city_build 폴더를 통째로 교체하세요.
goto :failed
:resourcepack_missing
echo [ERROR] 리소스팩 ZIP이 없습니다. 서버 ZIP을 다시 완전히 압축 해제하세요.
goto :failed
:eula_missing
echo [ERROR] eula.txt 파일이 없습니다.
goto :failed
:eula_declined
echo [중단] EULA에 동의하지 않아 서버를 실행하지 않습니다.
goto :failed
:eula_write_failed
echo [ERROR] eula.txt에 eula=true를 저장하거나 확인하지 못했습니다.
goto :failed
:failed
echo.
echo 서버 시작이 중단되었습니다. 위 오류를 확인해 주세요.
pause
popd
exit /b 1
