@echo off
chcp 65001 > nul
title CITY: AWAKENING - Paper 1.21.1
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Java 21이 설치되어 있지 않거나 PATH에 등록되어 있지 않습니다.
  pause
  exit /b 1
)
if not exist "eula.txt" (
  echo eula.txt 파일이 없습니다.
  pause
  exit /b 1
)
findstr /i "eula=true" eula.txt >nul
if errorlevel 1 (
  echo Minecraft EULA를 읽고 동의한 경우에만 eula.txt를 eula=true로 바꾸세요.
  pause
  exit /b 1
)
java -Xms2G -Xmx6G -jar paper-1.21.1.jar --nogui
pause
