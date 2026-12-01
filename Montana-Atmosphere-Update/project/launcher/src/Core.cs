// Montana Launcher - базовые классы: настройки, JSON, сеть.
// C# 5 / .NET Framework 4.x (собирается встроенным в Windows csc.exe)
using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Net;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Web.Script.Serialization;

namespace MontanaLauncher
{
    static class Cfg
    {
        public const string McVersion = "1.21.4";
        public const string LoaderVersion = "0.16.10";
        public const string Brand = "Montana Launcher";
        public const string LauncherVersion = "1.6.13-key-winter";
        public const string ModVersion = "@@MOD_VERSION@@";
        public const string ManifestUrl = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
        public const string JavaAllUrl = "https://launchermeta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json";
        public const string AssetsUrl = "https://resources.download.minecraft.net/";
        public static string FabricUrl { get { return "https://meta.fabricmc.net/v2/versions/loader/" + McVersion + "/" + LoaderVersion + "/profile/json"; } }
        public static string FabricId { get { return "fabric-loader-" + LoaderVersion + "-" + McVersion; } }

        static string AppData { get { return Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData); } }
        public static string Root { get { return string.IsNullOrEmpty(Environment.GetEnvironmentVariable("MONTANA_TEST_ROOT")) ? Path.Combine(AppData, ".montana") : Environment.GetEnvironmentVariable("MONTANA_TEST_ROOT"); } }
        public static string McRoot { get { return Path.Combine(AppData, ".minecraft"); } }
        public static string GameDir { get { return Path.Combine(Root, "game"); } }
        public static string Libraries { get { return Path.Combine(Root, "libraries"); } }
        public static string Assets { get { return Path.Combine(Root, "assets"); } }
        public static string Versions { get { return Path.Combine(Root, "versions"); } }
        public static string Runtime { get { return Path.Combine(Root, "runtime"); } }
        public static string Logs { get { return Path.Combine(Root, "logs"); } }

        // Где мод ищет ключ (относительно папки игры). Сборщик подставляет значение из install.ps1.
        public const string KeyRelPath = "montana\\license.key";
        // Публичный RSA-ключ мода (сборщик берёт его из License.java, чтобы лаунчер проверял ключи так же, как мод).
        public const string PubKey = "@@PUBKEY@@";
        public const string ActivationUrl = ""; // Unused legacy compatibility constant.
        // Client ID приложения Azure для входа через Microsoft. Сборщик подставляет значение из ms-client-id.txt.
        public static string MsClientId { get { return AuthSettings.ClientId; } }
        public static string Cache { get { return Path.Combine(Root, "cache"); } }

