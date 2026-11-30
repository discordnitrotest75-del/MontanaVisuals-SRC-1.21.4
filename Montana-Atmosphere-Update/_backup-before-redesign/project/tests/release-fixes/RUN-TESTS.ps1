param([string]$JavaHome='')
$ErrorActionPreference='Stop'
$project=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$java=if($JavaHome){Join-Path $JavaHome 'bin\java.exe'}else{'java'}
$out=Join-Path $PSScriptRoot 'OUT';New-Item -ItemType Directory -Force $out|Out-Null
$src=Join-Path $project 'visuals\src\main\java\dev\montana'
& $java --module jdk.compiler/com.sun.tools.javac.Main --release 21 -encoding UTF-8 -cp (Join-Path $project '.build-tools\gradle-8.12.1\lib\gson-2.10.jar') -d $out (Join-Path $src 'gui\MenuState.java') (Join-Path $src 'fx\SkyMotion.java') (Join-Path $src 'util\DeviceIdentity.java') (Join-Path $PSScriptRoot 'MenuAndSkyTest.java') (Join-Path $PSScriptRoot 'IdentityMathTest.java') (Join-Path $src 'knife\KnifeMotion.java') (Join-Path $src 'knife\KnifeModels.java') (Join-Path $src 'knife\Mesh.java') (Join-Path $src 'knife\Skin.java') (Join-Path $src 'core\Setting.java') (Join-Path $src 'core\BoolSetting.java') (Join-Path $PSScriptRoot 'KnifeVisualsTest.java')
if($LASTEXITCODE -ne 0){throw 'Не скомпилированы regression-тесты Java 21.'}
foreach($test in @('MenuAndSkyTest','IdentityMathTest','KnifeVisualsTest')){& $java -cp "$out;$(Join-Path $project '.build-tools\gradle-8.12.1\lib\gson-2.10.jar')" $test;if($LASTEXITCODE -ne 0){throw "Ошибка теста $test"}}
Write-Host 'PASS: no HWID collection is required. Installation lifecycle tested without hardware access.'
