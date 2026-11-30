// Montana Launcher - аккаунты: вход через Microsoft (лицензия) и вход по нику (без лицензии).
using System;
using System.Collections.Generic;
using System.Drawing;
using System.IO;
using System.Net;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Web.Script.Serialization;

namespace MontanaLauncher
{
    class Account
    {
        public string Type = "offline";   // offline | msa
        public string Name = "";
        public string Uuid = "";
        public string Token = "0";
        public string Refresh = "";
        public string Xuid = "0";
        public string ClientId = "";
        public long Expires;
        public bool IsMs { get { return Type == "msa"; } }
        public string Id { get { return Type + ":" + (IsMs ? Uuid : Name.ToLowerInvariant()); } }
        public string Kind { get { return IsMs ? "Microsoft · лицензия" : "Без лицензии"; } }
    }

    static class Accounts
    {
        public static readonly List<Account> All = new List<Account>();
        public static int Selected = -1;
        static readonly byte[] Entropy = Encoding.UTF8.GetBytes("MontanaLauncher.accounts.v1");
        static string FilePath { get { return Path.Combine(Cfg.Root, "accounts.dat"); } }
        public static Account Current { get { return Selected >= 0 && Selected < All.Count ? All[Selected] : null; } }

        public static void Load(Settings s)
        {
            All.Clear(); Selected = -1;
            try
            {
                if (File.Exists(FilePath))
                {
                    byte[] raw = ProtectedData.Unprotect(File.ReadAllBytes(FilePath), Entropy, DataProtectionScope.CurrentUser);
                    var d = J.Parse(Encoding.UTF8.GetString(raw));
                    var arr = J.A(d, "accounts");
                    if (arr != null)
                        foreach (var o in arr)
                        {
                            var a = new Account();
                            a.Type = J.S(o, "type") ?? "offline";
                            a.Name = J.S(o, "name") ?? "";
                            a.Uuid = J.S(o, "uuid") ?? "";
                            a.Token = J.S(o, "token") ?? "0";
                            a.Refresh = J.S(o, "refresh") ?? "";
                            a.Xuid = J.S(o, "xuid") ?? "0";
                            a.Expires = J.L(o, "expires");
                            a.ClientId = J.S(o, "client_id") ?? "";
                            if (a.Name.Length > 0) All.Add(a);
                        }
                    Selected = (int)J.L(d, "selected");
                }
            }
            catch { }
            // перенос ника из старой версии лаунчера
            if (All.Count == 0 && s != null && !string.IsNullOrEmpty(s.Nick)) { All.Add(Offline(s.Nick)); Selected = 0; }
            if (Selected >= All.Count) Selected = All.Count - 1;
            if (Selected < 0 && All.Count > 0) Selected = 0;
        }

        public static void Save()
        {
            try
            {
                Directory.CreateDirectory(Cfg.Root);
                var list = new List<object>();
                foreach (var a in All)
                {
                    var d = new Dictionary<string, object>();
                    d["type"] = a.Type; d["name"] = a.Name; d["uuid"] = a.Uuid; d["token"] = a.Token;
                    d["refresh"] = a.Refresh; d["xuid"] = a.Xuid; d["expires"] = a.Expires; d["client_id"] = a.ClientId;
                    list.Add(d);
                }
                var root = new Dictionary<string, object>();
                root["selected"] = Selected;
                root["accounts"] = list;
                string json = new JavaScriptSerializer().Serialize(root);
                string tmp = FilePath + ".tmp";
                File.WriteAllBytes(tmp, ProtectedData.Protect(Encoding.UTF8.GetBytes(json), Entropy, DataProtectionScope.CurrentUser));
                if (File.Exists(FilePath)) File.Replace(tmp, FilePath, null); else File.Move(tmp, FilePath);
            }
            catch { }
        }

        public static void AddOrUpdate(Account a)
        {
            int i = All.FindIndex(x => x.Id == a.Id);
            if (i >= 0) All[i] = a; else { All.Add(a); i = All.Count - 1; }
            Selected = i;
            Save();
        }

        public static void Remove(Account a)
        {
            int i = All.IndexOf(a);
            if (i < 0) return;
            AuthBridge.Forget(a);
            All.RemoveAt(i);
            if (Selected > i) Selected--;
            if (Selected >= All.Count) Selected = All.Count - 1;
            Save();
        }

