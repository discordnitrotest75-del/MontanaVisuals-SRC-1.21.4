@echo off
chcp 65001 >nul
cd /d "%~dp0"
powershell -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0BUILD-RELEASE.ps1" -AdminOnly
if errorlevel 1 pause
