// Montana Launcher - главное окно (чёрно-белый минимализм, пиксельные иконки).
using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Runtime.InteropServices;
using System.Threading;
using System.Windows.Forms;
using WTimer = System.Windows.Forms.Timer;

namespace MontanaLauncher
{
    static class Program
    {
        [STAThread]
        static void Main(string[] args)
        {
            // Installer verifies the signed key locally.
            if(args.Length==2&&args[0]=="--validate-license"){
                try{var file=new FileInfo(args[1]);if(!file.Exists||file.Length>8192){Environment.ExitCode=2;return;}string receipt=ActivationClient.Resolve(File.ReadAllText(file.FullName,System.Text.Encoding.UTF8));if(!LicenseKey.Check(receipt).Ok){Environment.ExitCode=2;return;}File.WriteAllText(file.FullName,receipt,new System.Text.UTF8Encoding(false));Environment.ExitCode=0;}
                catch{Environment.ExitCode=2;}return;
            }
            if (args.Length > 0 && args[0] == "--self-test")
            {
                Application.EnableVisualStyles(); Application.SetCompatibleTextRenderingDefault(false);
                CheckTests(args.Length > 1 ? args[1] : Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "self-test.log")); return;
            }
            bool created;
            using (var mtx = new Mutex(true, "MontanaLauncher_SingleInstance", out created))
            {
                if (!created) { MessageBox.Show("Montana Launcher уже открыт.", "Montana", MessageBoxButtons.OK, MessageBoxIcon.Information); return; }
                try { System.Net.ServicePointManager.SecurityProtocol = (System.Net.SecurityProtocolType)3072; } catch { }
                System.Net.ServicePointManager.DefaultConnectionLimit = 32;
                Application.EnableVisualStyles();
                Application.SetCompatibleTextRenderingDefault(false);
                Application.ThreadException += (s, e) => MessageBox.Show(e.Exception.Message, "Montana Launcher", MessageBoxButtons.OK, MessageBoxIcon.Error);
                MainForm.CheckIconFont();
                var startup = Settings.Load();
                if (!ActivationGate.Ensure(startup, null)) return;
                Application.Run(new MainForm());
            }
        }
        static void CheckTests(string path)
        {
            try { SelfTests.Run(path); Environment.ExitCode = 0; }
            catch (Exception ex) { try { File.AppendAllText(path, "\nFAILED: " + ex + "\n"); } catch { } Environment.ExitCode = 1; }
        }
    }

    static class Win
    {
        [DllImport("user32.dll")] static extern bool ReleaseCapture();
        [DllImport("user32.dll")] static extern IntPtr SendMessage(IntPtr h, int msg, int wp, int lp);
        [DllImport("dwmapi.dll")] static extern int DwmSetWindowAttribute(IntPtr h, int attr, ref int val, int size);
        [DllImport("shell32.dll")] static extern void SHChangeNotify(int eventId, uint flags, IntPtr a, IntPtr b);

        // Explorer caches shortcut icons; after the exe icon changed, ask it once to reload them (SHCNE_ASSOCCHANGED).
        public static void RefreshShellIconOnce()
        {
            try
            {
                string marker = Path.Combine(Cfg.Root, "icon-revision-2");
                if (File.Exists(marker)) return;
                SHChangeNotify(0x08000000, 0, IntPtr.Zero, IntPtr.Zero);
                Directory.CreateDirectory(Cfg.Root); File.WriteAllText(marker, "1");
            }
            catch { }
        }

        public static void Frame(IntPtr h)
        {
            try { int square = 1; DwmSetWindowAttribute(h, 33, ref square, 4); } catch { }   // DWMWCP_DONOTROUND
            try { int dark = 1; DwmSetWindowAttribute(h, 20, ref dark, 4); } catch { }
        }
        public static void Drag(Form f, MouseEventArgs e)
        {
            if (e.Button != MouseButtons.Left || f == null) return;
            ReleaseCapture();
            SendMessage(f.Handle, 0xA1, 2, 0);
        }
    }

    class MainForm : Form
    {
        readonly Settings S;
        readonly BufferedPanel top = new BufferedPanel(), side = new BufferedPanel(), body = new BufferedPanel();
        readonly HomePage home = new HomePage();
        readonly VersionsPage versions = new VersionsPage();
        readonly NavItem sbHome = new NavItem(), sbVersions = new NavItem(), sbSettings = new NavItem(), sbAccount = new NavItem(), sbFolder = new NavItem(), sbTelegram = new NavItem();
        readonly Pill accPill = new Pill();
        readonly FxButton btnMin = new FxButton(), btnMax = new FxButton(), btnClose = new FxButton();
        Process game;
        bool forceVerify, busy;
        volatile bool closing;
        bool activationOpen,closingForLicense;
        readonly WTimer licenseMonitor=new WTimer();
        Control current;

        public static void CheckIconFont()
        {
            try
            {
                using (var fonts = new System.Drawing.Text.InstalledFontCollection())
                {
                    bool fluent = fonts.Families.Any(f => f.Name == "Segoe Fluent Icons");
                    Theme.IconFont = fluent ? "Segoe Fluent Icons" : "Segoe MDL2 Assets";
                }
            }
            catch { }
        }
        public MainForm():this(true){}
        internal MainForm(bool monitorLicense)
        {
            S = Settings.Load(); Accounts.Load(S);
            Text = Cfg.Brand; FormBorderStyle = FormBorderStyle.None;
            StartPosition = FormStartPosition.CenterScreen; MinimumSize = new Size(1020, 680);
            var desktop = Screen.PrimaryScreen.WorkingArea;
            Size = new Size(Math.Max(1020, Math.Min(1180, desktop.Width - 32)), Math.Max(680, Math.Min(760, desktop.Height - 32)));
            BackColor = Theme.Side; DoubleBuffered = true; KeyPreview = true;
            try { Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch { }
            // Managed optimizers remain installed. Hiding their UI does not remove them.
            lock (ModSync.Off) ModSync.Off.Clear(); S.ModsOff = "";
            top.Dock = DockStyle.Top; top.Height = 44; top.BackColor = Theme.Bar;
            top.Paint += (s, e) =>
            {
                var g = e.Graphics; Ui.Hq(g);
                Logo.Draw(g, 20, 17, 10);
                Pixel.Draw(g, "MONTANA", 2, Theme.Text, new RectangleF(44, 0, 200, 44), StringAlignment.Near);
                using (var pen = new Pen(Theme.Line)) g.DrawLine(pen, 0, 43, top.Width, 43);
            };
            top.MouseDown += (s, e) => { if (e.Clicks == 1) Win.Drag(this, e); };
            top.DoubleClick += (s, e) => ToggleMax(); top.Resize += (s, e) => LayoutTop();
            WinBtn(btnMin, Glyphs.Min, false); btnMin.Click += (s, e) => WindowState = FormWindowState.Minimized;
            WinBtn(btnMax, Glyphs.Max, false); btnMax.Click += (s, e) => ToggleMax();
            WinBtn(btnClose, Glyphs.Close, true); btnClose.Click += (s, e) => Close();
            accPill.ShowAccount = true; accPill.Click += (s, e) => OpenAccountMenu();
            top.Controls.AddRange(new Control[] { accPill, btnMin, btnMax, btnClose });
            side.Dock = DockStyle.Left; side.Width = 184; side.BackColor = Theme.Side;
            Nav(sbHome, Glyphs.Home, "Главная", 20, () => ShowPage(home)); sbHome.Selected = true;
            Nav(sbVersions, Glyphs.Versions, "Версии", 64, () => ShowPage(versions));
            Nav(sbAccount, Glyphs.User, "Аккаунты", 108, () => OpenSettings(SettingsOverlay.Accs));
            Nav(sbSettings, Glyphs.Gear, "Настройки", 152, () => OpenSettings(SettingsOverlay.Game));
            Nav(sbFolder, Glyphs.Brush, "Скриншоты", 212, () => { var folder = Path.Combine(Cfg.GameDir, "screenshots"); Directory.CreateDirectory(folder); Fnt.Open(folder); });
            Nav(sbTelegram, Glyphs.Send, "Telegram", 256, () => OpenLink("https://t.me/montanavisuals"));
            side.Paint += PaintSide;
            body.Dock = DockStyle.Fill; body.BackColor = Theme.Bg;
            home.Dock = DockStyle.Fill; body.Controls.Add(home);
            versions.Dock = DockStyle.Fill; versions.Visible = false; body.Controls.Add(versions);
            versions.PlayRequested += Play; versions.SettingsRequested += () => OpenSettings(SettingsOverlay.Game);
            Controls.Add(body); Controls.Add(side); Controls.Add(top);
            home.Hero.Sub = "Minecraft " + Cfg.McVersion + " · Fabric";
            home.Hero.PlayClick += Play; home.Hero.GearClick += () => OpenSettings(SettingsOverlay.Game);
            home.Profile.OnOpen = OpenAccountMenu;
            home.Build.OnOpen = () => OpenSettings(SettingsOverlay.Game);
            Heads.Updated += HeadsUpdated;
            VisibleChanged += (s, e) => home.Hero.UpdateAnimation();
            Resize += (s, e) => home.Hero.UpdateAnimation();
            current = home; ApplySettings(); RefreshAll(); LayoutTop();
            if(monitorLicense){licenseMonitor.Interval=1000;licenseMonitor.Tick+=(sender,e)=>CheckLicenseLive();Shown+=(sender,e)=>{licenseMonitor.Start();CheckLicenseLive();};}
            FormClosed+=(sender,e)=>licenseMonitor.Dispose();
        }
        void CheckLicenseLive(){
            if(closing||IsDisposed||activationOpen||ActivationGate.CanEnter(S))return;
            activationOpen=true;licenseMonitor.Stop();CloseOverlays();
            body.Enabled=false;side.Enabled=false;accPill.Enabled=false;Hide();
            try{
                if(!ActivationGate.Ensure(S,this)){closingForLicense=true;Close();return;}
                body.Enabled=true;side.Enabled=true;accPill.Enabled=true;
                bool running=false;try{running=game!=null&&!game.HasExited;}catch{}
                if(!running||!S.HideOnPlay){Show();Activate();}
                RefreshAll();
            }finally{activationOpen=false;if(!closing&&!IsDisposed)licenseMonitor.Start();}
        }
        void Nav(NavItem b, string glyph, string text, int y, Action action)
        {
            b.Glyph = glyph; b.Text = text; b.Bounds = new Rectangle(0, y, 183, 40); b.AccessibleName = text;
            b.Click += (s, e) => action(); side.Controls.Add(b);
        }
        void OpenLink(string url) { try { Process.Start(url); } catch (Exception ex) { MessageBox.Show(this, ex.Message, "Montana Launcher", MessageBoxButtons.OK, MessageBoxIcon.Warning); } }
        void PaintSide(object sender, PaintEventArgs e)
        {
            var g = e.Graphics; Ui.Hq(g);
            using (var pen = new Pen(Theme.Line))
            {
                g.DrawLine(pen, side.Width - 1, 0, side.Width - 1, side.Height);
                g.DrawLine(pen, 16, 204, side.Width - 17, 204);
            }
            // Display label only. Cfg.LauncherVersion (updates, user agent, logs, build checks) is unchanged.
            Fnt.Text(g, "1.1 beta", Fnt.Tiny, Theme.Dim, new RectangleF(16, side.Height - 32, side.Width - 32, 18), null);
        }
        void WinBtn(FxButton b, string glyph, bool danger)
        { b.Glyph = glyph; b.Ghost = true; b.Danger = danger; b.Radius = 0; b.Size = new Size(46, 43); b.BackColor = Theme.Bar; b.TabStop = false; }
        void LayoutTop()
        {
            if (top == null || btnClose == null) return;
            int w = top.Width;
            btnClose.Location = new Point(w - 46, 0); btnMax.Location = new Point(w - 92, 0); btnMin.Location = new Point(w - 138, 0);
            accPill.Width = Math.Min(240, accPill.Preferred()); accPill.Location = new Point(w - 150 - accPill.Width, 6);
        }
        void ToggleMax()
        {
            if (WindowState == FormWindowState.Maximized) WindowState = FormWindowState.Normal;
            else { MaximizedBounds = Screen.FromHandle(Handle).WorkingArea; WindowState = FormWindowState.Maximized; }
        }
        protected override CreateParams CreateParams { get { var cp = base.CreateParams; cp.ClassStyle |= 0x20000; cp.Style |= 0x20000; return cp; } }
        protected override void OnHandleCreated(EventArgs e)
        { base.OnHandleCreated(e); Win.Frame(Handle); Win.RefreshShellIconOnce(); Heads.Ui = SynchronizationContext.Current ?? new WindowsFormsSynchronizationContext(); }
        void HeadsUpdated() { if (!IsDisposed) { accPill.Invalidate(); home.Profile.Invalidate(); } }
        protected override bool ProcessCmdKey(ref Message msg, Keys data)
        {
            if (data == Keys.Escape) { var overlay = Controls.OfType<Overlay>().FirstOrDefault(); if (overlay != null && overlay.Dismissable) { overlay.Close(); return true; } }
            return base.ProcessCmdKey(ref msg, data);
        }
        internal void CapturePage(string name, string path)
        {
            CloseOverlays(); ShowPage(name == "versions" ? (Control)versions : home); PerformLayout(); home.PerformLayout(); versions.PerformLayout();
            using (var image = new Bitmap(ClientSize.Width, ClientSize.Height)) { DrawToBitmap(image, ClientRectangle); image.Save(path); }
        }
        internal void ShowPage(Control page)
        {
            if (page != versions) page = home;
            current = page;
            home.Visible = page == home; versions.Visible = page == versions; page.BringToFront();
            sbHome.Selected = page == home; sbVersions.Selected = page == versions;
            home.Hero.UpdateAnimation();
        }
        void ApplySettings()
        {
            Artwork.SetCustom(S.CustomWallpaper);
            Glow.Motion = S.Anim; home.Hero.Animated = S.Anim; home.Hero.Scene.Winter = S.Winter;
            home.Hero.SetFps(S.Smooth); home.Hero.UpdateAnimation(); home.Hero.Invalidate();
        }
        void RefreshAll()
        {
            var acc = Accounts.Current;
            accPill.Acc = acc; accPill.Text = acc == null ? "Войти" : acc.Name; accPill.Dot = acc == null ? Theme.Dim : Theme.Green;
            home.Nick = acc == null ? "" : acc.Name;
            home.Profile.Title = acc == null ? "Подключить Microsoft" : acc.Name;
            home.Profile.Detail = acc == null ? "Войти в Minecraft: Java Edition" : (acc.IsMs ? "Microsoft / Java Edition" : "Локальный профиль");
            home.Profile.Glyph = Glyphs.User;
            home.Build.Title = "Память " + (S.Ram / 1024.0).ToString("0.#") + " ГБ";
            home.Build.Detail = S.WindowWidth + " × " + S.WindowHeight + (S.Fullscreen ? " · полный экран" : "");
            home.Build.Glyph = Glyphs.Game;
            home.Profile.Invalidate(); home.Build.Invalidate(); home.Invalidate(); accPill.Invalidate(); LayoutTop();
        }
        void CloseOverlays() { foreach (var o in Controls.OfType<Overlay>().ToList()) o.Close(); }
        internal SettingsOverlay OpenSettings(int cat)
        {
            CloseOverlays(); var o = new SettingsOverlay(S, cat);
            o.RepairRequested += () => { forceVerify = true; o.Close(); Play(); };
            o.MsRequested += () => { o.Close(); MsLogin(false); }; o.NickRequested += () => { o.Close(); NickLogin(); };
            o.Changed += () => { ApplySettings(); RefreshAll(); };
            o.Closed += () => { S.Save(); ApplySettings(); RefreshAll(); }; o.Open(this); return o;
        }
        void OpenAccountMenu()
        {
            CloseOverlays(); var menu = new AccountMenu(); menu.AnchorRight = new Point(accPill.Right, accPill.Bottom);
            menu.MsRequested += () => MsLogin(false); menu.NickRequested += NickLogin;
            menu.ManageRequested += () => OpenSettings(SettingsOverlay.Accs); menu.Changed += RefreshAll; menu.Open(this);
        }
        void MsLogin(bool launchAfter)
        {
            CloseOverlays();
            if (!MsAuth.Configured) { MessageBox.Show(this, "Распакуй всю папку OUT вместе с auth или повтори сборку.", "Модуль входа не найден"); return; }
            var overlay = new MsLoginOverlay(); overlay.Done += a => { RefreshAll(); if (launchAfter) BeginInvoke((Action)Play); };
            overlay.Closed += RefreshAll; overlay.Open(this); overlay.Start();
        }
        void NickLogin() { CloseOverlays(); var o = new NickOverlay(); o.Done += a => RefreshAll(); o.Open(this); }
        // ---------- запуск ----------

        void SetStatus(string text, bool error)
        {
            home.Hero.Status = text ?? ""; home.Hero.StatusError = error; home.Hero.UpdateAnimation(); home.Hero.Invalidate();
        }

        void Play()
        {
            if (game != null && !game.HasExited) { SetStatus("Игра уже запущена", false); return; }
            if (busy) return;
            if (current != home) ShowPage(home);
            if (!ActivationGate.Ensure(S, this)) { Close(); return; }
            var acc = Accounts.Current;
            if (acc == null) { SetStatus("Войди через Microsoft для запуска игры", false); MsLogin(true); return; }
            S.Nick = acc.Name; S.Save();
            busy = true;
            home.Hero.Busy = true; home.Hero.Title = "ПОДГОТОВКА"; home.Hero.Progress = -1;
            SetStatus("Подготовка…", false);

            var trace = new LaunchTrace();
            trace.Mark("play_clicked");
            var eng = new Engine(S); eng.Trace = trace;
            eng.ForceVerify = forceVerify;
            int lastProgress = 0;
            eng.Report = (t, progress) =>
            {
                int now = Environment.TickCount;
                if (progress >= 0 && progress < 1 && unchecked(now - lastProgress) < 80) return;
                lastProgress = now;
                try { BeginInvoke((Action)(() => { if (!IsDisposed) { SetStatus(t, false); home.Hero.Progress = progress; } })); } catch { }
            };
            home.Hero.UpdateAnimation();
            var th = new Thread(() =>
            {
                try
                {
                    // Independent preparation and sign-in overlap; game starts only after both succeed.
                    var prepared = System.Threading.Tasks.Task.Run(() => eng.Prepare());
                    var authenticated = System.Threading.Tasks.Task.Run(() =>
                    {
                        trace.Mark("account_check_begin");
                        var value = acc.IsMs ? MsAuth.Ensure(acc) : acc;
                        trace.Mark("account_check_complete");
                        return value;
                    });
                    try { System.Threading.Tasks.Task.WaitAll(prepared, authenticated); }
                    catch (AggregateException ex) { throw ex.Flatten().InnerExceptions[0]; }
                    if (closing) return;
                    var a = authenticated.Result;
                    if (!ActivationGate.CanEnter(S)) throw new Exception("Ключ из админ-панели отсутствует или повреждён. Введи его в окне активации.");
                    BeginInvoke((Action)(() => { if (!IsDisposed) { Accounts.AddOrUpdate(a); RefreshAll(); } }));
                    eng.Acc = a;
                    trace.Mark("preparation_complete");
                    var proc = prepared.Result();
                    trace.Mark("java_process_started");
                    BeginInvoke((Action)(() => OnStarted(proc, eng.OutputLog, eng)));
                }
                catch (Exception ex)
                {
                    try { BeginInvoke((Action)(() => OnFailed(ex))); } catch { }
                }
            });
            th.IsBackground = true;
            th.Start();
        }

        void ResetPlay()
        {
            busy = false;
            home.Hero.Busy = false; home.Hero.Progress = -1; home.Hero.Title = "ИГРАТЬ"; home.Hero.UpdateAnimation(); home.Hero.Invalidate();
        }

        void OnFailed(Exception ex)
        {
            ResetPlay();
            SetStatus(ex.Message.Split('\n')[0], true);
            MessageBox.Show(this, ex.Message, "Не удалось запустить", MessageBoxButtons.OK, MessageBoxIcon.Warning);
        }

        void OnStarted(Process proc, string outLog, Engine engine)
        {
            forceVerify = false; busy = false;
            game = proc;
            DateTime started = DateTime.Now;
            home.Hero.Busy = false; home.Hero.Title = "В ИГРЕ"; home.Hero.UpdateAnimation(); home.Hero.Invalidate();
            SetStatus("Minecraft запускается. Проверяем Montana в Fabric…", false);
            var monitor = new WTimer(); monitor.Interval = 500;
            monitor.Tick += (s, e) =>
            {
                if (IsDisposed || game == null || game.HasExited) { monitor.Stop(); monitor.Dispose(); return; }
                IntPtr window = IntPtr.Zero;
                try { proc.Refresh(); window = proc.MainWindowHandle; } catch { return; }
                if (window != IntPtr.Zero)
                {
                    engine.Trace.Mark("minecraft_window_visible");
                    SetStatus("Окно Minecraft открыто · " + engine.Trace.ElapsedSeconds.ToString("0.0") + " с от нажатия «Играть»", false);
                    monitor.Stop(); monitor.Dispose(); if (S.HideOnPlay) Hide();
                }
                else if ((DateTime.Now - started).TotalSeconds > 60)
                {
                    monitor.Stop(); monitor.Dispose();
                    SetStatus("Окно Minecraft пока не появилось. Проверь журнал запуска в настройках.", true);
                }
            };
            monitor.Start();
            proc.EnableRaisingEvents = true;
            proc.Exited += (s, e) =>
            {
                int code = 0; try { code = proc.ExitCode; } catch { }
                try { BeginInvoke((Action)(() => OnExited(code, started, outLog))); } catch { }
            };
            if (proc.HasExited) OnExited(proc.ExitCode, started, outLog);
        }

        void OnExited(int code, DateTime started, string outLog)
        {
            if (game == null) return;
            game = null;
            Show(); if (WindowState == FormWindowState.Minimized) WindowState = FormWindowState.Normal; Activate();
            ResetPlay();
            if (code == 0) { SetStatus("Игра закрыта. До встречи!", false); return; }
            SetStatus("Игра закрылась с ошибкой (код " + code + ")", true);
            var r = MessageBox.Show(this, "Minecraft закрылся с ошибкой (код " + code + ").\n\nОткрыть лог, чтобы посмотреть причину?", "Montana Launcher", MessageBoxButtons.YesNo, MessageBoxIcon.Warning);
            if (r == DialogResult.Yes)
            {
                string latest = Path.Combine(Cfg.GameDir, "logs", "latest.log");
                string open = File.Exists(latest) && File.GetLastWriteTime(latest) >= started ? latest : outLog;
                try { Process.Start("notepad.exe", "\"" + open + "\""); } catch { }
            }
        }


        protected override void OnFormClosing(FormClosingEventArgs e)
        {
            if (!closingForLicense && busy && MessageBox.Show(this, "Подготовка игры ещё идёт. Закрыть лаунчер? Подготовка будет прервана; игра не запустится.", "Montana", MessageBoxButtons.YesNo, MessageBoxIcon.Question) != DialogResult.Yes)
            { e.Cancel = true; return; }
            closing = true; licenseMonitor.Stop(); CloseOverlays(); Heads.Updated -= HeadsUpdated;
            S.Save(); Accounts.Save(); base.OnFormClosing(e);
        }
    }
}