        public static Account Offline(string nick)
        {
            var a = new Account();
            a.Type = "offline"; a.Name = nick; a.Uuid = Engine.OfflineUuid(nick);
            return a;
        }
    }

    class AuthException : Exception { public AuthException(string m) : base(m) { } }

    class DeviceCode
    {
        public string UserCode, Device, Url, Message;
        public int Interval, ExpiresIn;
    }

    // Официальный путь Microsoft: Device Code -> Xbox Live -> XSTS -> Minecraft Services.
    static class MsAuth
    {
        const string Scope = "XboxLive.signin offline_access";
        const string Base = "https://login.microsoftonline.com/consumers/oauth2/v2.0/";

        public static bool Configured { get { return AuthBridge.Available || AuthSettings.Valid(Cfg.MsClientId); } }
        public static long Now() { return (long)(DateTime.UtcNow - new DateTime(1970, 1, 1, 0, 0, 0, DateTimeKind.Utc)).TotalSeconds; }

        static string Form(params string[] kv)
        {
            var sb = new StringBuilder();
            for (int i = 0; i + 1 < kv.Length; i += 2)
            {
                if (sb.Length > 0) sb.Append('&');
                sb.Append(Uri.EscapeDataString(kv[i])).Append('=').Append(Uri.EscapeDataString(kv[i + 1] ?? ""));
            }
            return sb.ToString();
        }

        static int Http(string method, string url, string body, string contentType, string bearer, out string resp)
        {
            var req = (HttpWebRequest)WebRequest.Create(url);
            req.Method = method;
            req.Accept = "application/json";
            req.UserAgent = "MontanaLauncher/" + Cfg.LauncherVersion;
            req.Timeout = 30000; req.ReadWriteTimeout = 30000;
            req.AllowAutoRedirect = false;
            if (bearer != null) req.Headers["Authorization"] = "Bearer " + bearer;
            if (body != null)
            {
                byte[] b = Encoding.UTF8.GetBytes(body);
                req.ContentType = contentType;
                req.ContentLength = b.Length;
                using (var s = req.GetRequestStream()) s.Write(b, 0, b.Length);
            }
            HttpWebResponse r;
            try { r = (HttpWebResponse)req.GetResponse(); }
            catch (WebException we)
            {
                r = we.Response as HttpWebResponse;
                if (r == null) throw new AuthException("Нет связи с серверами входа: " + we.Message);
            }
            using (r)
            using (var sr = new StreamReader(r.GetResponseStream(), Encoding.UTF8))
            {
                resp = sr.ReadToEnd();
                return (int)r.StatusCode;
            }
        }

        static Dictionary<string, object> SafeParse(string s)
        {
            try { var d = J.Parse(s); if (d != null) return d; } catch { }
            return new Dictionary<string, object>();
        }
        static Dictionary<string, object> PostForm(string url, string form, out int code)
        {
            string s; code = Http("POST", url, form, "application/x-www-form-urlencoded", null, out s); return SafeParse(s);
        }
        static Dictionary<string, object> PostJson(string url, object obj, out int code)
        {
            string s; code = Http("POST", url, new JavaScriptSerializer().Serialize(obj), "application/json", null, out s); return SafeParse(s);
        }
        static string Claim(Dictionary<string, object> d, string k)
        {
            var xui = J.A(J.O(d, "DisplayClaims"), "xui");
            if (xui == null || xui.Length == 0) return null;
            return J.S(xui[0], k);
        }

        static string B64Url(byte[] b) { return Convert.ToBase64String(b).TrimEnd('=').Replace('+', '-').Replace('/', '_'); }
        static byte[] Rnd(int n) { var b = new byte[n]; using (var r = RandomNumberGenerator.Create()) r.GetBytes(b); return b; }

        static Dictionary<string, string> Query(string path)
        {
            var d = new Dictionary<string, string>();
            int i = path.IndexOf('?');
            if (i < 0) return d;
            foreach (var part in path.Substring(i + 1).Split('&'))
            {
                int e = part.IndexOf('=');
                if (e <= 0) continue;
                d[part.Substring(0, e)] = Uri.UnescapeDataString(part.Substring(e + 1).Replace('+', ' '));
            }
            return d;
        }

