@echo off
chcp 65001 >nul
xcopy /E /I /Y /Q "%~dp0files" "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\" >nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\visuals\src\main\java\dev\montana\render\CustomWallpaper.java" 2>nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\visuals\src\main\java\dev\montana\render\GifFrames.java" 2>nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\visuals\src\main\resources\assets\montana\shaders\core\fog.fsh" 2>nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\visuals\src\main\resources\assets\montana\shaders\core\fog.json" 2>nul
echo Откат выполнен.
pause
