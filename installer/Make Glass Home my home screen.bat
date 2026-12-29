@echo off
title Make Glass Home my home screen
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0home-screen.ps1" -Mode make
echo.
pause
