param([string]$CommandDir)
$ErrorActionPreference = 'Stop'
try {
 Add-Type -AssemblyName System.Runtime.WindowsRuntime
 $null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType=WindowsRuntime]
 $null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType=WindowsRuntime]
 $method = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.IsGenericMethodDefinition -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' } | Select-Object -First 1
 function Await-WinRT($op, $type) { $task=$method.MakeGenericMethod(@($type)).Invoke($null,@($op)); if(-not $task.Wait(5000)){throw 'Timeout'}; return $task.Result }
 $mgr=Await-WinRT ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
 [Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
 while ($true) {
  try {
   $session=$mgr.GetCurrentSession()
   # Prefer an actually playing session over a paused current session.
   if (-not $session -or $session.GetPlaybackInfo().PlaybackStatus.ToString() -ne 'Playing') {
    foreach ($candidate in $mgr.GetSessions()) {
     try { if ($candidate.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing') { $session=$candidate; break } } catch {}
    }
   }
   $command=$null; $seekResult=''
   $commandPath=Join-Path $CommandDir 'seek.json'
   if (Test-Path -LiteralPath $commandPath) {
    try { $line=Get-Content -LiteralPath $commandPath -Raw -Encoding UTF8; Remove-Item -LiteralPath $commandPath -Force; $command=$line | ConvertFrom-Json } catch { $seekResult='failed' }
   }
   if ($session) {
    $props=Await-WinRT ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
    $tl=$session.GetTimelineProperties(); $info=$session.GetPlaybackInfo()
    if ($null -ne $command) {
     if ($props.Title -ne $command.title -or $props.Artist -ne $command.artist -or -not $info.Controls.IsPlaybackPositionEnabled) { $seekResult='unsupported' }
     else { try {
      $seconds=[Math]::Max(0,[Math]::Min([double]$command.seconds,($tl.EndTime-$tl.StartTime).TotalSeconds))
      $ticks=$tl.StartTime.Ticks+[long]($seconds*10000000)
      $ok=Await-WinRT ($session.TryChangePlaybackPositionAsync($ticks)) ([bool]); $seekResult=if ($ok) {'ok'} else {'unsupported'}
      $tl=$session.GetTimelineProperties()
     } catch { $seekResult='failed' } }
    }
    $o=@{title=$props.Title;artist=$props.Artist;position=($tl.Position-$tl.StartTime).TotalSeconds;duration=($tl.EndTime-$tl.StartTime).TotalSeconds;playing=($info.PlaybackStatus.ToString() -eq 'Playing');seek=$seekResult}
    [Console]::WriteLine(($o | ConvertTo-Json -Compress))
   } else { if ($null -ne $command) { [Console]::WriteLine('{"seek":"unsupported"}') } else { [Console]::WriteLine('{}') } }
  } catch { [Console]::WriteLine('{"error":"media_read"}') }
  Start-Sleep -Milliseconds 500
 }
} catch { [Console]::WriteLine('{"error":"media_start"}') }
