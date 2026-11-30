#requires -Version 5.1
param(
    [string]$Work = "$env:USERPROFILE\Desktop\Montana-Visuals-0.9.9-work",
    [string]$MsClientId = '',
    [string]$ActivationUrl = '',
    [switch]$NoLaunch
)
$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $here
$out = Join-Path $here 'OUT'
New-Item -ItemType Directory -Force $out | Out-Null
Start-Transcript -Path (Join-Path $out 'build.log') -Force | Out-Null
try {
    # ActivationUrl is an ignored legacy parameter; key validation is local.
    Write-Host 'Montana Launcher 1.6.13-key-winter - сборка и локальная проверка' -ForegroundColor Cyan
    $csc = Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
    if (-not (Test-Path $csc)) { $csc = Join-Path $env:WINDIR 'Microsoft.NET\Framework\v4.0.30319\csc.exe' }
    if (-not (Test-Path $csc)) { throw 'Нужен .NET Framework 4.8 (в Windows 10/11 обычно уже установлен).' }
    $fw = Split-Path $csc
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    function Read-Entry($zip, [string]$name) {
        $entry = $zip.GetEntry($name)
        if (-not $entry) { return $null }
        $reader = New-Object IO.StreamReader($entry.Open(), [Text.Encoding]::UTF8)
        try { return $reader.ReadToEnd() } finally { $reader.Dispose() }
    }
    function Read-Mod([string]$file) {
        $zip = [IO.Compression.ZipFile]::OpenRead($file)
        try { $text = Read-Entry $zip 'fabric.mod.json'; if (-not $text) { throw "Не Fabric-мод: $file" }; return ($text | ConvertFrom-Json) } finally { $zip.Dispose() }
    }
    # Preserve the user's existing Minecraft client and key. Only build from a Standard mod.
    $roots = @($Work, (Join-Path $here 'payload'), (Join-Path (Split-Path $here -Parent) 'Montana-Visuals-0.9.9-work')) | Select-Object -Unique
    # Guard edition is pinned to the protected payload. Rebuild protection explicitly to update it.
    $pinFile = Join-Path $here 'protection\payload.sha256'
    if (-not (Test-Path $pinFile)) { throw 'Нет контрольной суммы защищённого Montana.' }
    $pin = [regex]::Match([IO.File]::ReadAllText($pinFile).Trim(), '^([0-9a-f]{64})\s+([^\\/]+\.jar)$')
    if (-not $pin.Success) { throw 'Повреждён protection/payload.sha256.' }
    $pinned = Join-Path (Join-Path $here 'payload') $pin.Groups[2].Value
    if (-not (Test-Path $pinned)) { throw 'Не найден защищённый JAR в payload.' }
    $actual = (Get-FileHash -Algorithm SHA256 -LiteralPath $pinned).Hash.ToLowerInvariant()
    if ($actual -ne $pin.Groups[1].Value) { throw 'Защищённый JAR изменён. Верни файл из архива либо пересобери protection/rebuild.py.' }
    $modJar = Get-Item -LiteralPath $pinned
    $meta = Read-Mod $modJar.FullName
    if ($meta.id -ne 'montana') { throw 'Выбранный JAR не содержит мод montana.' }
    Write-Host ('Мод: ' + $meta.version + ' / ' + $modJar.FullName)
    $zip = [IO.Compression.ZipFile]::OpenRead($modJar.FullName)
    try {
        $entry = $zip.GetEntry('dev/montana/License.class')
        if (-not $entry) { throw 'В моде не найден класс License.' }
        $memory = New-Object IO.MemoryStream
        $stream = $entry.Open()
        try { $stream.CopyTo($memory); $ascii = [Text.Encoding]::ASCII.GetString($memory.ToArray()) } finally { $stream.Dispose(); $memory.Dispose() }
        $match = [regex]::Match($ascii, 'MIIBIj[A-Za-z0-9+/]{300,}={0,2}')
        if (-not $match.Success) { throw 'Не удалось извлечь публичный ключ именно из выбранного мода. Сборка остановлена, чтобы не выпускать несовместимые ключи.' }
        $pubKey = $match.Value
        $policy = Read-Entry $zip 'montana-build.properties'
        $guard = Read-Entry $zip 'META-INF/montana-protection.json'
        $hwidText=Read-Entry $zip 'META-INF/montana-hwid.json'
        if(-not $hwidText -or ($hwidText|ConvertFrom-Json).scheme -ne 'MONTANA2-LOCAL1'){throw 'В payload нет локальной проверки ключа. Пересобери мод из обновлённых исходников.'}
        if (-not $guard -or ($guard | ConvertFrom-Json).kind -ne 'selective-policy-vm') { throw 'Выбран JAR без ожидаемой защиты.' }
        $needsKey = $true
    } finally { $zip.Dispose() }
    # Pick optimization mods from the current work folder first, otherwise the packaged dependencies.
    $optDir = $null
    foreach ($root in $roots) {
        if (-not (Test-Path $root)) { continue }
        $api = Get-ChildItem $root -Recurse -File -Filter 'fabric-api-*.jar' |
            Where-Object { $_.FullName -notmatch '\\(ONLY-FOR-ME|old-backups|backup|backups|\.gradle)\\' } |
            Sort-Object LastWriteTime -Descending | Select-Object -First 1
        if ($api) { $optDir = $api.DirectoryName; break }
    }
    if (-not $optDir) { throw 'Не найдена папка модов с Fabric API.' }
    $mods = @($modJar)
    foreach ($file in Get-ChildItem $optDir -File -Filter '*.jar') {
        $data = Read-Mod $file.FullName
        if ($data.id -ne 'montana') { $mods += $file }
    }
    $ids = @{}
    foreach ($file in $mods) { $id = (Read-Mod $file.FullName).id; if ($ids.ContainsKey($id)) { throw "Два встроенных мода с ID $id" }; $ids[$id] = $file.Name }
    if (-not $ids.ContainsKey('fabric-api')) { throw 'В пакете нет Fabric API.' }
    # Public client identifier; use the existing approved application, never somebody else's ID.
    if (-not $MsClientId) {
        $idFiles = @((Join-Path $here 'ms-client-id.txt'), (Join-Path (Split-Path $here -Parent) 'Montana-Launcher\ms-client-id.txt'), (Join-Path $env:APPDATA '.montana\ms-client-id.txt'))
        foreach ($file in $idFiles) { if (Test-Path $file) { $candidate = [IO.File]::ReadAllText($file).Trim(); $guid = [Guid]::Empty; if ([Guid]::TryParse($candidate, [ref]$guid) -and $guid -ne [Guid]::Empty) { $MsClientId = $candidate; break } } }
    }
    # The main Microsoft flow uses CmlLib's default interactive provider.
    # A custom Client ID is optional and is used only by the legacy fallback.
    if ($MsClientId) {
        $guid = [Guid]::Empty
        if (-not [Guid]::TryParse($MsClientId, [ref]$guid) -or $guid -eq [Guid]::Empty) { throw 'Некорректный необязательный MsClientId.' }
    }
    if (-not [Environment]::Is64BitOperatingSystem) { throw 'Этот модуль входа собран для 64-битной Windows.' }
    $dotnet = Get-Command dotnet -ErrorAction SilentlyContinue
    if (-not $dotnet) { throw 'Для сборки модуля входа нужен .NET 8 SDK (x64): https://dotnet.microsoft.com/download/dotnet/8.0 — именно SDK, не Runtime. После установки повтори сборку.' }
    $sdks = & $dotnet.Source --list-sdks
    if (-not ($sdks | Where-Object { $_ -match '^8\.' })) { throw 'Установи .NET 8 SDK (x64) и повтори сборку.' }
    Write-Host 'Собираю CmlLib + WebView2 модуль входа (первый запуск скачает NuGet-пакеты)...'
    $authOut = Join-Path $out 'auth'
    if (Test-Path $authOut) { Remove-Item $authOut -Recurse -Force }
    & $dotnet.Source publish (Join-Path $here 'auth-helper\Montana.Auth.csproj') -c Release -r win-x64 --self-contained true -o $authOut /p:PublishTrimmed=false
    if ($LASTEXITCODE -ne 0) { throw 'Не собран модуль Microsoft-входа. Смотри OUT\build.log; проверь SDK и доступ к NuGet.' }
    $authExe = Join-Path $authOut 'Montana.Auth.exe'
    if (-not (Test-Path $authExe)) { throw 'Сборка не создала auth/Montana.Auth.exe.' }
    & $authExe --self-test
    if ($LASTEXITCODE -ne 0) { throw 'Не прошла проверка защищённого хранилища Microsoft-аккаунтов.' }
    $tmp = Join-Path $here '_build'
    if (Test-Path $tmp) { Remove-Item $tmp -Recurse -Force }
    New-Item -ItemType Directory -Force $tmp | Out-Null
    $resources = @()
    foreach ($file in $mods) { $resources += "/resource:`"$($file.FullName)`",mods/$($file.Name)" }
    if ($needsKey) { [IO.File]::WriteAllText((Join-Path $tmp 'needkey.txt'), '1'); $resources += "/resource:`"$tmp\needkey.txt`",montana.needkey" }
    $resources += "/resource:`"$here\assets\winter.jpg`",art/winter.jpg"
    foreach ($file in Get-ChildItem (Join-Path $here 'src') -Filter '*.cs') {
        $text = [IO.File]::ReadAllText($file.FullName)
        $text = $text.Replace('@@PUBKEY@@', $pubKey).Replace('@@ACTIVATION_URL@@', $ActivationUrl).Replace('@@MS_CLIENT_ID@@', $MsClientId).Replace('@@MOD_VERSION@@', [string]$meta.version)
        [IO.File]::WriteAllText((Join-Path $tmp $file.Name), $text, (New-Object Text.UTF8Encoding($true)))
    }
    $exe = Join-Path $out 'Montana-Launcher.exe'
    $compilerArgs = @('/nologo', '/target:winexe', '/optimize+', '/platform:anycpu', '/codepage:65001', '/langversion:5', "/out:$exe",
        '/r:System.dll', '/r:System.Core.dll', '/r:System.Drawing.dll', '/r:System.Windows.Forms.dll', '/r:System.Security.dll',
        "/r:$fw\System.Web.Extensions.dll", "/r:$fw\System.IO.Compression.dll", "/r:$fw\System.IO.Compression.FileSystem.dll")
    if (Test-Path (Join-Path $here 'assets\montana.ico')) { $compilerArgs += "/win32icon:$here\assets\montana.ico" }
    $compilerArgs += $resources
    $compilerArgs += Get-ChildItem $tmp -Filter '*.cs' | ForEach-Object { $_.FullName }
    & $csc @compilerArgs
    if ($LASTEXITCODE -ne 0) { throw 'Компилятор обнаружил ошибку. Подробности выше и в OUT\build.log.' }
    # No Client ID file is required for the default CmlLib provider.
    # No hardware collector. Owner-signed keys remain mandatory; no device binding.
    Write-Host 'Запускаю изолированные тесты и отрисовку страниц...'
    $testLog = Join-Path $out 'self-test.log'
    $testArgs = '--self-test "' + $testLog + '"'
    $process = Start-Process -FilePath $exe -ArgumentList $testArgs -PassThru
    if (-not $process.WaitForExit(120000)) { $process.Kill(); throw 'Проверка не завершилась за 2 минуты. Смотри OUT\self-test.log.' }
    if ($process.ExitCode -ne 0) { if (Test-Path $testLog) { Get-Content $testLog }; throw 'Локальные тесты не пройдены. Смотри OUT\self-test.log.' }
    Remove-Item $tmp -Recurse -Force
    Write-Host 'Сборка и локальные тесты пройдены. Скриншоты интерфейса: OUT\ui-check.' -ForegroundColor Green
    Write-Host 'Остаётся live-проверка: Microsoft -> Xbox -> профиль Minecraft -> запуск игры.'
    if (-not $NoLaunch) { Start-Process $exe }
} catch {
    Write-Host ('ОШИБКА: ' + $_.Exception.Message) -ForegroundColor Red
    exit 1
} finally { Stop-Transcript | Out-Null }
