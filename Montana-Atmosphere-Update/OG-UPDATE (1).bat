@echo off
setlocal
cd /d "%~dp0"
set "OG_BATDIR=%~dp0"

echo ============================================================
echo   Montana - one update: launcher + admin + installer design
echo ============================================================
echo.

rem --- find the Montana-Atmosphere-Update folder ---
if exist "project\launcher\build-launcher.ps1" if exist "admin-src\Admin.cs" if exist "packaging\Montana.iss" goto inroot
if exist "Montana-Atmosphere-Update\project\launcher\build-launcher.ps1" goto fromparent
if exist "..\project\launcher\build-launcher.ps1" if exist "..\admin-src\Admin.cs" goto fromchild
goto wrongfolder

:fromparent
cd /d "%~dp0Montana-Atmosphere-Update"
goto inroot

:fromchild
cd /d "%~dp0.."
goto inroot

:inroot
if not exist "admin-src\Admin.cs" goto wrongfolder
if not exist "packaging\Montana.iss" goto wrongfolder
if not exist "BUILD-RELEASE.ps1" goto wrongfolder
echo Folder: %CD%
echo.

echo Step 1/5: finding og-update-files.zip and unpacking it...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $root=(Get-Location).Path; $dirs=@($env:OG_BATDIR.TrimEnd('\'),$root) | Select-Object -Unique; $need=@('packaging/montana-dark.vsf','project/launcher/src/MainForm.cs','admin-src/Admin.cs'); Add-Type -AssemblyName System.IO.Compression.FileSystem; function Ok($p){ try { $z=[IO.Compression.ZipFile]::OpenRead($p); try { $n=@($z.Entries | ForEach-Object { $_.FullName.Replace('\','/') }); foreach($e in $need){ if($n -notcontains $e){ return $false } }; return $true } finally { $z.Dispose() } } catch { return $false } }; $zips=@(foreach($d in $dirs){ Get-ChildItem -LiteralPath $d -File -ErrorAction SilentlyContinue | Where-Object { $_.Name -like 'og-*.zip' } }) | Sort-Object LastWriteTime -Descending; $pick=$null; foreach($f in $zips){ if(Ok $f.FullName){ $pick=$f; break } }; if($pick){ Write-Host ('  Using: ' + $pick.FullName); Expand-Archive -LiteralPath $pick.FullName -DestinationPath $root -Force; exit 0 }; $dirz=@(foreach($d in $dirs){ Get-ChildItem -LiteralPath $d -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -like 'og-update-files*' -and (Test-Path -LiteralPath (Join-Path $_.FullName 'packaging\montana-dark.vsf')) } }) | Sort-Object LastWriteTime -Descending; if($dirz){ $src=$dirz[0].FullName; Write-Host ('  Using unpacked folder: ' + $src); Get-ChildItem -LiteralPath $src | ForEach-Object { Copy-Item -LiteralPath $_.FullName -Destination $root -Recurse -Force }; exit 0 }; Write-Host '  Looked in:'; $dirs | ForEach-Object { Write-Host ('    ' + $_) }; if($zips){ Write-Host '  Found these og-*.zip files, but none is the update zip:'; $zips | ForEach-Object { Write-Host ('    ' + $_.Name) } }; exit 3"
set "RC=%errorlevel%"
if "%RC%"=="3" goto nozip
if not "%RC%"=="0" goto unpackfail
echo   Files replaced.

echo.
echo Step 2/5: checking the new files...
set "MISSING="
for %%F in (project\launcher\src\MainForm.cs project\launcher\src\Pages.cs project\launcher\assets\winter.jpg admin-src\Admin.cs art\admin-winter.jpg packaging\Montana.iss packaging\montana-dark.vsf packaging\wizard.bmp packaging\wizard-430.bmp packaging\wizard-small.bmp packaging\wizard-small-124.bmp packaging\montana.ico) do if not exist "%%F" call :miss "%%F"
if defined MISSING goto missing
find "1.1 beta" "project\launcher\src\MainForm.cs" >nul
if errorlevel 1 goto missing
find "montana-dark.vsf" "packaging\Montana.iss" >nul
if errorlevel 1 goto missing
echo   All files are in place.

echo.
echo Step 3/5: clearing old builds...
if exist "project\launcher\OUT" rmdir /s /q "project\launcher\OUT"
if exist "project\launcher\_build" rmdir /s /q "project\launcher\_build"
if exist "project\launcher\OUT" goto launcherlocked
if exist "Release\Owner\Montana-Admin.exe" del /f /q "Release\Owner\Montana-Admin.exe"
if exist "Release\Owner\admin-self-test.log" del /f /q "Release\Owner\admin-self-test.log"
if exist "Release\Owner\Montana-Admin.exe" goto adminlocked
echo   Cleared.

echo.
echo Step 4/5: rebuilding the launcher - first run may download packages...
echo.
pushd "project\launcher"
powershell -NoProfile -ExecutionPolicy Bypass -File "build-launcher.ps1"
set "LRC=%errorlevel%"
popd
if not "%LRC%"=="0" goto launcherfail

echo.
echo Step 5/5: rebuilding the admin panel - same as BUILD-ADMIN.bat...
echo.
powershell -NoLogo -NoProfile -ExecutionPolicy Bypass -File "BUILD-RELEASE.ps1" -AdminOnly
set "ARC=%errorlevel%"
if not "%ARC%"=="0" goto adminfail
if not exist "Release\Owner\Montana-Admin.exe" goto adminfail

echo.
echo ============================================================
echo DONE. Launcher and admin panel rebuilt with the new design.
echo   Launcher: project\launcher\OUT\Montana-Launcher.exe
echo   Admin:    Release\Owner\Montana-Admin.exe
echo.
echo LAST STEP for the friend installer: run BUILD-RELEASE.bat
echo (needs Inno Setup 6.6 or newer). It rebuilds
echo Release\ForFriend\Montana-Setup.exe with the black buttons.
echo The key check inside the installer is unchanged.
echo ============================================================
start "" "project\launcher\OUT\ui-check"
start "" "Release\Owner"
goto end

:miss
set "MISSING=1"
echo   missing: %~1
exit /b 0

:nozip
echo [ERROR] og-update-files.zip was not found.
echo Put OG-UPDATE.bat and og-update-files.zip together INSIDE the
echo Montana-Atmosphere-Update folder. Any name like
echo "og-update-files (1).zip" also works. Do not unpack it yourself.
goto end

:unpackfail
echo [ERROR] Could not unpack the zip. It may be damaged or still
echo downloading. Download og-update-files.zip again and retry.
goto end

:missing
echo [ERROR] Some new files are missing after unpacking.
echo Send me a screenshot of this window.
goto end

:launcherlocked
echo [ERROR] project\launcher\OUT is still there - the launcher is open.
echo Close Montana Launcher, then run OG-UPDATE.bat again.
goto end

:adminlocked
echo [ERROR] Release\Owner\Montana-Admin.exe is still there.
echo Close Montana Admin if it is open, then run this again.
goto end

:launcherfail
echo.
echo [ERROR] Launcher build failed. Read the red message above and
echo project\launcher\OUT\build.log , then send me a screenshot.
echo The admin panel was NOT rebuilt yet.
goto end

:adminfail
echo.
echo [ERROR] Admin build failed. The launcher was built fine.
echo Read the red message above and RELEASE-BUILD.log,
echo then send me a screenshot.
goto end

:wrongfolder
echo [ERROR] Wrong folder.
echo Put OG-UPDATE.bat and og-update-files.zip INSIDE the
echo Montana-Atmosphere-Update folder - the one with "project",
echo "admin-src", "packaging" and BUILD-RELEASE.bat - then run it again.

:end
echo.
echo ------------------------------------------------------------
echo Press any key to close this window.
pause >nul
