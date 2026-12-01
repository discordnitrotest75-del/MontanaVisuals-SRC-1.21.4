@echo off
chcp 65001 >nul
xcopy /E /I /Y /Q "%~dp0files" "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\" >nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\launcher\src\Hero.cs" 2>nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\launcher\src\Particles.cs" 2>nul
echo Откат выполнен.
pause