        internal static string ReadRequest(Stream stream)
        {
            var sb = new StringBuilder(); int value;
            while (sb.Length < 16384 && (value = stream.ReadByte()) >= 0)
            {
                sb.Append((char)value);
                if (sb.Length >= 4 && sb.ToString(sb.Length - 4, 4) == "\r\n\r\n")
                    return sb.ToString().Split(new[] { "\r\n" }, StringSplitOptions.None)[0];
            }
            throw new IOException("Неполный или слишком длинный ответ браузера");
        }

        internal static string OAuthError(string error, string description)
        {
            if (error == "access_denied") return "Вход отменён в браузере. Можно попробовать снова.";
            if (error == "invalid_client" || (description ?? "").Contains("AADSTS700016"))
                return "Microsoft не распознал Client ID приложения Montana. Проверь ms-client-id.txt рядом с лаунчером.";
            if ((description ?? "").Contains("AADSTS50011"))
                return "Для этого приложения не совпадает адрес возврата. В регистрации приложения нужен http://localhost для настольного клиента.";
            if (error == "invalid_grant") return "Код или сессия Microsoft истекли. Повтори вход через браузер.";
            return "Microsoft отклонил вход: " + (error ?? "неизвестная ошибка") + ". Повтори вход; если ошибка остаётся, проверь регистрацию приложения.";
        }

        static void Reply(Stream ns, bool ok, string text)
        {
            string html = "<!doctype html><html><head><meta charset='utf-8'><title>Montana</title><style>" +
                "body{margin:0;height:100vh;display:flex;align-items:center;justify-content:center;background:#0e1014;font-family:Segoe UI,sans-serif;color:#dde1e7}" +
                ".c{background:#15181e;border:1px solid #232833;border-radius:18px;padding:42px 56px;text-align:center;box-shadow:0 20px 60px #0008}" +
                ".l{font-size:13px;letter-spacing:4px;color:#2e8bff;font-weight:700}" +
                "h1{margin:14px 0 8px;font-size:26px}p{margin:0;color:#8a92a0}" +
                ".b{height:3px;margin-top:26px;border-radius:2px;background:linear-gradient(90deg,#2e8bff,#22d3ee)}</style></head><body><div class='c'>" +
                "<div class='l'>MONTANA</div><h1>" + (ok ? "Вход выполнен ✓" : "Вход не выполнен") + "</h1><p>" + System.Net.WebUtility.HtmlEncode(text) + "</p><div class='b'></div></div>" +
                "<script>setTimeout(function(){window.close()},2500)</script></body></html>";
            byte[] body = Encoding.UTF8.GetBytes(html);
            byte[] head = Encoding.ASCII.GetBytes("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " + body.Length + "\r\nConnection: close\r\n\r\n");
            try { ns.Write(head, 0, head.Length); ns.Write(body, 0, body.Length); ns.Flush(); } catch { }
        }

