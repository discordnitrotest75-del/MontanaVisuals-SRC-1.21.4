@echo off
chcp 65001 >nul
set "MBAT=%~f0"
powershell -NoProfile -ExecutionPolicy Bypass -Command "$t=[IO.File]::ReadAllText($env:MBAT);$i=$t.IndexOf('#PS'+'START');iex $t.Substring($i)"
echo.
pause
goto :eof
::PAYLOAD-BEGIN
::UEsDBBQAAAAIAAAoIVRP8b7O8w0AAG4kAAAcAAAAZmlsZXMvcHJvamVjdC9CVUlMRC1ORVhULnBzMZ1abW8bxxH+7l+xSIiShHSnl8ZBqkBoaZmy5ejFECk7jaQIp7slefbx9nq7R4lJBcR26qSwm7RBixZpkyLtl34poDhxIlu2/BeO/6gzu3tvFCkpNWCB3JudnZmd
::eebl+HpIfxO5IeXEuEVD7jKfXDZnLgVWaHUrm1yErt/eLt2wetZ11qVknpSo35u7UbtV27m+tlKfJJt8zxV2Z7u0ypatyLc7uaVbLo8sj6/5Xh9XNbOaLdyeJeCojdCbL5erl0r1MGQhrjP/ZkhbNKS+jYeVG4IF5UulkDEBXxuB5wrjpiU6BP4CkSCllf6S32O25Geu
::9BdYt2v5jolElxrCCoXRDC2f26EbCKL2Vm4w11cfFefylY2l5avGav3dpumxdrlKjEUWggS/JWuRMFYjz7skwj758BKBf26LVAwftqVmqeon+K9kdx0Q9RoVhpaF3AEyYuR0JA3XA+E9kNYXrh/RdDfyRg7AkeStntO8kvuMpGaDRSirtkg1Nc2B5HowXmYiOiHbI+X4
::34N7g/vxYfwyPomfxEfkxtV3yOwMgU/xj7D8Pfx/RtI7J/FxfBR/G5+Q+FV8OPgInr6Inw7uDz4iRsLdLOuDS1L5eZIzeapWedf1t/C5SfdpOSO3z6O3sw2pYpUm5YlVkAbswEIy8pFdzSv/5/h48DkZ3EONQJnnqDUYIf5x8AA0O0aTkPglfPkhfhq/TGxTAWM9JWC1
::E9j+GHadEJSTrEdwo2Bdk5xhVWD2HB78gIv/l1VfV4ftha6AyO3pwHX9Fgu7MhKIYIQLh4YhgS88sm3KuUnWqeUQVxCIzw6LhOZlMx9YgCO2iQ+7ezTZ6vrAxiKChl0XnwDBTbZHw0aHeh7iBKHo1Ka6uiBku3QJZIDrW6V7xtruHWoL0uhzQbvmVddq+4wL1+bmzZCh
::PDI8ccPQfnMRwmPVUnCDFzb8vBa2oy64OEeIMLT65WGqDU6loPV9akdCMmsBGtFhuoWQWoKustuu74BHAJkIo1NU69QBmLQFCO07VugAMASRuCi1DP4RxBc1VW6LmZoN+aVHSooMpIpBn9tYKTj/V+jED2SEg6eDwz5WIf9q8EB67xE44GOSxGjqf5k0a8oG6QE525jo
::bU1W950a7/t2pTq0FWxyeqs01PidwyrdtlwBUF3fd0Vl5vL09HQ1j8WpSRLyd1zPq1TJAYF8YXdg/aBIq6yi8DqJKhno0ihPIB4/GnwKYXoMEZrYisxcRvR4Gj8HQ76MvzfLKc+csRJu85ndQEseeYJMkM2633ND5qNPb8/NgUcsuz6FB6mhNG0xTyidUPcF5kACgC3T
::2eVWhvUYrcLgHoGL/1RiD6BY/GyOlPFkvc1shm4XfUZnE9ICJPC8nE2vujxgnFaquVSTqot31ZW2LidLr83ObJpbr22X8374X0RKIsW7j9iIFj0BiY4kECIM3gOQVggK0PpPVANMrjJTio9SmVfovkoVvWGSDD6RSP3t4JG+zheI5YPPpXdLv0egRiB/OXgEzyW6Au6D
::FEfy4VPckSW1Qg2Ed5pIkD2+WWtehyeVcYkM1J8g5belrRN6uftnI+oTQHnBt0Lac9GExuzW+saq0aw3mg0z4DNYr6S8i6K4rUppudZo1t9dai6sXa1rJ/lQ232dtqH0k9cijyAtC6DXMcsH54riUYtTo+XuU35haX4Kv3fqvzau1Zr1CzEuCcY8XiwbFHtzN3I9x5DP
::dYZoh5bj0SKx2l9Wj4y3zJlZc2YLyw21Yu5a4ox6QxEVoAdRfQnAnMi/zX5AyVWZERjgka4u9am5IjOFCyu0O5iIzxXSACHND9wgA51SFHqYFztCBHxuaorTsOdCDjG1KixsTzkuFuO7EZYKfOochpurVJgNxeUmSCNWLN9q0xCQqgGZFWqQPmQpwWyG52rq4jrqD+RN
::j8/MpnxvY/ViXIdEBwDwV4i/7wCasMw6HHyGQfkxxN5DwKUsMJ+Ra+rulKiyQH0FQHCice1z2Ni4Xpu9/KZp5mC4ZHeofZdHXawrLm5Sk3csYJXxwUbjLjVu0911aJrg+gHo0NgQxwktuChcpjyneKoB1cgVi7s2FOccCymjCWUi1GBgKjIzO31aWLSlLgiW1mRJBBbE
::xFjzvCbdF5XCAZMpMT4z677NHOy25uY2motvVTWMD/UZyUk5lH5/c9r4hWW0asbi9odvvnFQKg+XCwCuWPM+GHyCGIqo/RwLZ4nHzwEqYQmgWgLwSyxfdYWslgFMHwCUvoBt6ioLJcVpA0v7ZiZNwuJMa/58erqgZwV7Mdx/3eKdHI+a12bggp2u9pmqKQkQIVPToPLr
::tMt6VEVzsvvt1CRfXkxPlXdkVnsiUxTk34Lu9f0AKiCjpqXLxLwKdpDVN/TGOZ9VGJJuHyVkrv8rdZkDwRhgmU/5/OZojzqNzj3VwScwGKQsytVqyngFXWd+M6Rtug8c5ddK8cTJcuWX3er7sLaj64D5yub7W+GWvz1RLVeTXKVKu4Sl2VB9S5quVlwubzvHBnoUclq4
::TGk91JjPmF4LWRTwzZlt85blRTQfGZgtsz3FsKgZ71nGBxAc5sSOsT0BcZFIBV5rea6Tl0oLkEO4Sjn+JqtoAKdWoPUHHCV6RkLKE7mjJ8oEahvsS1egELRDqyXIjAmlzxsIbGo8AambRb6zwDzoLBb6lq9TbJLfDBDfcCzwC9AkIGPvFtjZkHx9IjMl9FM39UhoGfDe
::53QeW5Ys+Y0qJ3II8UXWOSfFlirlZCF3LMupx1DB/R2MAOUyggh0uAAsfyFAg50IFHv5LS/lF6JKNICZR/ELLN9OgPIkfgGcvsFvMgCPSHGOk9VrYNkRxUEldW+p+pbn7vKtrroXY+g+JrT571hh6q4jKgHYcqq/QkiIn6FmoIyaBshcFtKuFQTUITdq61KPZABxmJWk
::anZwrJA21afmOIYsKYwa57S76/Vlt5xliwXWDXRhJ+NcPVG2gMyGqWWI6j030ICwFlAfQUGGQnVEW9kC37MgKColH0+FAPxVpbxSb9aMpdXFqcR+nT3XMe9wiIXJskN7yfpUO3KnVqgfQcMnqGl7FudDFK39qcbd/gqTE72E4BR/iHZB5TRt1ClQ2XhTC8xvuW3sjeyR
::B9mMdyl22VP1LjBbsISFXjNOJp/tNaKwZdn0LBI5bXQLsg9RqYi/TcFhaDiO6D3m0ysY33wcxbq7u8t8wLTOSAppgUUo56OQNsEbhfDGyr1OfYeGDatFRX8kDXhC5FE+dR1bTcCbcYwWohBHt/0VyjvjaK54zL6L6o0lQhdpUIHzpiUbCtTx+jWY7VoeNMt3+UVu+HaH
::Um+sxRIlG3ZIqX8FKpGxOtREl/EAro8WuMFfKnhKKCCngvVhweX2lAdgurMruQZ+e8zZUkx+pniY4tF8fKztMl2VKiMJO5EztdwPXXuhE40zn7SxTgMLeG3napoZPPm0E2DbSve41vpMG+11IGGOMI8UpAZgaUF02XQjwBxHx8u81IUGZcFzg11mhc5oc7r7rq/vmneY
::SKlX8MG5iqKd96AXgghGcU+NnbJBFXYSUIHWfUBRBZnV/JAm/kLnBExnmAqIzGZQP8q/9yFZPMCcqMcycn+ubDwYAcsM0rhCZSXhTs/1PDCINmw3KSl2uiz0Icj0uk/3+mDgHd9td8TQmgAz6aU9y/MCCyqtHUuAkfSqB8Urt2E5+e5CDeHsdK1w10vXwIN20tc7p6Rx
::In5XLwZRGHh0RzHRayHjsDJ0DLfuRqGlv/Rc5lGxY4Nlu3T8tRRv5MwbliYHcw7fmL4mPTZSRU2+RIGkj7XeSXykrw15nH9rt1yHMn11Q2KlVk+8rtvbO+2eKRXXZDu0R+UVI7nUAmvcoksmB1eTinaUiicFFUGzp+otCVY1J3NYvaZsDkbNCvHI4UlhKbD6HrNGl2ae
::fJlIwy1NtKULZkMXzEYyMT6/UltgQV93RlgIpsfmWqiSariHWsWUcHSraDbZMr4OwQYgdC1f6DYi113JDmB8e5UpmVYzib7pRGFSCTcBjiR9CbkjD+AO0iavSiqJsNWx8+SsbM2/mC28u1T1sJrpnxJ2baNp3FpqbNSWG+WfNufK2I6adXF5kR6ktOKp2a7KeTpng43h
::u84xH+qYL3JLmQhlPVcS++LiV5Idft6tnO4W/4EtTqER0lCSZ3qqD7yG6Wz0hA1H7CcqrFVrmR+dqdeeOM1ZtHahKNDdphyoY4g/S1LR4LPB7yHsX+CA5xi+fKK7MPUWVaJevmc5wsUnuFmBBizh4+9AkiS45JuItBXE5gfgVA+ZHste8pnu69bry/Vao47D2Nx0L6SA
::135u1lHQutiP5s05eARi/wtEeiVnh48LrxxwAnlcbFGPoBe3IQmxljBUAwpPQUTsyM9syM8IezWcTr4mQ+7klxQX7bm/Tl/fHA69xx4y7VC3nIoBka1EKXTNBTsWutP8myTVmSYOIG13T3mWvnVsYlNXwKngKzSxvNbBQ3iCr72fy+InL88om2bOXRDtKzk0lpPII5wh
::S/c7PO3gh3NEvVLHQwePJ8kbcj4Bih1OksEf4udaWPUKCJaVZEeTgGjcZqEzSRZnp3BKMfgYWU4S6eSyr4fvDyfVJPSePgT3ImPZxg8eDh5N5h3oyeB36ELm0FuF9Fc0eL/q5yv6DfBZboT3l6TH5cSZ8CcSmGnTl50jRlJfx/+J/xb/Kf4y/qNGlx2zvm/TQP2aBo6F
::snEEzKxTR3Kj+64gM5fymR5/sZP/yU2G+CDL/wBQSwMEFAAAAAgAACghVOtbAJyCAQAAJwIAAA0AAABtYW5pZmVzdC5qc29uVZHfatswFMbv8xTGVy3UwbZsy+ldy1YotL3ZQgfNLo6ko9SbIxtJaQslsL1FH6MdBMrGsldQ32iSE0p7oT/fdz79Dgfdj6LYNrbF+DCK
::3cPLT/fv5Yd7dL/cH7d2f92zW0eDtfHW2p+/3XPkU09usxN7l9C2PfSoP3GNqPbjA8+8QW2aTgVqSthg9Rplcxec805ZUJAc2UVn+mvUmEx7ARbf5E6aFk0Iy+ESCgvQ3z3Wm1ejKOS6b8jtbNbCUnFPmc2M5iH5pnbTmCW0ZlsaRV8DR+7QgXLvl4+DvQ69Xp8dT0/P
::PiQXH798HvcmG5hR3LUihAArMaGMFpzkkBFRllVacqihFqkAgbQgRZGLSoCEDDMqBJS5JJwg5nlJxY5m8c56nNVL3BqsW7zTCm9DuwxlVWc51rmsCaG1yBkgL0rAmhG/c8pRkoxxVk2AVJWkFKAmsmKTtMRy4qeOVrvJ1bbn1SBAWtTDd6QkaUwLSiQGrW3U3CRezZcw
::xzEDG49W/wFQSwECFAMUAAAACAAAKCFUT/G+zvMNAABuJAAAHAAAAAAAAAAAAAAAgAEAAAAAZmlsZXMvcHJvamVjdC9CVUlMRC1ORVhULnBzMVBLAQIUAxQAAAAIAAAoIVTrWwCcggEAACcCAAANAAAAAAAAAAAAAACAAS0OAABtYW5pZmVzdC5qc29uUEsFBgAAAAAC
::AAIAhQAAANoPAAAAAA==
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
