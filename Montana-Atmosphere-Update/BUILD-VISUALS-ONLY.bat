@echo off
chcp 65001 >nul
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0project\BUILD-NEXT.ps1" -NoLaunch -VisualsOnly
pause