        // Вход через браузер (OAuth 2.0 + PKCE). Открываем страницу Microsoft, игрок входит,
        // Microsoft возвращает его на http://localhost:<порт>/ — лаунчер ловит код и сам всё подтверждает.
        // В Azure нужен Redirect URI "http://localhost" (платформа «Мобильные и настольные приложения»).
        public static Account LoginBrowser(Func<bool> cancelled, Action<string> progress)
        {
            if (AuthBridge.Available) return AuthBridge.Login(cancelled, progress);
            if (!Configured) throw new AuthException("Вход через Microsoft не включён в этой сборке: нужен Client ID (файл ms-client-id.txt рядом со сборщиком).");
            var l = new System.Net.Sockets.TcpListener(IPAddress.Loopback, 0);
            l.Start();
            try
            {
                int port = ((IPEndPoint)l.LocalEndpoint).Port;
                string redirect = "http://localhost:" + port + "/";
                string verifier = B64Url(Rnd(32));
                string challenge;
                using (var sha = SHA256.Create()) challenge = B64Url(sha.ComputeHash(Encoding.ASCII.GetBytes(verifier)));
                string state = B64Url(Rnd(12));
                string url = Base + "authorize?" + Form("client_id", Cfg.MsClientId, "response_type", "code", "redirect_uri", redirect,
                    "response_mode", "query", "scope", Scope, "code_challenge", challenge, "code_challenge_method", "S256",
                    "state", state, "prompt", "select_account");
                if (progress != null) progress("Ожидаем вход в браузере…");
                try { System.Diagnostics.Process.Start(url); }
                catch { throw new AuthException("Не удалось открыть браузер."); }

                DateTime end = DateTime.UtcNow.AddMinutes(5);
                while (DateTime.UtcNow < end)
                {
                    if (cancelled()) return null;
                    if (!l.Pending()) { Thread.Sleep(100); continue; }
                    using (var c = l.AcceptTcpClient())
                    {
                        c.ReceiveTimeout = 3000; c.SendTimeout = 5000;
                        var ns = c.GetStream();
                        string first;
                        try { first = ReadRequest(ns); } catch (IOException) { continue; }
                        string[] parts = first.Split(' ');
                        if (parts.Length != 3 || parts[0] != "GET" || !parts[1].StartsWith("/?"))
                        { Reply(ns, false, "Ожидаем ответ Microsoft. Вернись в лаунчер."); continue; }
                        Dictionary<string, string> q;
                        try { q = Query(parts[1]); } catch (UriFormatException) { continue; }
                        string code, err, st, desc;
                        q.TryGetValue("code", out code); q.TryGetValue("error", out err);
                        q.TryGetValue("state", out st); q.TryGetValue("error_description", out desc);
                        // Неправильный state не завершает текущий вход.
                        if (st != state || (code == null && err == null))
                        { Reply(ns, false, "Это не ответ на текущий запрос входа."); continue; }
                        if (!string.IsNullOrEmpty(err))
                        {
                            Reply(ns, false, "Вход отменён или отклонён Microsoft. Вернись в лаунчер.");
                            throw new AuthException(OAuthError(err, desc));
                        }
                        if (cancelled()) { Reply(ns, false, "Вход отменён в лаунчере."); return null; }
                        if (progress != null) progress("Microsoft подтвердил вход. Получаем сессию…");
                        int hc;
                        var d = PostForm(Base + "token", Form("client_id", Cfg.MsClientId, "grant_type", "authorization_code", "code", code,
                            "redirect_uri", redirect, "code_verifier", verifier, "scope", Scope), out hc);
                        if (hc != 200)
                        {
                            Reply(ns, false, "Ошибка Microsoft. Вернись в лаунчер.");
                            throw new AuthException(OAuthError(J.S(d, "error"), J.S(d, "error_description")));
                        }
                        Account acc;
                        try { acc = Finish(J.S(d, "access_token"), J.S(d, "refresh_token"), progress); }
                        catch (AuthException ex) { Reply(ns, false, ex.Message); throw; }
                        if (cancelled()) { Reply(ns, false, "Вход отменён в лаунчере."); return null; }
                        Reply(ns, true, "Аккаунт " + acc.Name + " добавлен. Можно вернуться в Montana Launcher.");
                        return acc;
                    }
                }
                throw new AuthException("Время на вход вышло (5 минут). Попробуй ещё раз.");
            }
            finally { try { l.Stop(); } catch { } }
        }

        public static DeviceCode Start()
        {
            if (!Configured) throw new AuthException("Вход через Microsoft не включён в этой сборке: нужен Client ID (файл ms-client-id.txt рядом со сборщиком).");
            int code;
            var d = PostForm(Base + "devicecode", Form("client_id", Cfg.MsClientId, "scope", Scope), out code);
            if (code != 200) throw new AuthException("Microsoft: " + (J.S(d, "error_description") ?? ("ошибка " + code)));
            var dc = new DeviceCode();
            dc.UserCode = J.S(d, "user_code");
            dc.Device = J.S(d, "device_code");
            dc.Url = J.S(d, "verification_uri") ?? "https://www.microsoft.com/link";
            dc.Message = J.S(d, "message");
            dc.Interval = (int)Math.Max(2, J.L(d, "interval"));
            dc.ExpiresIn = (int)Math.Max(60, J.L(d, "expires_in"));
            return dc;
        }

