param([string]$JavaHome=$env:JAVA_HOME)
$ErrorActionPreference='Stop'
$project=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$java=if($JavaHome){Join-Path $JavaHome 'bin\java.exe'}else{'java'}
$out=Join-Path $PSScriptRoot 'OUT';New-Item -ItemType Directory -Force $out|Out-Null
$j=Join-Path $project 'visuals\src\main\java\dev\montana'
$sources=@('fx\PixelCrosshair.java','fx\EuStarsMath.java','cosmetics\CapeCatalog.java','cosmetics\EmotePoseMath.java','cosmetics\RigMath.java','cosmetics\EmoteTimeline.java','cosmetics\EmoteCatalog.java')|ForEach-Object{Join-Path $j $_}
& $java --module jdk.compiler/com.sun.tools.javac.Main --release 21 -encoding UTF-8 -d $out @sources (Join-Path $PSScriptRoot 'VisualPatchTest.java')
if($LASTEXITCODE -ne 0){throw 'Java 21 patch tests failed to compile.'}
& $java -cp $out VisualPatchTest
if($LASTEXITCODE -ne 0){throw 'Patch logic regression failed.'}
