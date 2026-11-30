#requires -Version 5.1
param([string]$JavaHome=$env:JAVA_HOME)
$ErrorActionPreference='Stop'
$here=Split-Path -Parent $MyInvocation.MyCommand.Path
$project=Split-Path (Split-Path $here -Parent) -Parent
$src=Join-Path $project 'visuals\src\main\java'
$java=Join-Path $JavaHome 'bin\java.exe'
if(-not(Test-Path $java)){throw 'Для тестов укажи JavaHome с установленным JDK 21.'}
$out=Join-Path $here 'output'
New-Item -ItemType Directory -Force $out | Out-Null
$files=@(
 (Join-Path $project 'tests\FeatureSelfTest.java'),
 (Join-Path $project 'tests\AtmosphereSelfTest.java'),
 (Join-Path $here 'RevisionSelfTest.java'),
 (Join-Path $project 'tests\revision-3\WinterProgressSelfTest.java'),
 (Join-Path $project 'tests\revision-4\CombatRevisionSelfTest.java'),
 (Join-Path $project 'tests\revision-5\FinalAuditSelfTest.java'),
 (Join-Path $project 'tests\revision-6\HolidaySelfTest.java'),
 (Join-Path $project 'tests\revision-7\VisualUpdateSelfTest.java'),
 (Join-Path $project 'tests\revision-8\RibbonSelfTest.java')
)
foreach($relative in @('knife\KnifeModels.java','knife\Mesh.java','knife\Skin.java','cosmetics\EmoteTimeline.java','cosmetics\EmoteCatalog.java','util\ImageClipboard.java','util\DiscordArtwork.java','util\LicenseClock.java','fx\AtmosphereMath.java','fx\WinterProgress.java','fx\SnowTransition.java','fx\ZoneBounds.java','fx\RibbonMath.java','fx\RenderSafety.java','util\ConfigCodec.java','util\FailureThrottle.java','fx\CurrencyMesh.java','fx\BlockZoneMesh.java','cosmetics\EmoteWheelMath.java','hud\LyricChunks.java','hud\KaraokeTiming.java')){$files+=Join-Path $src ('dev\montana\'+$relative)}
& $java --module jdk.compiler/com.sun.tools.javac.Main --release 21 -encoding UTF-8 -d $out @files
if($LASTEXITCODE -ne 0){throw 'Компиляция независимых тестов не прошла.'}
& $java '-Djava.awt.headless=true' -cp $out FeatureSelfTest (Join-Path $out 'candy-mesh.json')
if($LASTEXITCODE -ne 0){throw 'FeatureSelfTest failed'}
& $java -cp $out AtmosphereSelfTest
if($LASTEXITCODE -ne 0){throw 'AtmosphereSelfTest failed'}
& $java -cp $out RevisionSelfTest
if($LASTEXITCODE -ne 0){throw 'RevisionSelfTest failed'}
& $java --source 21 (Join-Path $project 'tests\ParseSources.java') $src
if($LASTEXITCODE -ne 0){throw 'Разбор синтаксиса Java не прошёл.'}
& $java -cp $out WinterProgressSelfTest
if($LASTEXITCODE -ne 0){throw 'WinterProgressSelfTest failed'}
& $java -cp $out CombatRevisionSelfTest (Join-Path $out 'currency-meshes.json')
if($LASTEXITCODE -ne 0){throw 'CombatRevisionSelfTest failed'}
& $java -cp $out FinalAuditSelfTest
if($LASTEXITCODE -ne 0){throw 'FinalAuditSelfTest failed'}
& $java -cp $out HolidaySelfTest
if($LASTEXITCODE -ne 0){throw 'HolidaySelfTest failed'}
& $java -cp $out VisualUpdateSelfTest
if($LASTEXITCODE -ne 0){throw 'VisualUpdateSelfTest failed'}
& $java -cp $out RibbonSelfTest
if($LASTEXITCODE -ne 0){throw 'RibbonSelfTest failed'}
Write-Host 'Тесты чистой логики прошли. Это НЕ полная сборка Minecraft и не игровая проверка.' -ForegroundColor Green