        // Ждёт, пока игрок подтвердит код в браузере. Возвращает null, если отменено.
        public static Account Wait(DeviceCode dc, Func<bool> cancelled)
        {
            DateTime end = DateTime.UtcNow.AddSeconds(dc.ExpiresIn);
            int interval = dc.Interval;
            while (DateTime.UtcNow < end)
            {
                for (int i = 0; i < interval * 10; i++) { if (cancelled()) return null; Thread.Sleep(100); }
                int code;
                var d = PostForm(Base + "token", Form("grant_type", "urn:ietf:params:oauth:grant-type:device_code", "client_id", Cfg.MsClientId, "device_code", dc.Device), out code);
                if (code == 200) return Finish(J.S(d, "access_token"), J.S(d, "refresh_token"), null);
                string err = J.S(d, "error");
                if (err == "authorization_pending") continue;
                if (err == "slow_down") { interval += 5; continue; }
                if (err == "authorization_declined") throw new AuthException("Вход отменён в браузере.");
                if (err == "expired_token") break;
                throw new AuthException("Microsoft: " + (J.S(d, "error_description") ?? err ?? ("ошибка " + code)));
            }
            throw new AuthException("Код истёк. Нажми «Войти через Microsoft» ещё раз.");
        }

        // Возвращает аккаунт с рабочим токеном (обновляет, если истёк).
        public static Account Ensure(Account a)
        {
            if (a == null || !a.IsMs) return a;
            if (a.ClientId == AuthBridge.Provider)
            {
                if (a.Expires > Now() + 120 && !string.IsNullOrEmpty(a.Token) && a.Token.Length > 10) return a;
                return AuthBridge.Refresh(a);
            }
            if (a.Expires - 600 > Now()) return a;
            if (string.IsNullOrEmpty(a.Refresh)) throw new AuthException("Сессия Microsoft истекла — войди в аккаунт заново.");
            int code;
            string clientId = AuthSettings.Valid(a.ClientId) ? a.ClientId : Cfg.MsClientId;
            if (!AuthSettings.Valid(clientId)) throw new AuthException("Не найден Client ID приложения, которым выполнен вход. Войди заново через Microsoft.");
            var d = PostForm(Base + "token", Form("grant_type", "refresh_token", "client_id", clientId, "refresh_token", a.Refresh, "scope", Scope), out code);
            if (code != 200) throw new AuthException("Сессия Microsoft истекла — войди в аккаунт заново (Аккаунты → Microsoft).");
            var updated = Finish(J.S(d, "access_token"), J.S(d, "refresh_token") ?? a.Refresh, null);
            updated.ClientId = clientId; return updated;
        }

