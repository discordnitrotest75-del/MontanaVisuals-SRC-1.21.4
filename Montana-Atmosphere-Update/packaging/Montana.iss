; Requires Inno Setup 6.4+; compiled only after successful mod/launcher builds.
#ifndef PublicPayload
  #error PublicPayload must point to the filtered launcher output
#endif
#ifndef PackagingDir
  #error PackagingDir is required
#endif
#ifndef ReleaseDir
  #error ReleaseDir is required
#endif
[Setup]
AppId={{5976BE5A-AC6E-4DC3-83D3-916B73790214}
AppName=Montana Launcher
AppVersion=1.6.13
AppPublisher=Montana
DefaultDirName={localappdata}\Montana\Launcher
DefaultGroupName=Montana
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0.19041
OutputDir={#ReleaseDir}\ForFriend
OutputBaseFilename=Montana-Setup
SetupIconFile={#PackagingDir}\montana.ico
UninstallDisplayIcon={app}\Montana-Launcher.exe
WizardStyle=modern dark includetitlebar
WizardStyleFile={#PackagingDir}\montana-dark.vsf
WizardBackColor=$000000
WizardImageBackColor=$000000
WizardSizePercent=110
WizardResizable=yes
DisableWelcomePage=no
WizardImageFile={#PackagingDir}\wizard.bmp,{#PackagingDir}\wizard-240.bmp,{#PackagingDir}\wizard-336.bmp,{#PackagingDir}\wizard-430.bmp
WizardSmallImageFile={#PackagingDir}\wizard-small.bmp,{#PackagingDir}\wizard-small-77.bmp,{#PackagingDir}\wizard-small-97.bmp,{#PackagingDir}\wizard-small-124.bmp
WizardImageStretch=yes
Compression=lzma2/normal
SolidCompression=yes
CloseApplications=yes
RestartApplications=no
SetupLogging=yes
[Languages]
Name: "russian"; MessagesFile: "compiler:Languages\Russian.isl"
[Messages]
WelcomeLabel1=Установка [name]
ClickNext=Нажми «Далее», чтобы продолжить, или «Отмена», чтобы выйти.
WelcomeLabel2=Лаунчер установится только для тебя, права администратора не нужны.%n%nНа следующем шаге введи ключ Montana. Java, Minecraft и игровые файлы лаунчер скачает сам, поэтому нужен интернет.%n%nДля входа в аккаунт Microsoft нужен WebView2. Если его нет, установщик сам скачает и поставит подписанную версию от Microsoft.%n%nМиры и аккаунты в папке .montana при удалении остаются.
SelectDirDesc=Куда установить [name]?
SelectDirLabel3=[name] будет установлен в эту папку.
SelectDirBrowseLabel=Нажми «Далее», чтобы продолжить, или «Обзор», чтобы выбрать другую папку.
WizardSelectTasks=Дополнительно
SelectTasksDesc=Что ещё сделать при установке?
SelectTasksLabel2=Отметь нужное и нажми «Далее»:
ReadyLabel1=Проверь, что всё верно.
ReadyLabel2a=Нажми «Установить», чтобы начать, или «Назад», чтобы что-то изменить.
ReadyLabel2b=Нажми «Установить», чтобы начать.
PreparingDesc=Подготовка к установке [name].
InstallingLabel=Подожди, пока [name] устанавливается.
FinishedHeadingLabel=[name] установлен
FinishedLabelNoIcons=Всё готово.
FinishedLabel=Лаунчер можно открыть из меню «Пуск» или ярлыком на рабочем столе.
ClickFinish=Нажми «Завершить», чтобы закрыть установщик.
ExitSetupMessage=Установка не завершена. Если выйти сейчас, лаунчер не будет установлен.%n%nУстановщик можно запустить снова позже.%n%nВыйти из установки?
[Tasks]
Name: "desktopicon"; Description: "Создать ярлык на рабочем столе"; GroupDescription: "Ярлыки:"
[Files]
Source: "{#PublicPayload}\Montana-Launcher.exe"; DestName: "Montana-LicenseCheck.exe"; Flags: dontcopy
Source: "{#PublicPayload}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "{#PackagingDir}\Verify-WebView.ps1"; Flags: dontcopy
[Icons]
Name: "{group}\Montana Launcher"; Filename: "{app}\Montana-Launcher.exe"; WorkingDir: "{app}"
Name: "{group}\Удалить Montana Launcher"; Filename: "{uninstallexe}"
Name: "{autodesktop}\Montana Launcher"; Filename: "{app}\Montana-Launcher.exe"; WorkingDir: "{app}"; Tasks: desktopicon
[Run]
Filename: "{app}\Montana-Launcher.exe"; Description: "Открыть Montana Launcher"; WorkingDir: "{app}"; Flags: nowait postinstall skipifsilent
[UninstallDelete]
Type: files; Name: "{userappdata}\.montana\game\montana\license.key"
Type: files; Name: "{userappdata}\.montana\game\montana\installation.id"
[Code]
var LicensePage: TInputQueryWizardPage;
    AcceptedKey: String;

procedure StyleInstallerControl(Control: TControl);
var I: Integer; Container: TWinControl;
begin
  Control.StyleElements := Control.StyleElements - [seFont];
  if Control is TNewButton then TNewButton(Control).Font.Color := $00F5F5F5;
  if Control is TNewCheckListBox then begin
    TNewCheckListBox(Control).Color := $00000000;
    TNewCheckListBox(Control).Font.Color := $00F5F5F5;
  end;
  if Control is TNewStaticText then TNewStaticText(Control).Font.Color := $00F5F5F5;
  if Control is TLabel then TLabel(Control).Font.Color := $00F5F5F5;
  if Control is TNewEdit then begin
    TNewEdit(Control).Color := $00161616;
    TNewEdit(Control).Font.Color := $00FFFFFF;
  end;
  if Control is TWinControl then begin
    Container := TWinControl(Control);
    for I := 0 to Container.ControlCount - 1 do StyleInstallerControl(Container.Controls[I]);
  end;
end;
procedure ApplyInstallerTheme;
var I: Integer;
begin
  WizardForm.Color := $00000000;
  WizardForm.Font.Color := $00F5F5F5;
  WizardForm.MainPanel.Color := $00000000;
  WizardForm.InnerPage.Color := $00000000;
  { TNewNotebook does not expose Color to Pascal Script; style its pages. }
  for I := 0 to WizardForm.OuterNotebook.PageCount - 1 do
    WizardForm.OuterNotebook.Pages[I].Color := $00000000;
  { TNewNotebook does not expose Color to Pascal Script; style its pages. }
  for I := 0 to WizardForm.InnerNotebook.PageCount - 1 do
    WizardForm.InnerNotebook.Pages[I].Color := $00000000;
  WizardForm.TasksList.Color := $00000000;
  WizardForm.TasksList.Font.Color := $00F5F5F5;
  WizardForm.ComponentsList.Color := $00000000;
  WizardForm.ComponentsList.Font.Color := $00F5F5F5;
  StyleInstallerControl(WizardForm);
  WizardForm.NextButton.Font.Color := $00F5F5F5;
  WizardForm.BackButton.Font.Color := $00F5F5F5;
  WizardForm.CancelButton.Font.Color := $00F5F5F5;
end;
procedure CurPageChanged(CurPageID: Integer);
begin
  ApplyInstallerTheme;
end;

procedure InitializeWizard;
begin
  LicensePage := CreateInputQueryPage(wpWelcome, 'Активация Montana',
    'Обязательный ключ из админ-панели Montana',
    'Введи подписанный ключ Montana. Проверка локальная, без HWID и сервера. ' +
    'Активация действует до удаления Montana. Приватный XML владельца сюда вводить нельзя.');
  LicensePage.Add('Ключ Montana:', True);
  LicensePage.Surface.Color := $00000000;
  LicensePage.Edits[0].Color := $00161616;
  LicensePage.Edits[0].Font.Color := $00FFFFFF;
  LicensePage.Edits[0].MaxLength := 8192;
  AcceptedKey := '';
  LicensePage.Values[0] := '';
  ApplyInstallerTheme;
end;

function ValidateLicense(Token: String): Boolean;
var RequestFile, Verifier: String; Code: Integer; Resolved: AnsiString;
begin
  Result := False;
  if (Length(Token) < 32) or (Length(Token) > 8192) then exit;
  RequestFile := ExpandConstant('{tmp}\montana-license-input.txt');
  try
    Verifier := ExpandConstant('{tmp}\Montana-LicenseCheck.exe');
    if not FileExists(Verifier) then ExtractTemporaryFile('Montana-LicenseCheck.exe');
    if not SaveStringToFile(RequestFile, AnsiString(Token), False) then exit;
    if Exec(Verifier, '--validate-license "' + RequestFile + '"', '', SW_HIDE,
      ewWaitUntilTerminated, Code) then begin
      if Code = 0 then if LoadStringFromFile(RequestFile, Resolved) then begin
        Result := (Length(Resolved) >= 32) and (Length(Resolved) <= 8192);
        if Result then LicensePage.Values[0] := String(Resolved);
      end;
    end;
  finally
    DeleteFile(RequestFile);
  end;
end;

function ShouldSkipPage(PageID: Integer): Boolean;
begin
  { Always show the key page, including updates. No implicit activation from a previous installation. }
  Result := False;
end;

function NextButtonClick(CurPageID: Integer): Boolean;
begin
  Result := True;
  if CurPageID = LicensePage.ID then begin
    AcceptedKey := '';
    try
      if ValidateLicense(Trim(LicensePage.Values[0])) then AcceptedKey := Trim(LicensePage.Values[0]);
    except
      AcceptedKey := '';
    end;
    Result := AcceptedKey <> '';
    if not Result then MsgBox('Ключ не прошёл локальную проверку подписи. Введи полный пользовательский ключ, выданный админ-панелью Montana. Пустой, повреждённый или чужой ключ не принимается. Сервер и HWID не нужны; для проверяющего приложения нужен .NET Framework 4.8.', mbError, MB_OK);
  end;
end;

procedure CurStepChanged(CurStep: TSetupStep);
var KeyDir: String;
begin
  if CurStep = ssPostInstall then begin
    KeyDir := ExpandConstant('{userappdata}\.montana\game\montana');
    if ValidateLicense(AcceptedKey) then begin
      if not ForceDirectories(KeyDir) then RaiseException('Не удалось создать папку активации.');
      if not SaveStringToFile(KeyDir + '\license.key', AnsiString(AcceptedKey), False) then
        RaiseException('Не удалось сохранить лицензию. Введи её при запуске лаунчера.');
    end else RaiseException('Не удалось повторно проверить подписанный ключ. Установка не активирована.');
    AcceptedKey := '';
    LicensePage.Values[0] := '';
  end;
end;

function HasWebViewAt(Root: Integer; Base: String): Boolean;
var Names: TArrayOfString; I: Integer; ProductName, Version: String;
begin
  Result := False;
  if not RegGetSubkeyNames(Root, Base, Names) then exit;
  for I := 0 to GetArrayLength(Names)-1 do begin
    if RegQueryStringValue(Root, Base + '\' + Names[I], 'name', ProductName) then
      if Pos('webview2', Lowercase(ProductName)) > 0 then
        if RegQueryStringValue(Root, Base + '\' + Names[I], 'pv', Version) then
          if (Version <> '') and (Version <> '0.0.0.0') then begin Result := True; exit; end;
  end;
end;
function HasWebView: Boolean;
begin
  Result := HasWebViewAt(HKCU, 'Software\Microsoft\EdgeUpdate\Clients') or
            HasWebViewAt(HKLM32, 'Software\Microsoft\EdgeUpdate\Clients') or
            HasWebViewAt(HKLM64, 'Software\Microsoft\EdgeUpdate\Clients');
end;
function PrepareToInstall(var NeedsRestart: Boolean): String;
var Code: Integer; Installer, VerifyScript, PowerShell, Params: String; NetRelease: Cardinal;
begin
  Result := '';
  if (not RegQueryDWordValue(HKLM32, 'SOFTWARE\Microsoft\NET Framework Setup\NDP\v4\Full', 'Release', NetRelease)) then NetRelease := 0;
  if NetRelease < 528040 then begin
    Result := 'Нужен .NET Framework 4.8. На обновлённых Windows 10/11 он уже установлен. Обнови Windows и повтори установку.';
    exit;
  end;
  if not ValidateLicense(AcceptedKey) then begin
    Result := 'Нужен действительный ключ из админ-панели. Вернись на страницу активации и введи ключ.';
    exit;
  end;
  if HasWebView then exit;
  try
    WizardForm.StatusLabel.Caption := 'Загрузка Microsoft WebView2…';
    DownloadTemporaryFile('https://go.microsoft.com/fwlink/p/?LinkId=2124703', 'MicrosoftEdgeWebview2Setup.exe', '', nil);
    ExtractTemporaryFile('Verify-WebView.ps1');
    Installer := ExpandConstant('{tmp}\MicrosoftEdgeWebview2Setup.exe');
    VerifyScript := ExpandConstant('{tmp}\Verify-WebView.ps1');
    PowerShell := ExpandConstant('{sys}\WindowsPowerShell\v1.0\powershell.exe');
    Params := '-NoLogo -NoProfile -NonInteractive -ExecutionPolicy Bypass -File "' + VerifyScript + '" -Installer "' + Installer + '"';
    if not Exec(PowerShell, Params, '', SW_HIDE, ewWaitUntilTerminated, Code) then begin
      Result := 'Не удалось проверить подпись WebView2. Установка остановлена.'; exit;
    end;
    if Code <> 0 then begin Result := 'У WebView2 нет действительной подписи Microsoft. Файл не запущен.'; exit; end;
    WizardForm.StatusLabel.Caption := 'Установка Microsoft WebView2…';
    if not Exec(Installer, '/silent /install', '', SW_HIDE, ewWaitUntilTerminated, Code) then begin
      Result := 'Не удалось запустить установку WebView2.'; exit;
    end;
    if (Code <> 0) and (Code <> 3010) then begin Result := 'WebView2 вернул ошибку ' + IntToStr(Code) + '. Повтори установку с подключённым интернетом.'; exit; end;
    if Code = 3010 then NeedsRestart := True;
    if (not NeedsRestart) and (not HasWebView) then Result := 'WebView2 ещё не обнаружен. Перезапусти установщик или Windows.';
  except
    Result := 'Не удалось подготовить WebView2: ' + GetExceptionMessage;
  end;
end;
