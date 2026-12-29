@echo off
title Restore Google TV
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0home-screen.ps1" -Mode restore
echo.
pause