        public static bool HasResource(string name)
        {
            return Assembly.GetExecutingAssembly().GetManifestResourceNames().Contains(name);
        }
        public static bool NeedsKey { get { return true; } }
    }

    class Settings
    {
        public string Nick = "";
        public int Ram = 0;
        public string Key = "";
        public bool HideOnPlay = true;
        public bool Fireflies = true;
        public bool Winter = true;
        public bool CustomWallpaper = false;
        public bool Anim = true;     // анимированные обои
        public bool Smooth = true;  // 60 FPS вместо 30
        public int WindowWidth = 1280, WindowHeight = 720;
        public bool Fullscreen = false;
        public string ModsOff = "";  // выключенные моды через |

        static string FilePath { get { return Path.Combine(Cfg.Root, "launcher.cfg"); } }

        public static Settings Load()
        {
            var s = new Settings();
            bool currentWallpaper = false;
            try
            {
                if (File.Exists(FilePath))
                {
                    foreach (var line in File.ReadAllLines(FilePath, Encoding.UTF8))
                    {
                        int i = line.IndexOf('=');
                        if (i <= 0) continue;
                        string k = line.Substring(0, i), v = line.Substring(i + 1);
                        if (k == "nick") s.Nick = v;
                        else if (k == "ram") int.TryParse(v, out s.Ram);
                        else if (k == "key") s.Key = ""; // Canonical license file only.
                        else if (k == "hide") s.HideOnPlay = v == "1";
                        else if (k == "fireflies") s.Fireflies = v == "1";
                        else if (k == "winter") s.Winter = v == "1";
                        else if (k == "customwallpaper") s.CustomWallpaper = v == "1";
                        else if (k == "wallpaper_revision") currentWallpaper = v == "4";
                        else if (k == "anim") s.Anim = v == "1";
                        else if (k == "smooth") s.Smooth = v == "1";
                        else if (k == "modsoff") s.ModsOff = v;
                        else if (k == "width") int.TryParse(v, out s.WindowWidth);
                        else if (k == "height") int.TryParse(v, out s.WindowHeight);
                        else if (k == "fullscreen") s.Fullscreen = v == "1";
                    }
                }
            }
            catch { }
            if (!currentWallpaper) { s.Winter = true; s.CustomWallpaper = false; }
            // Setup stores the license separately from launcher.cfg. Reuse it on every ordinary launch.
            if (!LicenseKey.Check(s.Key).Ok)
            {
                string savedLicense = LicenseKey.FindExisting();
                if (!string.IsNullOrEmpty(savedLicense)) s.Key = savedLicense;
            }
            if (s.Ram <= 0) s.Ram = SysInfo.DefaultRamMb();
            if (s.Ram > SysInfo.MaxRamMb()) s.Ram = SysInfo.MaxRamMb();
            s.WindowWidth = Math.Max(854, Math.Min(7680, s.WindowWidth));
            s.WindowHeight = Math.Max(480, Math.Min(4320, s.WindowHeight));
            return s;
        }

        public void Save()
        {
            try
            {
                Directory.CreateDirectory(Cfg.Root);
                File.WriteAllLines(FilePath, new[] {
                    "nick=" + Nick,
                    "ram=" + Ram,
                    "key=", // Do not retain an activation copy after uninstall.
                    "hide=" + (HideOnPlay ? "1" : "0"),
                    "fireflies=" + (Fireflies ? "1" : "0"), "winter=" + (Winter ? "1" : "0"),
                    "wallpaper_revision=4",
                    "customwallpaper=" + (CustomWallpaper ? "1" : "0"),
                    "anim=" + (Anim ? "1" : "0"),
                    "smooth=" + (Smooth ? "1" : "0"),
                    "width=" + WindowWidth, "height=" + WindowHeight, "fullscreen=" + (Fullscreen ? "1" : "0"),
                    "modsoff=" + (ModsOff ?? "") }, new UTF8Encoding(false));
            }
            catch { }
        }
    }

    static class SysInfo
    {
        [StructLayout(LayoutKind.Sequential)]
        class MEMORYSTATUSEX
        {
            public uint dwLength = 64; public uint dwMemoryLoad; public ulong ullTotalPhys; public ulong ullAvailPhys;
            public ulong ullTotalPageFile; public ulong ullAvailPageFile; public ulong ullTotalVirtual; public ulong ullAvailVirtual; public ulong ullAvailExtendedVirtual;
        }
        [DllImport("kernel32.dll")]
        static extern bool GlobalMemoryStatusEx([In, Out] MEMORYSTATUSEX m);

        public static int TotalRamMb()
        {
            try { var m = new MEMORYSTATUSEX(); if (GlobalMemoryStatusEx(m)) return (int)(m.ullTotalPhys / (1024 * 1024)); } catch { }
            return 8192;
        }
        public static int MaxRamMb() { int t = TotalRamMb(); int max = t - 2048; if (max < 2048) max = 2048; if (max > 16384) max = 16384; return max / 512 * 512; }
        public static int DefaultRamMb() { int t = TotalRamMb(); int d = t >= 12000 ? 6144 : (t >= 7000 ? 4096 : 3072); return Math.Min(d, MaxRamMb()); }
        public static bool IsArm()
        {
            return string.Equals(Environment.GetEnvironmentVariable("PROCESSOR_ARCHITECTURE"), "ARM64", StringComparison.OrdinalIgnoreCase)
                || string.Equals(Environment.GetEnvironmentVariable("PROCESSOR_ARCHITEW6432"), "ARM64", StringComparison.OrdinalIgnoreCase);
        }
    }

    static class J
    {
        static JavaScriptSerializer Ser() { var s = new JavaScriptSerializer(); s.MaxJsonLength = int.MaxValue; s.RecursionLimit = 1000; return s; }
        public static Dictionary<string, object> Parse(string text) { return Ser().DeserializeObject(text) as Dictionary<string, object>; }
        static object Get(object o, string k) { var d = o as Dictionary<string, object>; object v; if (d != null && d.TryGetValue(k, out v)) return v; return null; }
        public static Dictionary<string, object> O(object o, string k) { return Get(o, k) as Dictionary<string, object>; }
        public static object[] A(object o, string k) { return Get(o, k) as object[]; }
        public static string S(object o, string k) { var v = Get(o, k); return v == null ? null : Convert.ToString(v, System.Globalization.CultureInfo.InvariantCulture); }
        public static long L(object o, string k) { var v = Get(o, k); if (v == null) return -1; try { return Convert.ToInt64(v); } catch { return -1; } }
    }

    class DlItem
    {
        public string Url, Path, Sha1; public long Size;
        public DlItem(string url, string path, long size, string sha1)
        {
            Net.RequireHttps(url);SafePaths.RequireRoot(path);
            // Metadata without size uses -1. Unknown size is bounded during streaming, not rejected.
            if(size < -1||size>2147483648L)throw new IOException("Недопустимый размер загрузки: "+size);
            if(!string.IsNullOrEmpty(sha1)&&!System.Text.RegularExpressions.Regex.IsMatch(sha1,"^[0-9a-fA-F]{40}$"))throw new IOException("Недопустимая контрольная сумма.");
            Url = url; Path = System.IO.Path.GetFullPath(path); Size = size; Sha1 = string.IsNullOrEmpty(sha1) ? null : sha1.ToLowerInvariant();
        }
    }

    static class Net
    {
        sealed class TimedClient : WebClient
        {
            protected override WebRequest GetWebRequest(Uri address)
            {
                RequireHttps(address.AbsoluteUri);var req = base.GetWebRequest(address); req.Timeout = 45000;
                var http = req as HttpWebRequest; if (http != null){http.ReadWriteTimeout = 45000;http.MaximumAutomaticRedirections=5;}
                return req;
            }
            protected override WebResponse GetWebResponse(WebRequest request){var response=base.GetWebResponse(request);try{RequireHttps(response.ResponseUri.AbsoluteUri);return response;}catch{response.Dispose();throw;}}
        }
        internal static void RequireHttps(string address){Uri uri;if(!Uri.TryCreate(address,UriKind.Absolute,out uri)||uri.Scheme!=Uri.UriSchemeHttps||uri.IsLoopback||!string.IsNullOrEmpty(uri.UserInfo)||uri.HostNameType==UriHostNameType.IPv4||uri.HostNameType==UriHostNameType.IPv6)throw new IOException("Загрузки требуют HTTPS-адрес с именем сервера.");}
        static WebClient Client()
        {
            var wc = new TimedClient();
            wc.Encoding = Encoding.UTF8;
            wc.Headers[HttpRequestHeader.UserAgent] = "MontanaLauncher/" + Cfg.LauncherVersion;
            return wc;
        }

        public static string GetString(string url)
        {
            Exception last = null;
            for (int i = 0; i < 3; i++)
            {
                try { RequireHttps(url);using (var wc=Client())using(var response=wc.OpenRead(url))return SafePaths.ReadText(response,32*1024*1024); }
                catch (Exception e) { last = e; Thread.Sleep(700 * (i + 1)); }
            }
            throw new Exception("нет ответа от " + new Uri(url).Host + " (" + last.Message + ")");
        }

        public static string Sha1(string path)
        {
            using (var s = File.OpenRead(path))
            using (var h = SHA1.Create())
                return BitConverter.ToString(h.ComputeHash(s)).Replace("-", "").ToLowerInvariant();
        }

        public static bool Exists(DlItem it)
        {
            if (!File.Exists(it.Path)) return false;
            return it.Size <= 0 || new FileInfo(it.Path).Length == it.Size;
        }

        public static bool Valid(DlItem it)
        {
            if (!Exists(it)) return false;
            return it.Sha1 == null || Sha1(it.Path) == it.Sha1;
        }

        public static void Download(DlItem it)
        {
            Directory.CreateDirectory(System.IO.Path.GetDirectoryName(it.Path));
            SafePaths.RequireRoot(it.Path);RequireHttps(it.Url);
            string tmp = it.Path + "."+Guid.NewGuid().ToString("N")+".part";
            Exception last = null;
            for (int i = 0; i < 4; i++)
            {
                try
                {
                    using(var wc=Client())using(var input=wc.OpenRead(it.Url))using(var output=new FileStream(tmp,FileMode.CreateNew,FileAccess.Write,FileShare.None)){
                        long limit=it.Size>0?it.Size:1073741824L,total=0;byte[] buffer=new byte[65536];int count;
                        while((count=input.Read(buffer,0,buffer.Length))>0){total+=count;if(total>limit)throw new IOException("Файл превышает ожидаемый размер.");output.Write(buffer,0,count);}output.Flush(true);
                    }
                    if (it.Size > 0 && new FileInfo(tmp).Length != it.Size) throw new Exception("Неполный файл при скачивании");
                    if (it.Sha1 != null && Sha1(tmp) != it.Sha1) throw new Exception("файл повреждён при скачивании");
                    if(File.Exists(it.Path))File.Replace(tmp,it.Path,null);else File.Move(tmp,it.Path);
                    return;
                }
                catch (Exception e)
                {
                    last = e;
                    try { if (File.Exists(tmp)) File.Delete(tmp); } catch { }
                    Thread.Sleep(600 * (i + 1));
                }
            }
            throw new Exception(System.IO.Path.GetFileName(it.Path) + ": " + last.Message);
        }
    }

    static class Rules
    {
        public static bool Allow(object[] rules)
        {
            if (rules == null || rules.Length == 0) return true;
            bool allow = false;
            foreach (var r in rules)
            {
                bool match = true;
                if (J.O(r, "features") != null) match = false; // демо, своё разрешение, quick play - не используем
                var os = J.O(r, "os");
                if (os != null)
                {
                    string n = J.S(os, "name");
                    if (n != null && n != "windows") match = false;
                    string a = J.S(os, "arch");
                    if (a == "x86" && Environment.Is64BitOperatingSystem) match = false;
                    if (a == "arm64" && !SysInfo.IsArm()) match = false;
                }
                if (match) allow = J.S(r, "action") == "allow";
            }
            return allow;
        }
    }
}
