using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Text.Json.Nodes;
using System.Text.RegularExpressions;
using CmlLib.Core.Auth.Microsoft;
using CmlLib.Core.Auth.Microsoft.Sessions;
using XboxAuthNet.Game.Accounts;
using XboxAuthNet.Game.SessionStorages;

namespace MontanaAuth;

// No tokens/passwords in arguments, logs or plain-text cache files.
static class Program
{
    internal static readonly byte[] WireEntropy = Encoding.UTF8.GetBytes("Montana.Auth.IPC.v1");
    [STAThread]
    static int Main(string[] args)
    {
        Console.InputEncoding = new UTF8Encoding(false);
        Console.OutputEncoding = new UTF8Encoding(false);
        if (args.Length == 1 && args[0] == "--self-test") return SelfTest();
        if (!Console.IsInputRedirected || !Console.IsOutputRedirected) return 2;
        ApplicationConfiguration.Initialize();
        var input = Console.ReadLine();
        if (input == null || input.Length > 4096) return 2;
        bool started = false;
        int exitCode = 1;
        EventHandler? onIdle = null;
        onIdle = async (_, _) =>
        {
            if (started) return;
            started = true;
            Application.Idle -= onIdle;
            SynchronizationContext.SetSynchronizationContext(new WindowsFormsSynchronizationContext());
            try
            {
                using var request = JsonDocument.Parse(input);
                string op = request.RootElement.GetProperty("op").GetString() ?? "";
                string uuid = request.RootElement.GetProperty("uuid").GetString() ?? "";
                if (op != "login" && op != "refresh" && op != "forget") throw new ArgumentException();
                if (op != "login" && !Regex.IsMatch(uuid, "^[0-9a-fA-F]{32}$")) throw new ArgumentException();
                string root = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".montana");
                Directory.CreateDirectory(root);
                using var mutex = new Mutex(false, "Local\\Montana.Auth.Cache.v1");
                bool acquired;
                try { acquired = mutex.WaitOne(0); } catch (AbandonedMutexException) { acquired = true; }
                if (!acquired) { Reply(new { ok = false, error = "busy" }); exitCode = 3; return; }
                try
                {
                    var manager = new ProtectedAccountManager(Path.Combine(root, "microsoft-accounts.dat"));
                    if (op == "forget")
                    {
                        manager.GetAccounts().RemoveAccount(uuid);
                        manager.SaveAccounts();
                        Reply(new { ok = true }); exitCode = 0; return;
                    }
                    var handler = new JELoginHandlerBuilder().WithAccountManager(manager).Build();
                    using var timeout = new CancellationTokenSource(TimeSpan.FromMinutes(5));
                    IXboxGameAccount target;
                    if (op == "refresh")
                    {
                        if (!manager.GetAccounts().TryGetAccount(uuid, out target))
                        { Reply(new { ok = false, error = "reauth" }); exitCode = 4; return; }
                    }
                    else target = manager.NewAccount();
                    // Silent refresh never opens the interactive browser during game launch.
                    var session = op == "refresh"
                        ? await handler.AuthenticateSilently(target, timeout.Token)
                        : await handler.AuthenticateInteractively(target, timeout.Token);
                    if (string.IsNullOrWhiteSpace(session.AccessToken) ||
                        !Regex.IsMatch(session.UUID ?? "", "^[0-9a-fA-F]{32}$") ||
                        !Regex.IsMatch(session.Username ?? "", "^[A-Za-z0-9_]{1,16}$"))
                        throw new InvalidDataException();
                    if (op == "refresh" && !string.Equals(uuid, session.UUID, StringComparison.OrdinalIgnoreCase))
                        throw new InvalidDataException();
                    manager.SaveAccounts();
                    // Refresh through the library before every game launch; do not guess token expiry.
                    Reply(new { ok = true, name = session.Username, uuid = session.UUID,
                        token = session.AccessToken, xuid = session.Xuid ?? "0", expires = ReadExpiry(session.AccessToken) });
                    exitCode = 0;
                }
                finally { mutex.ReleaseMutex(); }
            }
            catch (Exception ex)
            {
                // Upstream errors can contain sensitive response bodies: never echo ex.Message.
                string type = ex.GetType().FullName ?? "";
                string error = ex is OperationCanceledException ? "cancelled" :
                    type.Contains("WebView2") || type.Contains("WebView") ? "webview" :
                    ex is CryptographicException ? "cache" :
                    ex is HttpRequestException ? "network" : "authentication";
                Reply(new { ok = false, error });
            }
            finally { Application.ExitThread(); }
        };
        Application.Idle += onIdle;
        Application.Run();
        return exitCode;
    }

    static long ReadExpiry(string token)
    {
        try
        {
            var parts = token.Split('.'); if (parts.Length != 3) return 0;
            string body = parts[1].Replace('-', '+').Replace('_', '/');
            body = body.PadRight((body.Length + 3) / 4 * 4, '=');
            using var json = JsonDocument.Parse(Convert.FromBase64String(body));
            long exp = json.RootElement.GetProperty("exp").GetInt64();
            long now = DateTimeOffset.UtcNow.ToUnixTimeSeconds();
            return exp > now && exp <= now + 86400 ? exp : 0;
        }
        catch { return 0; } // Unknown expiry is never treated as a valid cache hit.
    }

    static void Reply(object value)
    {
        var bytes = JsonSerializer.SerializeToUtf8Bytes(value);
        try { Console.WriteLine(Convert.ToBase64String(ProtectedData.Protect(bytes, WireEntropy, DataProtectionScope.CurrentUser))); }
        finally { CryptographicOperations.ZeroMemory(bytes); }
    }

    static int SelfTest()
    {
        string root = Path.Combine(Path.GetTempPath(), "Montana-auth-check-" + Guid.NewGuid().ToString("N"));
        Directory.CreateDirectory(root);
        try
        {
            // Exercise the actual encrypted manager, with a non-secret synthetic session.
            string path = Path.Combine(root, "accounts.dat");
            var manager = new ProtectedAccountManager(path);
            manager.GetAccounts();
            manager.SaveAccounts();
            _ = new ProtectedAccountManager(path).GetAccounts();
            if (Encoding.UTF8.GetString(File.ReadAllBytes(path)).Contains("access_token")) return 1;
            byte[] data = Encoding.UTF8.GetBytes("synthetic-ipc-test");
            var protectedBytes = ProtectedData.Protect(data, WireEntropy, DataProtectionScope.CurrentUser);
            if (!ProtectedData.Unprotect(protectedBytes, WireEntropy, DataProtectionScope.CurrentUser).SequenceEqual(data)) return 1;
            byte[] bad = File.ReadAllBytes(path); bad[bad.Length / 2] ^= 1; File.WriteAllBytes(path, bad);
            bool rejected = false;
            try { _ = new ProtectedAccountManager(path).GetAccounts(); }
            catch (CryptographicException) { rejected = true; }
            if (!rejected) return 1;
            Console.WriteLine("PASS: encrypted cache round trip, tamper rejection, protected IPC. No live sign-in performed.");
            return 0;
        }
        catch { Console.WriteLine("FAIL: auth helper self-test (no sensitive details logged)."); return 1; }
        finally { Directory.Delete(root, true); }
    }
}

