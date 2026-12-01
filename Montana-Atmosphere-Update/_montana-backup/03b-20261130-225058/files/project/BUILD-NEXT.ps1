#requires -Version 5.1
param([string]$JavaHome = $env:JAVA_HOME, [switch]$NoLaunch, [switch]$VisualsOnly, [string]$ActivationUrl='')
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Start-Transcript -Path (Join-Path $root 'BUILD-NEXT.log') -Force | Out-Null
try {
    if (-not $JavaHome) {
        $cmd = Get-Command java -ErrorAction SilentlyContinue
        if ($cmd) { $JavaHome = Split-Path (Split-Path $cmd.Source -Parent) -Parent }
    }
    if (-not $JavaHome) { throw 'Установи JDK 21 и задай JAVA_HOME либо параметр -JavaHome.' }
    $java = Join-Path $JavaHome 'bin\java.exe'
    $javac = Join-Path $JavaHome 'bin\javac.exe'
    if (-not (Test-Path $java) -or -not (Test-Path $javac)) { throw 'Для сборки визуалов нужен JDK 21 (не только Java Runtime). Установи JDK 21 и укажи JAVA_HOME либо параметр -JavaHome.' }
    # Java writes version information to stderr on success. Read it without
    # converting native stderr into a terminating PowerShell 5.1 error.
    $probeInfo = New-Object System.Diagnostics.ProcessStartInfo
    $probeInfo.FileName = $java
    $probeInfo.Arguments = '-version'
    $probeInfo.UseShellExecute = $false
    $probeInfo.CreateNoWindow = $true
    $probeInfo.RedirectStandardOutput = $true
    $probeInfo.RedirectStandardError = $true
    $probe = New-Object System.Diagnostics.Process
    $probe.StartInfo = $probeInfo
    try {
        if (-not $probe.Start()) { throw 'Не удалось запустить java.exe.' }
        $probeOut = $probe.StandardOutput.ReadToEndAsync()
        $probeErr = $probe.StandardError.ReadToEndAsync()
        if (-not $probe.WaitForExit(15000)) {
            try { $probe.Kill() } catch { }
            throw 'java -version не завершилась за 15 секунд.'
        }
        $version = $probeOut.Result + [Environment]::NewLine + $probeErr.Result
        if ($probe.ExitCode -ne 0) { throw ('java -version завершилась с ошибкой: ' + $version.Trim()) }
    } finally { $probe.Dispose() }
    if ($version -notmatch 'version "21[.\"]') { throw 'Эта ветка собирается JDK 21. Передай -JavaHome с папкой JDK 21, чтобы не менять остальные Java в системе.' }
    $env:JAVA_HOME = $JavaHome
    $env:PATH = (Join-Path $JavaHome 'bin') + ';' + $env:PATH
    & (Join-Path $root 'tests\revision-2\RUN-TESTS.ps1') -JavaHome $JavaHome
    if($LASTEXITCODE -ne 0){throw 'Regression tests failed.'}
    & (Join-Path $root 'tests\release-fixes\RUN-TESTS.ps1') -JavaHome $JavaHome
    & (Join-Path $root 'tests\release-fixes\RUN-KEY-GATE-TESTS.ps1') -JavaHome $JavaHome
    $tools = Join-Path $root '.build-tools'
    $gradle = Join-Path $tools 'gradle-8.12.1\bin\gradle.bat'
    if (-not (Test-Path $gradle)) {
        New-Item -ItemType Directory -Force $tools | Out-Null
        $archive = Join-Path $tools 'gradle-8.12.1-bin.zip'
        $url = 'https://services.gradle.org/distributions/gradle-8.12.1-bin.zip'
        [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
        Write-Host 'Загружаю официальный Gradle 8.12.1 и проверяю SHA256...'
        $checksumFile = Join-Path $tools 'gradle-8.12.1-bin.zip.sha256'
        Invoke-WebRequest ($url + '.sha256') -OutFile $checksumFile -UseBasicParsing -TimeoutSec 120
        $checksum = [System.IO.File]::ReadAllText($checksumFile, [System.Text.Encoding]::UTF8).Trim()
        if ($checksum -notmatch '^[0-9a-fA-F]{64}$') { throw 'Не получена корректная контрольная сумма Gradle.' }
        Invoke-WebRequest $url -OutFile $archive -UseBasicParsing -TimeoutSec 300
        if ((Get-FileHash $archive -Algorithm SHA256).Hash -ne $checksum) { Remove-Item $archive; throw 'Контрольная сумма Gradle не совпала.' }
        Expand-Archive $archive -DestinationPath $tools -Force
        Remove-Item $archive
    }
    $modProperties=[IO.File]::ReadAllText((Join-Path $root 'visuals\gradle.properties'))
    $modMatch=[regex]::Match($modProperties,'(?m)^mod_version=([^\r\n]+)')
    if(-not $modMatch.Success){throw 'Missing mod_version in gradle.properties'}
    $modVersion=$modMatch.Groups[1].Value.Trim()
    if($modVersion -notmatch '^[A-Za-z0-9.+_-]+$'){throw 'Invalid mod_version'}
    Write-Host ('Собираю Montana Visuals '+$modVersion+' для Minecraft 1.21.4...') -ForegroundColor Cyan
    & $gradle --no-daemon -p (Join-Path $root 'visuals') clean build '-PrequireLicense=true'
    if ($LASTEXITCODE -ne 0) { throw 'Визуалы не собрались. Лаунчер НЕ будет собран со старым модом. Смотри BUILD-NEXT.log.' }
    $mod = Join-Path $root ('visuals\build\libs\montana-'+$modVersion+'+1.21.4.jar')
    if (-not (Test-Path $mod)) { throw 'Не найден новый remapped JAR. Сборка остановлена.' }
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [IO.Compression.ZipFile]::OpenRead($mod)
    try {
        foreach ($name in @('META-INF/montana-hwid.json','dev/montana/gui/MenuState.class','dev/montana/fx/SkyMotion.class','META-INF/montana-protection.json','dev/montana/util/ConfigCodec.class','dev/montana/cosmetics/EmoteCatalog.class','dev/montana/fx/SnowSurface.class','dev/montana/fx/SnowTransition.class','dev/montana/fx/VisualWeather.class','dev/montana/fx/ZoneBounds.class','dev/montana/fx/RibbonMath.class','dev/montana/util/FailureThrottle.class','dev/montana/fx/RenderSafety.class','dev/montana/modules/HitColor.class','dev/montana/fx/CurrencyMesh.class','dev/montana/fx/BlockZoneMesh.class','dev/montana/gui/SettingIcons.class','dev/montana/util/SocialLinks.class','dev/montana/cosmetics/EmoteWheelMath.class','dev/montana/modules/ScreenBokeh.class','dev/montana/fx/AtmosphereMath.class','assets/montana/textures/misc/lens_bokeh.png','dev/montana/modules/Emotes.class','dev/montana/modules/ItemZones.class','dev/montana/gui/WallpaperScreen.class','dev/montana/gui/EmoteWheelScreen.class','dev/montana/hud/LyricChunks.class','dev/montana/util/LicenseClock.class','assets/montana/textures/cosmetics/cosmetic_previews.png','assets/montana/textures/misc/white.png','dev/montana/util/AppearanceUpgrade.class','dev/montana/util/ImageClipboard.class','dev/montana/mixin/ScreenshotClipboardMixin.class','assets/montana/textures/gui/winter.png')) {
            if (-not $zip.GetEntry($name)) { throw ('В новом JAR отсутствует: ' + $name) }
        }
        foreach ($old in @('winter_village.png','minecraft_morning.png','newyear_night.png','newyear_tree.png','wallpaper_atlas.png','landscape.png','liquid_marble.png','lock_reference.png','minecraft_dusk.png','purple_liquid.png','rose_landscape.png','sakura.png','violet_chrome.png')) {
            if ($zip.GetEntry('assets/montana/textures/gui/' + $old)) { throw ('В JAR остались старые обои: ' + $old) }
        }
        foreach ($oldVideo in @('assets/montana/wallpaper/winter.mvw','assets/montana/wallpapers/winter_evening.mvw')) { if($zip.GetEntry($oldVideo)){throw ('В JAR осталось старое видео: '+$oldVideo)} }
    } finally { $zip.Dispose() }
    $payload = Join-Path $root ('launcher\payload\Montana-Visuals-Standard-'+$modVersion+'+1.21.4.jar')
    Copy-Item $mod $payload -Force
    $sum = (Get-FileHash $payload -Algorithm SHA256).Hash.ToLowerInvariant()
    [IO.File]::WriteAllText((Join-Path $root 'launcher\protection\payload.sha256'), $sum + '  ' + [IO.Path]::GetFileName($payload) + [Environment]::NewLine)
    if ($VisualsOnly) {
        $visualOut = Join-Path $root 'OUT-VISUALS'
        New-Item -ItemType Directory -Force $visualOut | Out-Null
        $standalone = Join-Path $visualOut ([IO.Path]::GetFileName($payload))
        Copy-Item $mod $standalone -Force
        [IO.File]::WriteAllText((Join-Path $visualOut 'SHA256.txt'), $sum + '  ' + [IO.Path]::GetFileName($standalone) + [Environment]::NewLine)
        Write-Host ('Мод собран: ' + $standalone) -ForegroundColor Green
        Write-Host 'Это JAR для проверки на Fabric 1.21.4 с действующим ключом. Для обновления встроенного payload лаунчера используй BUILD-RELEASE.bat.'
        return
    }
    Write-Host 'Визуалы собраны. Теперь собираю лаунчер и Microsoft-модуль...' -ForegroundColor Cyan
    & (Join-Path $root 'launcher\build-launcher.ps1') -NoLaunch
    if ($LASTEXITCODE -ne 0) { throw 'Ошибка сборки лаунчера. Смотри launcher\OUT\build.log.' }
    Write-Host 'Сборка завершена. Для распространения копируй целиком launcher\OUT.' -ForegroundColor Green
    Write-Host 'Нужна игровая проверка: метель, 4 неба, экранные блики, Discord, F2/буфер, леденец, косметика, танцы, Microsoft-вход.'
    if (-not $NoLaunch) { Start-Process (Join-Path $root 'launcher\OUT\Montana-Launcher.exe') }
} catch {
    Write-Host ('ОШИБКА: ' + $_.Exception.Message) -ForegroundColor Red
    exit 1
} finally { Stop-Transcript | Out-Null }