        static Account Finish(string msToken, string refresh, Action<string> progress)
        {
            if (string.IsNullOrEmpty(msToken)) throw new AuthException("Microsoft не вернул токен входа. Повтори вход.");
            if (progress != null) progress("Подключаем профиль Xbox Live…");
            int code;
            var p1 = new Dictionary<string, object>();
            p1["AuthMethod"] = "RPS"; p1["SiteName"] = "user.auth.xboxlive.com"; p1["RpsTicket"] = "d=" + msToken;
            var b1 = new Dictionary<string, object>();
            b1["Properties"] = p1; b1["RelyingParty"] = "http://auth.xboxlive.com"; b1["TokenType"] = "JWT";
            var xbl = PostJson("https://user.auth.xboxlive.com/user/authenticate", b1, out code);
            if (code != 200) throw new AuthException("Xbox Live: не удалось войти (ошибка " + code + ")");
            string xblToken = J.S(xbl, "Token");
            if (string.IsNullOrEmpty(xblToken)) throw new AuthException("Xbox Live вернул неполный ответ.");
            string uhs = Claim(xbl, "uhs");

            var p2 = new Dictionary<string, object>();
            p2["SandboxId"] = "RETAIL"; p2["UserTokens"] = new object[] { xblToken };
            var b2 = new Dictionary<string, object>();
            b2["Properties"] = p2; b2["RelyingParty"] = "rp://api.minecraftservices.com/"; b2["TokenType"] = "JWT";
            var xsts = PostJson("https://xsts.auth.xboxlive.com/xsts/authorize", b2, out code);
            if (code != 200)
            {
                long x = J.L(xsts, "XErr");
                if (x == 2148916233L) throw new AuthException("У этого аккаунта Microsoft нет профиля Xbox. Зайди на xbox.com, создай профиль и попробуй снова.");
                if (x == 2148916235L) throw new AuthException("Xbox Live недоступен в стране аккаунта.");
                if (x == 2148916236L || x == 2148916237L) throw new AuthException("Нужно подтвердить возраст на xbox.com.");
                if (x == 2148916238L) throw new AuthException("Детский аккаунт: его нужно добавить в семью на account.microsoft.com.");
                throw new AuthException("Xbox: ошибка " + code + (x > 0 ? " / " + x : ""));
            }
            string xstsToken = J.S(xsts, "Token");
            string uhs2 = Claim(xsts, "uhs") ?? uhs;
            string xid = Claim(xsts, "xid") ?? "0";

            if (string.IsNullOrEmpty(xstsToken) || string.IsNullOrEmpty(uhs2)) throw new AuthException("Xbox не подтвердил сессию.");
            if (progress != null) progress("Получаем доступ к Minecraft: Java Edition…");
            var b3 = new Dictionary<string, object>();
            b3["identityToken"] = "XBL3.0 x=" + uhs2 + ";" + xstsToken;
            var mc = PostJson("https://api.minecraftservices.com/authentication/login_with_xbox", b3, out code);
            if (code == 403) throw new AuthException("Minecraft API отклонил запрос (403). Проверь доступ приложения с текущим Client ID; это не ошибка пароля. Автоматический переход в офлайн отключён.");
            if (code != 200) throw new AuthException("Minecraft: вход не удался (ошибка " + code + ")");
            string mcToken = J.S(mc, "access_token");
            if (string.IsNullOrEmpty(mcToken)) throw new AuthException("Minecraft не вернул токен игры.");
            long exp = J.L(mc, "expires_in"); if (exp <= 0) exp = 3600;
            if (progress != null) progress("Проверяем игровой профиль…");

            string body;
            code = Http("GET", "https://api.minecraftservices.com/minecraft/profile", null, null, mcToken, out body);
            if (code == 404) throw new AuthException("У аккаунта нет доступного профиля Minecraft: Java Edition. Проверь покупку или Game Pass и создание профиля на minecraft.net.");
            if (code != 200) throw new AuthException("Minecraft: не удалось получить профиль (ошибка " + code + ")");
            var prof = SafeParse(body);
            var a = new Account();
            a.Type = "msa";
            a.Name = J.S(prof, "name") ?? "";
            a.Uuid = J.S(prof, "id") ?? "";
            if (a.Name.Length == 0 || !System.Text.RegularExpressions.Regex.IsMatch(a.Uuid, "^[0-9a-fA-F]{32}$")) throw new AuthException("Minecraft вернул неполный профиль.");
            a.ClientId = Cfg.MsClientId;
            a.Token = mcToken;
            a.Refresh = refresh ?? "";
            a.Xuid = xid;
            a.Expires = Now() + exp;
            return a;
        }
    }

    // Головы скинов для аватарок (кэш на диске 3 дня).
    static class Heads
    {
        static readonly Dictionary<string, Image> mem = new Dictionary<string, Image>();
        static readonly HashSet<string> pending = new HashSet<string>();
        public static SynchronizationContext Ui;
        public static event Action Updated;

        static string Key(Account a) { return a.IsMs && a.Uuid.Length > 0 ? a.Uuid : a.Name; }

        public static Image Get(Account a)
        {
            if (a == null) return null;
            string k = Key(a);
            Image img;
            lock (mem) { if (mem.TryGetValue(k, out img)) return img; if (pending.Contains(k)) return null; pending.Add(k); }
            ThreadPool.QueueUserWorkItem(_ => Fetch(k));
            return null;
        }

        static void Fetch(string k)
        {
            Image img = null;
            try
            {
                string dir = Path.Combine(Cfg.Cache, "heads");
                Directory.CreateDirectory(dir);
                string f = Path.Combine(dir, k + ".png");
                if (!File.Exists(f) || (DateTime.Now - File.GetLastWriteTime(f)).TotalDays > 3)
                {
                    using (var wc = new WebClient())
                    {
                        wc.Headers["User-Agent"] = "MontanaLauncher/" + Cfg.LauncherVersion;
                        byte[] data = wc.DownloadData("https://mc-heads.net/avatar/" + Uri.EscapeDataString(k) + "/64");
                        File.WriteAllBytes(f, data);
                    }
                }
                using (var ms = new MemoryStream(File.ReadAllBytes(f)))
                using (var tmp = Image.FromStream(ms))
                    img = new Bitmap(tmp);
            }
            catch { }
            lock (mem) { pending.Remove(k); if (img != null) mem[k] = img; }
            if (img != null && Ui != null) Ui.Post(_ => { var h = Updated; if (h != null) h(); }, null);
        }
    }
}
