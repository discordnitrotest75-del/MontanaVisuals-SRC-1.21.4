@echo off
cd /d "%~dp0"

echo ============================================================
echo   OG Client - force install new launcher design + rebuild
echo ============================================================
echo.

if not exist "project\launcher\build-launcher.ps1" (
    echo [ERROR] Wrong folder.
    echo Put OG-FULL.bat and og-launcher-files.zip INSIDE the
    echo Montana-Atmosphere-Update folder (with "project" and "packaging"^),
    echo then run it again.
    goto end
)

if not exist "og-launcher-files.zip" (
    echo [ERROR] og-launcher-files.zip is not next to this .bat.
    echo Put both files together inside Montana-Atmosphere-Update.
    goto end
)

echo Step 1/3: overwriting launcher files with the new design...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath 'og-launcher-files.zip' -DestinationPath '.' -Force"
if errorlevel 1 (
    echo [ERROR] Could not unpack og-launcher-files.zip.
    goto end
)
echo   Files replaced.

echo.
echo Step 2/3: clearing old build output...
if exist "project\launcher\OUT" rmdir /s /q "project\launcher\OUT"
if exist "project\launcher\_build" rmdir /s /q "project\launcher\_build"
echo   Cleared.

echo.
echo Step 3/3: rebuilding the launcher from source...
echo (first run may download packages^)
echo.
cd "project\launcher"
powershell -NoProfile -ExecutionPolicy Bypass -File "build-launcher.ps1"
set "RC=%errorlevel%"
cd /d "%~dp0"

echo.
if not "%RC%"=="0" (
    echo [ERROR] Build failed. Read the red message above and
    echo project\launcher\OUT\build.log , then send me a screenshot.
    goto end
)

echo DONE. New launcher built. Opening the fresh screenshots so you can check...
start "" "project\launcher\OUT\ui-check"

:end
echo.
echo ------------------------------------------------------------
echo Press any key to close this window.
pause >nul
