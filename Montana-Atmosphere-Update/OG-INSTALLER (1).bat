@echo off
cd /d "%~dp0"

echo ============================================================
echo   Montana installer - black/white wizard polish
echo ============================================================
echo.

if not exist "packaging\Montana.iss" goto wrongfolder
if not exist "BUILD-RELEASE.ps1" goto wrongfolder

if not exist "og-installer-files.zip" (
    echo [ERROR] og-installer-files.zip is not next to this .bat.
    echo Put both files together inside Montana-Atmosphere-Update.
    goto end
)

echo Run this AFTER OG-FULL.bat and OG-ADMIN.bat, otherwise their
echo older packaging files overwrite these ones.
echo.
echo Step 1/2: overwriting installer files in the packaging folder...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath 'og-installer-files.zip' -DestinationPath '.' -Force"
if errorlevel 1 (
    echo [ERROR] Could not unpack og-installer-files.zip.
    goto end
)

echo.
echo Step 2/2: checking the files...
set "MISSING="
for %%F in (Montana.iss wizard.bmp wizard-240.bmp wizard-336.bmp wizard-430.bmp wizard-small.bmp wizard-small-77.bmp wizard-small-97.bmp wizard-small-124.bmp montana.ico Verify-WebView.ps1) do (
    if not exist "packaging\%%F" (set "MISSING=1" & echo   missing: packaging\%%F)
)
if defined MISSING (
    echo [ERROR] Some installer files are missing. Send me a screenshot.
    goto end
)
echo   All 11 installer files are in place.

echo.
echo DONE. Installer design files replaced.
echo.
echo NEXT: run BUILD-RELEASE.bat on this PC (needs Inno Setup 6.6 or newer^).
echo It rebuilds Release\ForFriend\Montana-Setup.exe with the new look.
echo The key check inside the installer is unchanged.
echo.
echo Opening the packaging folder...
start "" "packaging"
goto end

:wrongfolder
echo [ERROR] Wrong folder.
echo Put OG-INSTALLER.bat and og-installer-files.zip INSIDE the
echo Montana-Atmosphere-Update folder (the one with "packaging"
echo and BUILD-RELEASE.bat^), then run it again.

:end
echo.
echo ------------------------------------------------------------
echo Press any key to close this window.
pause >nul
