#requires -Version 5.1
param([string]$JavaHome=$env:JAVA_HOME)
$ErrorActionPreference='Stop'
$project=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$work=Join-Path ([IO.Path]::GetTempPath()) ('Montana-key-gate-'+[Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory $work | Out-Null
try {
 $java=if($JavaHome){Join-Path $JavaHome 'bin\java.exe'}else{'java'}
 & $java --module jdk.compiler/com.sun.tools.javac.Main --release 21 -encoding UTF-8 -d $work (Join-Path $project 'launcher\protection\BuildTools.java')
 if($LASTEXITCODE -ne 0){throw 'Key fixture tool compilation failed'}
 & $java -cp $work BuildTools fixtures (Join-Path $work 'fixtures')
 if($LASTEXITCODE -ne 0){throw 'Ephemeral key fixture generation failed'}
 $source=[IO.File]::ReadAllText((Join-Path $project 'launcher\src\StudioUI.cs'))
 $start=$source.IndexOf('    static class ActivationGate')
 $end=$source.IndexOf('    // This is a separate startup window.',$start)
 if($start -lt 0 -or $end -lt 0){throw 'Gate source not found'}
 $gate='using System;using System.Windows.Forms;namespace MontanaLauncher {'+$source.Substring($start,$end-$start)+'}'
 $gateFile=Join-Path $work 'ActualActivationGate.cs'
 [IO.File]::WriteAllText($gateFile,$gate,[Text.Encoding]::UTF8)
 $csc=Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
 if(-not(Test-Path $csc)){$csc=Join-Path $env:WINDIR 'Microsoft.NET\Framework\v4.0.30319\csc.exe'}
 $exe=Join-Path $work 'LauncherKeyGateTest.exe'
 & $csc /nologo /langversion:5 /codepage:65001 /r:System.dll /r:System.Core.dll /r:System.Security.dll /r:System.Windows.Forms.dll (('/out:')+$exe) $gateFile (Join-Path $project 'launcher\src\License.cs') (Join-Path $PSScriptRoot 'LauncherKeyGateTest.cs')
 if($LASTEXITCODE -ne 0){throw 'Actual C# verifier/gate test compilation failed'}
 & $exe (Join-Path $work 'fixtures') (Join-Path $work 'isolated-install')
 if($LASTEXITCODE -ne 0){throw 'Mandatory key gate regression failed'}
} finally {if(Test-Path $work){Remove-Item $work -Recurse -Force}}
