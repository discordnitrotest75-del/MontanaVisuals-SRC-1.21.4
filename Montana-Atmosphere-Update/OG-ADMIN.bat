@echo off
cd /d "%~dp0"

echo ============================================================
echo   Montana Admin - force install new black/white design + rebuild
echo ============================================================
echo.

if not exist "admin-src\Admin.cs" goto wrongfolder
if not exist "BUILD-RELEASE.ps1" goto wrongfolder

if not exist "og-admin-files.zip" (
    echo [ERROR] og-admin-files.zip is not next to this .bat.
    echo Put both files together inside Montana-Atmosphere-Update.
    goto end
)

echo Step 1/3: overwriting admin panel files with the new design...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath 'og-admin-files.zip' -DestinationPath '.' -Force"
if errorlevel 1 (
    echo [ERROR] Could not unpack og-admin-files.zip.
    goto end
)
echo   Files replaced: admin-src\Admin.cs, art\admin-winter.jpg, packaging\*

echo.
echo Step 2/3: clearing the old admin build...
if exist "Release\Owner\Montana-Admin.exe" del /f /q "Release\Owner\Montana-Admin.exe"
if exist "Release\Owner\admin-self-test.log" del /f /q "Release\Owner\admin-self-test.log"
if exist "Release\Owner\Montana-Admin.exe" (
    echo [ERROR] Old Release\Owner\Montana-Admin.exe is still there.
    echo Close Montana Admin if it is open, then run this again.
    goto end
)
echo   Cleared.

echo.
echo Step 3/3: rebuilding the admin panel (same as BUILD-ADMIN.bat^)...
echo.
powershell -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0BUILD-RELEASE.ps1" -AdminOnly
set "RC=%errorlevel%"

echo.
if not "%RC%"=="0" (
    echo [ERROR] Admin build failed. Read the red message above and
    echo the file RELEASE-BUILD.log, then send me a screenshot.
    goto end
)
if not exist "Release\Owner\Montana-Admin.exe" (
    echo [ERROR] Build finished but Release\Owner\Montana-Admin.exe was not created.
    echo Send me a screenshot of this window and RELEASE-BUILD.log.
    goto end
)

echo DONE. New admin panel built: Release\Owner\Montana-Admin.exe
echo Opening the folder so you can start it...
start "" "Release\Owner"
goto end

:wrongfolder
echo [ERROR] Wrong folder.
echo Put OG-ADMIN.bat and og-admin-files.zip INSIDE the
echo Montana-Atmosphere-Update folder (the one with "admin-src",
echo "packaging" and BUILD-ADMIN.bat^), then run it again.

:end
echo.
echo ------------------------------------------------------------
echo Press any key to close this window.
pause >nul
