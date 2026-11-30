@echo off
cd /d "%~dp0"

echo ============================================================
echo   OG Client - apply launcher redesign patch
echo ============================================================
echo.

set "PATCH=launcher-redesign.patch"

if not exist "%PATCH%" (
    echo [ERROR] "%PATCH%" is not next to this .bat file.
    echo Put apply-redesign.bat AND launcher-redesign.patch together,
    echo INSIDE the Montana-Atmosphere-Update folder
    echo (next to the "project" and "packaging" folders^).
    goto end
)

if not exist "project" (
    echo [ERROR] No "project" folder here.
    echo This .bat is in the wrong place. Move it and the patch
    echo INSIDE Montana-Atmosphere-Update and run it again.
    goto end
)

git --version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Git is not installed.
    echo Install it from https://git-scm.com/download/win
    echo then run this file again.
    goto end
)

echo Making a backup copy in "_backup-before-redesign" ...
if not exist "_backup-before-redesign" mkdir "_backup-before-redesign"
xcopy "project" "_backup-before-redesign\project" /E /I /Y /Q >nul
xcopy "packaging" "_backup-before-redesign\packaging" /E /I /Y /Q >nul
echo Backup done.
echo.

echo Checking patch...
git apply --check "%PATCH%" 2>nul
if not errorlevel 1 (
    git apply "%PATCH%"
    echo.
    echo DONE. Redesign applied. Now build with BUILD-AND-START.bat
    goto end
)

echo Trying CRLF-tolerant mode...
git apply --check --ignore-whitespace "%PATCH%" 2>nul
if not errorlevel 1 (
    git apply --ignore-whitespace "%PATCH%"
    echo.
    echo DONE. Redesign applied. Now build with BUILD-AND-START.bat
    goto end
)

echo.
echo [ERROR] The patch does not apply to these files.
echo Nothing was changed. Send me a screenshot of this window.

:end
echo.
echo ------------------------------------------------------------
echo Press any key to close this window.
pause >nul
