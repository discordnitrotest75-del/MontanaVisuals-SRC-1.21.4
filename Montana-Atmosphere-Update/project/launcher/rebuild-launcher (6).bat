@echo off
cd /d "%~dp0"

echo ============================================================
echo   Rebuild the launcher from source (new design)
echo ============================================================
echo.

if not exist "build-launcher.ps1" (
    echo [ERROR] build-launcher.ps1 is not here.
    echo Put this .bat INSIDE the folder:
    echo   Montana-Atmosphere-Update\project\launcher
    echo next to build-launcher.ps1 and the "src" folder, then run it again.
    goto end
)

echo Building launcher... (first run may download NuGet packages)
echo.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build-launcher.ps1"

echo.
if errorlevel 1 (
    echo [ERROR] Build failed. Read the red message above and OUT\build.log,
    echo then send me a screenshot of this window.
) else (
    echo DONE. The rebuilt launcher with the new design should have started.
)

:end
echo.
echo ------------------------------------------------------------
echo Press any key to close this window.
pause >nul