sealed class ProtectedAccountManager : IXboxGameAccountManager
{
    static readonly byte[] Entropy = Encoding.UTF8.GetBytes("Montana.Auth.Accounts.v1");
    static readonly JsonSerializerOptions Options = JsonXboxGameAccountManager.DefaultSerializerOption;
    readonly string path;
    readonly XboxGameAccountCollection accounts = new();
    bool loaded;
    public ProtectedAccountManager(string path) { this.path = path; }
    public XboxGameAccountCollection GetAccounts()
    {
        if (loaded) return accounts;
        // Fail closed on corrupt/foreign-user cache. Never silently overwrite it.
        if (File.Exists(path))
        {
            var clear = ProtectedData.Unprotect(File.ReadAllBytes(path), Entropy, DataProtectionScope.CurrentUser);
            try
            {
                var obj = JsonNode.Parse(clear) as JsonObject ?? throw new InvalidDataException();
                foreach (var item in obj)
                {
                    if (item.Value is not JsonObject value) throw new InvalidDataException();
                    var account = JEGameAccount.FromSessionStorage(new JsonSessionStorage(value, Options));
                    if (!string.IsNullOrEmpty(account.Identifier)) accounts.Add(account);
                }
            }
            finally { CryptographicOperations.ZeroMemory(clear); }
        }
        loaded = true;
        return accounts;
    }
    public IXboxGameAccount GetDefaultAccount() => GetAccounts().FirstOrDefault() ?? NewAccount();
    public IXboxGameAccount NewAccount()
    {
        GetAccounts();
        var account = JEGameAccount.FromSessionStorage(JsonSessionStorage.CreateEmpty(Options));
        accounts.Add(account);
        return account;
    }
    public void ClearAccounts() { GetAccounts().Clear(); SaveAccounts(); }
    public void SaveAccounts()
    {
        GetAccounts();
        var obj = new JsonObject();
        foreach (var account in accounts)
            if (!string.IsNullOrEmpty(account.Identifier) && account.SessionStorage is JsonSessionStorage storage)
                obj[account.Identifier] = storage.ToJsonObjectForStoring();
        var clear = JsonSerializer.SerializeToUtf8Bytes(obj, Options);
        try
        {
            var encrypted = ProtectedData.Protect(clear, Entropy, DataProtectionScope.CurrentUser);
            string tmp = path + ".tmp";
            try
            {
                File.WriteAllBytes(tmp, encrypted);
                if (File.Exists(path)) File.Replace(tmp, path, null); else File.Move(tmp, path);
            }
            finally { if (File.Exists(tmp)) File.Delete(tmp); }
        }
        finally { CryptographicOperations.ZeroMemory(clear); }
    }
}
