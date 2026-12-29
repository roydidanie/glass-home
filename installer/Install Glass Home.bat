@echo off
title Install Glass Home
rem Asks before it installs. Google TV stays the home screen.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0install-glass-home.ps1"
echo.
pause
