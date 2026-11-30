@echo off
cd /d "%~dp0"

echo ============================================================
echo   OG Client - apply redesign and rebuild launcher
echo ============================================================
echo.

rem --- Must be inside Montana-Atmosphere-Update ---
if not exist "project\launcher\build-launcher.ps1" (
    echo [ERROR] Wrong folder.
    echo Put OG-SETUP.bat INSIDE the Montana-Atmosphere-Update folder
    echo (the one that contains the "project" and "packaging" folders^),
    echo together with launcher-redesign.patch, then run it again.
    goto end
)

git --version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Git is not installed.
    echo Install it from https://git-scm.com/download/win and run this again.
    goto end
)

set "PATCH=launcher-redesign.patch"

if not exist "%PATCH%" (
    echo Patch file not found here - assuming it is already applied. Skipping.
    goto build
)

echo Step 1/2: applying the redesign patch...

rem Already applied?
git apply --reverse --check "%PATCH%" >nul 2>&1
if not errorlevel 1 (
    echo   Patch is already applied. Skipping.
    goto build
)

git apply --check "%PATCH%" >nul 2>&1
if not errorlevel 1 (
    git apply "%PATCH%"
    echo   Patch applied.
    goto build
)

git apply --reverse --check --ignore-whitespace "%PATCH%" >nul 2>&1
if not errorlevel 1 (
    echo   Patch is already applied. Skipping.
    goto build
)

git apply --check --ignore-whitespace "%PATCH%" >nul 2>&1
if not errorlevel 1 (
    git apply --ignore-whitespace "%PATCH%"
    echo   Patch applied (ignore-whitespace^).
    goto build
)

echo [ERROR] The patch does not apply to these files and is not applied yet.
echo Nothing changed. Send me a screenshot of this window.
goto end

:build
echo.
echo Step 2/2: rebuilding the launcher from source...
echo (first run may download packages^)
echo.
cd "project\launcher"
powershell -NoProfile -ExecutionPolicy Bypass -File "build-launcher.ps1"
set "RC=%errorlevel%"
cd /d "%~dp0"

echo.
if not "%RC%"=="0" (
    echo [ERROR] Launcher build failed. Read the red message above
    echo and the file project\launcher\OUT\build.log,
    echo then send me a screenshot of this window.
) else (
    echo DONE. The rebuilt launcher with the new design should have opened.
)

:end
echo.
echo ------------------------------------------------------------
echo Press any key to close this window.
pause >nul
