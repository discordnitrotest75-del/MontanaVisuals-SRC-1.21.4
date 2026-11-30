using System;
using System.Diagnostics;
using System.IO;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Web.Script.Serialization;
using System.Collections.Generic;

namespace MontanaLauncher
{
    static class AuthBridge
    {
        public const string Provider = "cmllib-v3";
        static readonly byte[] Entropy = Encoding.UTF8.GetBytes("Montana.Auth.IPC.v1");
        public static string HelperPath { get { return Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "auth", "Montana.Auth.exe"); } }
        public static bool Available { get { return File.Exists(HelperPath); } }

        internal static string ErrorMessage(string code)
        {
            if (code == "webview") return "Не удалось открыть окно Microsoft. Установи или восстанови Microsoft Edge WebView2 Runtime и повтори вход.";
            if (code == "cancelled") return "Вход отменён или время ожидания истекло. Нажми «Попробовать снова».";
            if (code == "busy") return "Вход уже выполняется в другом окне Montana. Заверши его и попробуй снова.";
            if (code == "cache") return "Не удалось расшифровать сохранённые аккаунты Windows. Не удаляй файл вслепую: сохрани резервную копию microsoft-accounts.dat из %APPDATA%\\.montana и выполни повторный вход после переноса файла.";
            if (code == "network") return "Нет связи с Microsoft/Xbox/Minecraft. Проверь интернет, дату и время Windows, затем повтори вход.";
            if (code == "reauth") return "Сохранённая сессия не найдена. Войди через Microsoft заново.";
            return "Microsoft/Xbox/Minecraft не подтвердили вход. Проверь профиль Xbox, наличие Minecraft: Java Edition и повтори вход. Если проблема повторяется, нужны проверка на Windows и диагностика провайдера; офлайн-вход не подставляется.";
        }

        static Dictionary<string, object> Call(string op, string uuid, Func<bool> cancelled)
        {
            if (!Available) throw new AuthException("Не найден модуль входа auth/Montana.Auth.exe. Распакуй всю папку OUT, а не только EXE, или повтори сборку.");
            var info = new ProcessStartInfo(HelperPath);
            info.UseShellExecute = false; info.CreateNoWindow = true;
            info.WorkingDirectory = Path.GetDirectoryName(HelperPath);
            info.RedirectStandardInput = true; info.RedirectStandardOutput = true; info.RedirectStandardError = true;
            info.StandardOutputEncoding = Encoding.UTF8; info.StandardErrorEncoding = Encoding.UTF8;
            using (var process = new Process { StartInfo = info })
            {
                process.ErrorDataReceived += (s, e) => { }; // Never write sensitive upstream errors to logs.
                try { process.Start(); } catch { throw new AuthException("Windows не запустила модуль входа. Проверь распаковку OUT, блокировку антивирусом и совместимость Windows."); }
                process.BeginErrorReadLine();
                try
                {
                    var request = new Dictionary<string, object>(); request["op"] = op; request["uuid"] = uuid ?? "";
                    process.StandardInput.WriteLine(new JavaScriptSerializer().Serialize(request));
                    process.StandardInput.Close();
                    var read = process.StandardOutput.ReadToEndAsync();
                    var watch = Stopwatch.StartNew();
                    while (!process.WaitForExit(100))
                    {
                        if (cancelled()) return null;
                        if (watch.Elapsed.TotalSeconds > (op == "forget" ? 20 : 330))
                            throw new AuthException("Время ожидания входа истекло. Повтори попытку.");
                    }
                    if (cancelled()) return null;
                    if (!read.Wait(5000)) throw new AuthException("Модуль входа не завершил ответ. Повтори вход.");
                    string wire = read.Result.Trim();
                    if (wire.Length == 0 || wire.Length > 1048576)
                        throw new AuthException("Модуль входа не вернул корректный ответ. Повтори сборку и проверь WebView2 Runtime.");
                    Dictionary<string, object> response;
                    try
                    {
                        byte[] clear = ProtectedData.Unprotect(Convert.FromBase64String(wire), Entropy, DataProtectionScope.CurrentUser);
                        try { response = J.Parse(Encoding.UTF8.GetString(clear)); }
                        finally { Array.Clear(clear, 0, clear.Length); }
                    }
                    catch { throw new AuthException("Не удалось проверить защищённый ответ модуля входа."); }
                    object ok;
                    if (response == null || !response.TryGetValue("ok", out ok) || !(ok is bool) || !(bool)ok)
                        throw new AuthException(ErrorMessage(response == null ? "" : J.S(response, "error")));
                    if (process.ExitCode != 0) throw new AuthException("Модуль входа завершился с ошибкой.");
                    return response;
                }
                finally
                {
                    try { if (!process.HasExited) { process.Kill(); process.WaitForExit(5000); } } catch { }
                }
            }
        }

        public static Account Login(Func<bool> cancelled, Action<string> progress)
        {
            if (progress != null) progress("Ожидаем вход в окне Microsoft…");
            var d = Call("login", "", cancelled);
            return d == null ? null : ToAccount(d);
        }
        public static Account Refresh(Account old)
        {
            var d = Call("refresh", old.Uuid, () => false);
            var updated = ToAccount(d);
            if (!string.Equals(old.Uuid, updated.Uuid, StringComparison.OrdinalIgnoreCase))
                throw new AuthException("Профиль изменился. Выполни повторный вход Microsoft.");
            return updated;
        }
        public static void Forget(Account a)
        {
            if (a.IsMs && a.ClientId == Provider) Call("forget", a.Uuid, () => false);
        }
        internal static Account ToAccount(Dictionary<string, object> d)
        {
            var a = new Account(); a.Type = "msa"; a.ClientId = Provider;
            a.Name = J.S(d, "name") ?? ""; a.Uuid = J.S(d, "uuid") ?? ""; a.Token = J.S(d, "token") ?? "";
            a.Xuid = J.S(d, "xuid") ?? "0"; a.Refresh = "";
            long expiry = J.L(d, "expires");
            a.Expires = expiry > MsAuth.Now() && expiry <= MsAuth.Now() + 86400 ? expiry : 0;
            if (!System.Text.RegularExpressions.Regex.IsMatch(a.Name, "^[A-Za-z0-9_]{1,16}$") ||
                !System.Text.RegularExpressions.Regex.IsMatch(a.Uuid, "^[0-9a-fA-F]{32}$") || a.Token.Length < 10)
                throw new AuthException("Модуль входа вернул неполный профиль Minecraft.");
            return a;
        }
    }
}
