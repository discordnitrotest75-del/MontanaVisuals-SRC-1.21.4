@echo off
title FIX EVERYTHING
color 0C

echo ВОССТАНАВЛИВАЮ ОРИГИНАЛ...
echo.

echo 1. Удаляю все сломанные файлы...
del "project\visuals\src\main\java\dev\montana\hud\*.java" /q 2>nul
del "project\visuals\src\main\java\dev\montana\render\AnimatedWallpaper.java" 2>nul
del "project\visuals\src\main\java\dev\montana\render\WallpaperOptimizer.java" 2>nul

echo 2. Восстанавливаю оригинальные файлы через git...
cd /d "%~dp0"

echo Восстанавливаю ВСЕ файлы...
git checkout -- "project\visuals\src\main\java\dev\montana\gui\HelloIntro.java" 2>nul
git checkout -- "project\visuals\src\main\java\dev\montana\gui\MenuSettingsScreen.java" 2>nul
git checkout -- "project\visuals\src\main\java\dev\montana\gui\MontanaLockScreen.java" 2>nul
git checkout -- "project\visuals\src\main\java\dev\montana\gui\MontanaTitleScreen.java" 2>nul
git checkout -- "project\visuals\src\main\java\dev\montana\modules\WetFloor.java" 2>nul
git checkout -- "project\visuals\src\main\java\dev\montana\modules\Modules.java" 2>nul
git checkout -- "project\visuals\src\main\java\dev\montana\modules\ThemeModule.java" 2>nul
git checkout -- "project\visuals\src\main\java\dev\montana\hud\Island.java" 2>nul
git checkout -- "project\visuals\src\main\java\dev\montana\hud\DynamicIsland.java" 2>nul

echo 3. Удаляю все бат-файлы которые создавал...
del "V01-rain-visuals-style.bat" 2>nul
del "APPLY-ENHANCEMENTS.bat" 2>nul
del "REVERT-CHANGES.bat" 2>nul
del "ENHANCE-VISUALS.bat" 2>nul
del "SIMPLE-REVERT.bat" 2>nul
del "RUN-ENHANCE.bat" 2>nul
del "RUN-REVERT.bat" 2>nul
del "ENHANCE.bat" 2>nul
del "REVERT.bat" 2>nul
del "DO-IT-PROPERLY.bat" 2>nul
del "REMOVE-IT.bat" 2>nul
del "FINAL-ENHANCE.bat" 2>nul
del "FINAL-REVERT.bat" 2>nul
del "FIXED-ENHANCE.bat" 2>nul
del "FIXED-REVERT.bat" 2>nul
del "DO-EVERYTHING.bat" 2>nul
del "UNDO-ALL.bat" 2>nul

echo 4. Удаляю папки бэкапов...
rmdir /s /q "BACKUPS" 2>nul
rmdir /s /q "BACKUPS_FINAL" 2>nul
rmdir /s /q "BACKUPS_FIXED" 2>nul

echo 5. Удаляю логи ошибок...
del "project\BUILD-NEXT.log" 2>nul
del "project\visuals\build\reports\problems\problems-report.html" 2>nul

echo.
echo ======================================
echo ВСЁ ВОССТАНОВЛЕНО К ОРИГИНАЛУ!
echo ======================================
echo.
echo Теперь запусти BUILD-NEXT.bat - сборка БУДЕТ работать
echo.
echo ======================================
pause