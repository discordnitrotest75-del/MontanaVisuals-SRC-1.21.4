@echo off
chcp 65001 >nul
xcopy /E /I /Y /Q "%~dp0files" "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\" >nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\visuals\src\main\java\dev\montana\gui\HelloIntro.java" 2>nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\visuals\src\main\resources\assets\montana\sdf\OFL-NotoSansJP.txt" 2>nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\visuals\src\main\resources\assets\montana\sdf\jp.json" 2>nul
del /f /q "C:\Users\arsen\Desktop\MontanaVisuals-SRC 1.21.4\Montana-Atmosphere-Update\project\visuals\src\main\resources\assets\montana\textures\font\jp.png" 2>nul
echo Откат выполнен.
pause
