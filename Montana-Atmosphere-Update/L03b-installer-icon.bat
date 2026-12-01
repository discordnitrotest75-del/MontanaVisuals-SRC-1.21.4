@echo off
chcp 65001 >nul
set "MBAT=%~f0"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$t=[IO.File]::ReadAllText($env:MBAT);$i=$t.IndexOf('#PS'+'START');iex $t.Substring($i)"
echo.
pause
goto :eof
::PAYLOAD-BEGIN
::UEsDBBQAAAAIAAAoIVTS7a1MIgYAAOZHAgAbAAAAZmlsZXMvcGFja2FnaW5nL21vbnRhbmEuaWNv7dxPiJR1HMfx72zrtq4YG5gsQrgHhYliWS+BZDTJSq3UZhGd+jN0EA8FZcRWBA1FYNFBwkOE3cTdUxFGRXpQgiKI6OShPxp0yJK6FNJBdnvGGWVBc3dm55nneWZe
::P/2wM7PP83u+3/d7fOaZeR4nohQjMToayc/x2DcYcTQiNmxo3P98KOKmNRFjY437B9ZGfLUuYny8cX8+WW/mlohyubn+pogLWyMmJ5u/T24/WYmoVBr3yzsjhvZGVKvN3x+KmJiPqNWavx8uxekdpaiP+v1zAxELUwORTB/JppJHGo/XR2UwrjUWi57Lo93l01p/pY93
::ev2s7i/H8f+W69T6WfkveFY16vuZDc2fl/czB4d6cz/Tq+n0879b87X6eLfma/V+t+bL+3J5ff5J8V+nrvW6lRyix+SS163q2quXm5iYWEw7aTEzf3/O36n9X97mb/XxvMzf7ut31vOv9vU96/mL+vy3fzN/K/OnfGyS6ig3P6OsLDkOq41mcxyW1XFa1s8j27d922//
::OHu1nx0sN4/tt7/9Tixj+61tv1OP235r76Na+bfYyrq2b/+bx+07/rF92+/e9jN+753pKDezZ+n1VJvy+TlFXj/HyPvzXH3qU5/68lhfO+9x2j0Gb+c4XH3qS3t59alvuWs00vq9+tR3vbHa/bH61Of4RX15rc/7N/WpT33qy76+nJ9bMFZ5nqn+f5KqS6+H3VrM80xF
::PQ9V9P2E+tWvfvWrX/3qV3+W9efhcy31q78o9ae9vPrVn6f6u3FeV/3qz0v9WZxXVr/681K/40/191P9Pn9Qv/rVr371q1/96ncdleuseuM6rUr92qwl12nFzt68Tqtfr/Pq9/2k/vWvf/3rX//617/+9a9//etf/2n036lrHNI6N9xqPfrXv/71r//u9p+XefSvf/3r
::X//pbC9vy+tf//rXv/4723/a74vS2q7+9a9//evf51/617/+9a9/57/1r3/961//+te//vWvf/3rX//678X++/z/vht9/j0R1SQnl3xPRO2Q74nwPRXidRJ/wR9//PHHH38s8Mdf8Mdf8Mdf8Mdf8Mdf8Mdf8Mdf8Mdf8Mc/VvgdBkVk042+8Mcff/zxxx9//PHHH3/8
::88q/17aFP/74448//pjgjz8m+OOfRZ29Og/++OOPP/74448//vjjj383+eftHGVeasYff/zxxx9//PHHH3/88Xf9p/O/+OOPP/74448//vjjj3/++Av++Av++Av++Av++Av++Av++Av++Av++Av++Av++OOPP/74Y5Etf8kuYRiGkdEoJ6nVb5Tqf8cbDw6XrlrOvlpE
::HDf393sETPgX/oV/4V/4F/6Ff+Ff+Bf+hX/hX/gX/oV/4V/4F/6Ff+Ff+Bf+hX/hX/gX/oV/4V/4F/6Ff+Ff+Jfe9N/K6GXmeeLAP//8888///zzzz///PPPP//8888///zz3yt9q4F/NfDPP//8888///zzzz///PPPP//8Y89/cfo2L//m5Z9//vnnn3/++eeff/75
::559//vnnn//i+C/ateJF7Y1//vnnn3/++ecfI/4x4h8j/jHiHyP++eff93+4/pt//vnnn3/++eeff/75559//vnnn3/++edfihP++eeff/75559/TPgX/oV/4V/4F/6Ff+Ff+Bf+hX/hX/gX/oV/4V/4F/6Ff+Ff+Bf+hX/hX/gX/oV/4V/y5V9E+i9hGIZhGEbfjbf2
::zNy3fmTTSHJz/fT9U49ElKKe4aHkx+P75/dGDHw0PXXvoy/98OdP20a+nBzddap8bsfiwm/fv3nozJYHDzz8yfu3PTF27L2vH/vx3W9vfO7I3M21ZJU4fOSpze9se2DN27ufviEGY/DkcKU+7WCMRqdutD9B7ezvd7128fDfn85+dvrirbv+feiZuFT0cPJn/PLN6944
::+crPw2de2P3Fdyc+LjUfWtmKyY3z29ctnPpg7vjs3dv/Ov7sSte6cuPs/o2vluaOX9nuSla7dHPu+Y0nxq5ecfk5FvedP/bLTPXXe661zVqMlVqofmU3Wlr89n/Ov7Hl6MCdDcN/vFy6eGHzHQdf/Ga2/vye3jUz9eHO6uv/AVBLAwQUAAAACAAAKCFUrfCQPmgBAAAN
::AgAADQAAAG1hbmlmZXN0Lmpzb25Vkb1OwzAUhfc+RZSZVEncJA4bCxOMTA3DtX3dhqZJlLg/UlWJn4kJ8RSsFRNCos/gvBF2GqQyWPI95/i71/Zu5LgqVwW6l46rP7r37lH/6EP35ugv/a2PpvjWB6d76Z66Z30w5VF/dq+9eXAvzOk1Nm1elfb8jU9Yr9UNynxrpduq
::VFCCd6WWVVvPsUHvrhag8Cx3nRfY2rDsN9ZYQrMwXCNOR47NVQ/IVZYVsCq5oWRZ23CbPPPWebuCoj1ZI+fecuSAtpSdWSYOam571cAXMMvLWZYtTzOOc171SMetCmEzYSp44AecAYYsFFEkOZAUY5nGhGAUU5KkScp9xqI4ACpoSCCmAqkMY4YCB5rCrTI4aYbDk8Kq
::5X+hxI1tOMFJgIEUoUgCQBpRmfDUEH1OAFJqvL4PYWHg84TShMYhCA5xEDFJfGqu7eyHq5enrtO+AKmwGb7I+3tETxagvFlRbcYMlDva/wJQSwECFAMUAAAACAAAKCFU0u2tTCIGAADmRwIAGwAAAAAAAAAAAAAAgAEAAAAAZmlsZXMvcGFja2FnaW5nL21vbnRhbmEu
::aWNvUEsBAhQDFAAAAAgAACghVK3wkD5oAQAADQIAAA0AAAAAAAAAAAAAAIABWwYAAG1hbmlmZXN0Lmpzb25QSwUGAAAAAAIAAgCEAAAA7gcAAAAA
::PAYLOAD-END
#PSSTART
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
function Norm([byte[]]$b) {
  $s = 0; if ($b.Length -ge 3 -and $b[0] -eq 0xEF -and $b[1] -eq 0xBB -and $b[2] -eq 0xBF) { $s = 3 }
  $t = [Text.Encoding]::UTF8.GetString($b, $s, $b.Length - $s).Replace("`r`n", "`n")
  return ,[Text.Encoding]::UTF8.GetBytes($t)
}
function Sha([byte[]]$b) { $h = [Security.Cryptography.SHA256]::Create(); return -join ($h.ComputeHash($b) | ForEach-Object { $_.ToString('x2') }) }
function Cur($f) { $p = Join-Path $root $f.path; if (-not (Test-Path -LiteralPath $p)) { return $null }; $b = [IO.File]::ReadAllBytes($p); if ($f.text) { $b = Norm $b }; return Sha $b }
$bat = $env:MBAT; $root = Split-Path -Parent $bat
$text = [IO.File]::ReadAllText($bat)
$m = [regex]::Match($text, '(?s)::PAYLOAD-BEGIN\r?\n(.*?)::PAYLOAD-END')
$b64 = ($m.Groups[1].Value -split "`r?`n" | ForEach-Object { $_ -replace '^::', '' }) -join ''
Add-Type -AssemblyName System.IO.Compression
$zip = New-Object IO.Compression.ZipArchive((New-Object IO.MemoryStream(,[Convert]::FromBase64String($b64))), ([IO.Compression.ZipArchiveMode]::Read))
function Entry([string]$n) { $e = $zip.GetEntry($n); $ms = New-Object IO.MemoryStream; $s = $e.Open(); $s.CopyTo($ms); $s.Dispose(); return ,$ms.ToArray() }
$man = [Text.Encoding]::UTF8.GetString((Entry 'manifest.json')) | ConvertFrom-Json
$sep = [IO.Path]::DirectorySeparatorChar
foreach ($f in $man.files) { $f.path = $f.path.Replace('\', $sep) }
$man.markers = @($man.markers | ForEach-Object { $_.Replace('\', $sep) })
Write-Host ''
Write-Host ('  Montana: ' + $man.title) -ForegroundColor Cyan
Write-Host ('  Обновление ' + $man.version + ', файлов: ' + @($man.files).Count)
Write-Host ''
foreach ($marker in $man.markers) { if (-not (Test-Path (Join-Path $root $marker))) { Write-Host "Положите этот .bat в папку $($man.prefix), рядом с папкой project. Сейчас он лежит в: $root" -ForegroundColor Red; exit 2 } }
$bad = @(); $todo = @()
foreach ($f in $man.files) {
  $c = Cur $f
  if ($f.delete) { if ($c -eq $null) { continue }; if ($c -ne $f.old) { $bad += "$($f.path) (изменён вручную)" } else { $todo += $f }; continue }
  if ($c -eq $f.new) { continue }
  if ($f.old -eq $null) { if ($c -ne $null) { $bad += "$($f.path) (уже существует, другой)" } else { $todo += $f } }
  elseif ($c -eq $null) { $bad += "$($f.path) (нет файла)" }
  elseif ($c -ne $f.old) { $bad += "$($f.path) (изменён вручную)" }
  else { $todo += $f }
}
if ($bad.Count) {
  if ($man.after) { Write-Host ('Сначала запустите ' + $man.after + ' — обновления ставятся по порядку. Ничего не изменено.') -ForegroundColor Red; Write-Host 'Если он уже установлен, значит эти файлы изменены вручную:' }
  else { Write-Host 'Эти файлы отличаются от версии, под которую сделано обновление. Ничего не изменено:' -ForegroundColor Red }
  $bad | ForEach-Object { Write-Host "  - $_" }; Write-Host 'Пришлите скриншот этого окна.'; exit 2 }
if (-not $todo.Count) { Write-Host 'Это обновление уже установлено, менять нечего.' -ForegroundColor Green; exit 0 }
$bk = Join-Path (Join-Path $root '_montana-backup') ($man.version + '-' + (Get-Date -Format 'yyyyMMdd-HHmmss'))
$bkf = Join-Path $bk 'files'
New-Item -ItemType Directory -Force $bkf | Out-Null
$created = @()
foreach ($f in $todo) { $p = Join-Path $root $f.path; if (Test-Path -LiteralPath $p) { $d = Join-Path $bkf $f.path; New-Item -ItemType Directory -Force (Split-Path $d) | Out-Null; Copy-Item -LiteralPath $p $d -Force } else { $created += $f.path } }
$undo = @('@echo off', 'chcp 65001 >nul', ('xcopy /E /I /Y /Q "%~dp0files" "' + $root + '\" >nul'))
foreach ($c in $created) { $undo += ('del /f /q "' + (Join-Path $root $c) + '" 2>nul') }
$undo += 'echo Откат выполнен.'; $undo += 'pause'
[IO.File]::WriteAllLines((Join-Path $bk ('UNDO-' + $man.version + '.bat')), [string[]]$undo, (New-Object Text.UTF8Encoding($false)))
try {
  foreach ($f in $todo) {
    $p = Join-Path $root $f.path
    if ($f.delete) { Remove-Item -LiteralPath $p -Force; Write-Host "  удалён    $($f.path)"; continue }
    $data = Entry ('files/' + $f.path.Replace('\', '/'))
    if ($f.text) {
      $crlf = $true; $bom = [bool]$f.bom
      if (Test-Path -LiteralPath $p) { $o = [IO.File]::ReadAllBytes($p); $bom = $o.Length -ge 3 -and $o[0] -eq 0xEF -and $o[1] -eq 0xBB -and $o[2] -eq 0xBF; $ot = [Text.Encoding]::UTF8.GetString($o); $crlf = $ot.Contains("`r`n") -or -not $ot.Contains("`n") }
      $t = [Text.Encoding]::UTF8.GetString($data); if ($crlf) { $t = $t.Replace("`n", "`r`n") }
      $data = [Text.Encoding]::UTF8.GetBytes($t); if ($bom) { $data = [byte[]](0xEF,0xBB,0xBF) + $data }
    }
    New-Item -ItemType Directory -Force (Split-Path $p) | Out-Null
    [IO.File]::WriteAllBytes($p, $data)
    if ((Cur $f) -ne $f.new) { throw "проверка после записи не прошла: $($f.path)" }
    Write-Host "  обновлён  $($f.path)"
  }
} catch {
  Write-Host ('Ошибка: ' + $_.Exception.Message) -ForegroundColor Red
  Write-Host 'Возвращаю файлы из резервной копии...' -ForegroundColor Yellow
  if (Get-ChildItem $bkf) { Copy-Item -Recurse -Force (Join-Path $bkf '*') $root }
  foreach ($c in $created) { Remove-Item -LiteralPath (Join-Path $root $c) -Force -ErrorAction SilentlyContinue }
  Write-Host 'Всё возвращено как было.'; exit 1
}
Write-Host ''
Write-Host 'Готово.' -ForegroundColor Green
Write-Host ('Откатить: ' + $bk + '\UNDO-' + $man.version + '.bat')
foreach ($n in $man.next) { Write-Host $n -ForegroundColor Cyan }
exit 0
