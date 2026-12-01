@echo off
chcp 65001 >nul
xcopy /E /I /Y /Q "%~dp0files" "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\" >nul
echo Откат выполнен.
pause
