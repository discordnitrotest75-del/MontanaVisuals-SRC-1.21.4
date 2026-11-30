#requires -Version 5.1
param([string]$JavaHome=$env:JAVA_HOME,[string]$InnoCompiler='', [switch]$AdminOnly, [switch]$NoToolDownload, [string]$ActivationUrl='')
$ErrorActionPreference='Stop'
$root=Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root
Start-Transcript -Path (Join-Path $root 'RELEASE-BUILD.log') -Force | Out-Null
try {
    $release=Join-Path $root 'Release'
    $owner=Join-Path $release 'Owner'
    $friend=Join-Path $release 'ForFriend'
    New-Item -ItemType Directory -Force $owner,$friend | Out-Null
    $csc=Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
    if(-not(Test-Path $csc)){$csc=Join-Path $env:WINDIR 'Microsoft.NET\Framework\v4.0.30319\csc.exe'}
    if(-not(Test-Path $csc)){throw 'Для админки нужен .NET Framework 4.8. На обновлённых Windows 10/11 он уже установлен.'}
    $admin=Join-Path $owner 'Montana-Admin.exe'
    $adminSource=Join-Path $root 'admin-src\Admin.cs'
    if([IO.File]::ReadAllText($adminSource).Contains('@@MODULUS@@')){throw 'В исходник админки не подставлен публичный ключ. Сборка остановлена.'}
    Write-Host 'Собираю отдельную админ-панель...' -ForegroundColor Cyan
    $compile=@('/nologo','/target:winexe','/optimize+','/platform:anycpu',('/out:'+ $admin),('/win32icon:'+(Join-Path $root 'packaging\montana.ico')),('/resource:'+(Join-Path $root 'art\admin-winter.jpg')+',Montana.AdminArt.jpg'),'/r:System.dll','/r:System.Core.dll','/r:System.Security.dll','/r:System.Xml.dll','/r:System.Drawing.dll','/r:System.Windows.Forms.dll',$adminSource)
    & $csc @compile
    if($LASTEXITCODE -ne 0){throw 'Админка не скомпилировалась.'}
    $testLog=Join-Path $owner 'admin-self-test.log'
    $test=Start-Process -FilePath $admin -ArgumentList ('--self-test "'+$testLog+'"') -PassThru
    if(-not $test.WaitForExit(60000)){try{$test.Kill()}catch{};throw 'Самопроверка админки не завершилась за минуту.'}
    if($test.ExitCode -ne 0){throw 'Самопроверка подписи админки не пройдена. Смотри Release\Owner\admin-self-test.log.'}
    [IO.File]::WriteAllText((Join-Path $owner 'README.txt'),'Только владельцу. Открой Montana-Admin.exe и импортируй приватный XML один раз. Он шифруется Windows для текущего пользователя и далее загружается автоматически. История выдачи хранится в %LOCALAPPDATA%\Montana\OwnerTools в зашифрованном виде. Исходный XML сохрани отдельно в безопасном месте; его нет в комплекте. Нельзя отправлять админку или приватный ключ игрокам. Подписанные MONTANA2-ключи проверяются локально, без HWID и сервера активации. Ключ сохраняется до удаления лицензии; срока и глобального одноразового погашения нет. Публичный ключ остался прежним.',[Text.Encoding]::UTF8)
    if($AdminOnly){Write-Host 'Админка собрана и криптографическая самопроверка пройдена. Нужна визуальная проверка Windows.' -ForegroundColor Green;return}
    Write-Host 'Собираю новый мод и лаунчер. Старый JAR не будет использован вместо нового.' -ForegroundColor Cyan
    # Offline signed keys: no activation endpoint required.
    $projectBuild=Join-Path $root 'project\BUILD-NEXT.ps1'
    $args='-NoLogo -NoProfile -ExecutionPolicy Bypass -File "'+$projectBuild+'" -NoLaunch'
    if($JavaHome){$args+=' -JavaHome "'+$JavaHome+'"'}
    $ps=Join-Path $env:WINDIR 'System32\WindowsPowerShell\v1.0\powershell.exe'
    $build=Start-Process -FilePath $ps -ArgumentList $args -NoNewWindow -PassThru -Wait
    if($build.ExitCode -ne 0){throw 'Полная сборка проекта остановлена. Установщик НЕ создан. Смотри project\BUILD-NEXT.log и project\launcher\OUT\build.log. Админка могла уже собраться отдельно.'}
    $out=Join-Path $root 'project\launcher\OUT'
    if(-not(Test-Path (Join-Path $out 'Montana-Launcher.exe')) -or -not(Test-Path (Join-Path $out 'auth\Montana.Auth.exe'))){throw 'Не найдены оба готовых EXE лаунчера и Microsoft-модуля.'}
    # Explicit allow-list: never package the project root, admin tools or owner files.
    $payload=Join-Path $root '.package-payload'
    if(Test-Path $payload){Remove-Item $payload -Recurse -Force}
    New-Item -ItemType Directory $payload | Out-Null
    Copy-Item (Join-Path $out 'Montana-Launcher.exe') $payload
    Copy-Item (Join-Path $out 'auth') (Join-Path $payload 'auth') -Recurse
    foreach($name in @('Montana-Launcher.exe.config')){if(Test-Path(Join-Path $out $name)){Copy-Item (Join-Path $out $name) $payload}}
    foreach($file in Get-ChildItem $payload -File -Recurse){
        if($file.Name -match '(?i)(private[-_]?key|private\.pem|accounts\.dat|license\.key|montana-admin|self-test|build\.log)' -or $file.Extension -in @('.pem','.pfx','.p12','.key')){throw ('В пользовательском payload обнаружен запрещённый файл: '+$file.Name)}
    }
    # Prefer an already installed compiler. Inno Setup 7 may be in the
    # 64-bit Program Files directory; older versions often use x86.
    if(-not $InnoCompiler){
        $candidates = @((Join-Path $root '.build-tools\InnoSetup\ISCC.exe'))
        $bases = @($env:ProgramFiles, ${env:ProgramFiles(x86)}, (Join-Path $env:LOCALAPPDATA 'Programs'))
        foreach($base in $bases){
            if([string]::IsNullOrWhiteSpace($base)){continue}
            foreach($major in @('7','6')){
                $candidates += Join-Path $base ('Inno Setup '+$major+'\ISCC.exe')
            }
        }
        foreach($candidate in $candidates){
            if(Test-Path -LiteralPath $candidate -PathType Leaf){$InnoCompiler=$candidate;break}
        }
        if(-not $InnoCompiler){
            $command=Get-Command ISCC.exe -ErrorAction SilentlyContinue
            if($command -and $command.CommandType -eq 'Application'){$InnoCompiler=$command.Source}
        }
        if(-not $InnoCompiler){
            $uninstallRoots=@('HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall','HKLM:\Software\Microsoft\Windows\CurrentVersion\Uninstall','HKLM:\Software\WOW6432Node\Microsoft\Windows\CurrentVersion\Uninstall')
            foreach($regRoot in $uninstallRoots){
                foreach($entry in @(Get-ChildItem -LiteralPath $regRoot -ErrorAction SilentlyContinue)){
                    $app=Get-ItemProperty -LiteralPath $entry.PSPath -ErrorAction SilentlyContinue
                    if($app -and $app.DisplayName -match '^Inno Setup' -and $app.InstallLocation){
                        $candidate=Join-Path $app.InstallLocation 'ISCC.exe'
                        if(Test-Path -LiteralPath $candidate -PathType Leaf){$InnoCompiler=$candidate;break}
                    }
                }
                if($InnoCompiler){break}
            }
        }
    }
    if(-not $InnoCompiler){
        Add-Type -AssemblyName System.Windows.Forms
        $dialog=New-Object System.Windows.Forms.OpenFileDialog
        $dialog.Title='Выбери ISCC.exe из папки установленного Inno Setup'
        $dialog.Filter='Компилятор Inno Setup (ISCC.exe)|ISCC.exe'
        $dialog.CheckFileExists=$true
        $dialog.RestoreDirectory=$true
        if($env:ProgramFiles){$dialog.InitialDirectory=$env:ProgramFiles}
        try {
            if($dialog.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK){$InnoCompiler=$dialog.FileName}
        } finally {$dialog.Dispose()}
    }
    if(-not $InnoCompiler){throw 'Компилятор не выбран. Нужен ISCC.exe из установленного Inno Setup, а не скачанный установщик программы. Автозагрузка не выполнялась.'}
    if([IO.Path]::GetFileName($InnoCompiler) -ine 'ISCC.exe'){throw 'Нужно выбрать именно компилятор ISCC.exe.'}
    Write-Host ('Использую установленный Inno Setup: '+$InnoCompiler) -ForegroundColor Cyan
    if(-not(Test-Path $InnoCompiler)){throw 'ISCC.exe не найден. Передай полный путь через -InnoCompiler.'}
    Write-Host 'Собираю пользовательский Montana-Setup.exe без админки и приватных ключей...' -ForegroundColor Cyan
    & $InnoCompiler ('/DPublicPayload='+$payload) ('/DPackagingDir='+(Join-Path $root 'packaging')) ('/DReleaseDir='+$release) (Join-Path $root 'packaging\Montana.iss')
    if($LASTEXITCODE -ne 0){throw 'Установщик не скомпилирован. Смотри сообщение ISCC выше.'}
    $setup=Join-Path $friend 'Montana-Setup.exe'
    if(-not(Test-Path $setup)){throw 'Компилятор не создал ожидаемый установщик.'}
    [IO.File]::WriteAllText((Join-Path $friend 'README.txt'),'Передай другу Montana-Setup.exe. Нужна обновлённая Windows 10/11 x64 и интернет. Установка создаёт ярлык, проверяет WebView2 и предлагает открыть лаунчер. Первый запуск: ключ Montana и Microsoft-вход; Java/Minecraft/Fabric скачивает лаунчер. SDK, JDK и Inno Setup другу не нужны. Это неподписанный сертификатом издателя релиз; Windows может показать предупреждение. Не отключай защиту Windows.',[Text.Encoding]::UTF8)
    $sums=@();foreach($binary in @($setup,$admin)){$sums+=((Get-FileHash $binary -Algorithm SHA256).Hash.ToLowerInvariant()+'  '+(Split-Path $binary -Leaf))}
    [IO.File]::WriteAllLines((Join-Path $release 'SHA256SUMS.txt'),$sums,[Text.Encoding]::UTF8)
    Remove-Item $payload -Recurse -Force
    Write-Host 'EXE созданы: Release\ForFriend\Montana-Setup.exe и Release\Owner\Montana-Admin.exe.' -ForegroundColor Green
    Write-Host 'Перед распространением проверь установку, запуск, обновление и удаление на чистой Windows. Сертификат издателя не добавлен.'
} catch {
    Write-Host ('ОШИБКА: '+$_.Exception.Message) -ForegroundColor Red
    exit 1
} finally {Stop-Transcript | Out-Null}
