// Montana Launcher - движок: скачивание Minecraft + Fabric + Java, установка модов и запуск.
using System;
using System.Collections.Concurrent;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Reflection;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Threading.Tasks;

namespace MontanaLauncher
{
    class Engine
    {
        public Action<string, double> Report;
        public bool ForceVerify;
        public string OutputLog;
        public volatile bool MontanaDetected;
        readonly Settings S;
        public Account Acc;
        public LaunchTrace Trace;

        public Engine(Settings s) { S = s; }
        void R(string text, double p) { if (Trace != null && p < 0) Trace.Mark(text); if (Report != null) Report(text, p); }

        static string FetchCached(string url, string cache, bool preferCache)
        {
            if (preferCache && File.Exists(cache)) return SafePaths.ReadText(cache,32*1024*1024);
            try
            {
                string s = Net.GetString(url);
                if (J.Parse(s) == null) throw new Exception("плохой ответ " + url);
                Directory.CreateDirectory(Path.GetDirectoryName(cache));
                File.WriteAllText(cache, s, new UTF8Encoding(false));
                return s;
            }
            catch
            {
                if (File.Exists(cache)) return SafePaths.ReadText(cache,32*1024*1024);
                throw;
            }
        }

        static string MavenPath(string name)
        {
            var p = name.Split(':');
            string ext = "jar";
            string last = p[p.Length - 1];
            int at = last.IndexOf('@');
            if (at >= 0) { ext = last.Substring(at + 1); p[p.Length - 1] = last.Substring(0, at); }
            string file = p[1] + "-" + p[2] + (p.Length > 3 ? "-" + p[3] : "") + "." + ext;
            return p[0].Replace('.', '/') + "/" + p[1] + "/" + p[2] + "/" + file;
        }

        static string LibKey(string name)
        {
            var p = name.Split(':');
            if (p.Length < 2) return name;
            return p[0] + ":" + p[1] + (p.Length > 3 ? ":" + p[3] : "");
        }

        static bool WrongArch(string name)
        {
            bool arm = SysInfo.IsArm();
            if (name.Contains("natives-windows-arm64")) return !arm;
            if (name.Contains("natives-windows-x86")) return Environment.Is64BitOperatingSystem;
            if (name.Contains("natives-windows") && arm) return true;
            return false;
        }

        // Если в обычной папке .minecraft уже есть такой же файл - копируем его вместо скачивания.
        static bool TryCopyFromMinecraft(DlItem it)
        {
            try
            {
                if (!it.Path.StartsWith(Cfg.Root + "\\", StringComparison.OrdinalIgnoreCase)) return false;
                string rel = it.Path.Substring(Cfg.Root.Length + 1);
                if (!(rel.StartsWith("libraries\\") || rel.StartsWith("assets\\") || rel.StartsWith("versions\\"))) return false;
                string alt = Path.Combine(Cfg.McRoot, rel);
                if (!File.Exists(alt)) return false;
                if (it.Size > 0 && new FileInfo(alt).Length != it.Size) return false;
                if (it.Sha1 != null && Net.Sha1(alt) != it.Sha1) return false;
                Directory.CreateDirectory(Path.GetDirectoryName(it.Path));
                File.Copy(alt, it.Path, true);
                return true;
            }
            catch { return false; }
        }

        void DownloadAll(List<DlItem> all, string label, bool allowCopy)
        {
            var need = new List<DlItem>();
            var unique=new Dictionary<string,DlItem>(StringComparer.OrdinalIgnoreCase);
            foreach(var it in all){DlItem previous;if(unique.TryGetValue(it.Path,out previous)){if(previous.Sha1!=it.Sha1||previous.Size!=it.Size)throw new IOException("Противоречивые метаданные для "+Path.GetFileName(it.Path));continue;}unique.Add(it.Path,it);
                bool executable=!it.Path.StartsWith(Path.GetFullPath(Cfg.Assets)+Path.DirectorySeparatorChar,StringComparison.OrdinalIgnoreCase);
                if((ForceVerify||executable)?!Net.Valid(it):!Net.Exists(it))need.Add(it);
            }
            if (need.Count == 0) { R(label + ": уже установлено", -1); return; }
            int done = 0, total = need.Count;
            var errors = new ConcurrentQueue<string>();
            R("Загружаю недостающие файлы — " + label + ": 0 / " + total, 0);
            var opt = new ParallelOptions();
            opt.MaxDegreeOfParallelism = Math.Min(8,Math.Max(2,Environment.ProcessorCount));
            Parallel.ForEach(need, opt, it =>
            {
                try { if (!(allowCopy && TryCopyFromMinecraft(it))) Net.Download(it); }
                catch (Exception e) { errors.Enqueue(e.Message); }
                int d = Interlocked.Increment(ref done);
                if (d % 7 == 0 || d == total) R(label + ": " + d + " / " + total, (double)d / total);
            });
            if (!errors.IsEmpty)
            {
                string first; errors.TryPeek(out first);
                throw new Exception("Не скачалось файлов: " + errors.Count + ". Проверь интернет и нажми «Играть» ещё раз.\n" + first);
            }
        }

        public Process Run() { return Prepare()(); }
        public Func<Process> Prepare()
        {
            ModSync.VerifyPayload();
            Directory.CreateDirectory(Cfg.GameDir);
            Directory.CreateDirectory(Cfg.Logs);

            // 1. Описание версии Minecraft
            R("Проверяю установленный Minecraft " + Cfg.McVersion + "…", -1);
            string vjPath = Path.Combine(Cfg.Versions, Cfg.McVersion, Cfg.McVersion + ".json");
            string vjText;
            if (File.Exists(vjPath) && !ForceVerify) vjText = SafePaths.ReadText(vjPath,32*1024*1024);
            else
            {
                var man = J.Parse(FetchCached(Cfg.ManifestUrl, Path.Combine(Cfg.Versions, "version_manifest_v2.json"), false));
                string url = null;
                foreach (var v in J.A(man, "versions") ?? new object[0]) if (J.S(v, "id") == Cfg.McVersion) url = J.S(v, "url");
                if (url == null) throw new Exception("Mojang не отдал версию " + Cfg.McVersion);
                vjText = FetchCached(url, vjPath, false);
            }
            var vj = J.Parse(vjText);

            // 2. Fabric
            R("Проверяю локальный Fabric " + Cfg.LoaderVersion + "…", -1);
            string fjPath = Path.Combine(Cfg.Versions, Cfg.FabricId, Cfg.FabricId + ".json");
            var fj = J.Parse(FetchCached(Cfg.FabricUrl, fjPath, !ForceVerify));

            // 3. Библиотеки (сначала Fabric, потом Minecraft; дубли выкидываем)
            var items = new List<DlItem>();
            var cp = new List<string>();
            var natives = new List<string>();
            var seen = new HashSet<string>();
            foreach (var l in J.A(fj, "libraries") ?? new object[0])
            {
                string name = J.S(l, "name");
                if (name == null || !seen.Add(LibKey(name))) continue;
                string rel = MavenPath(name);
                string baseUrl = J.S(l, "url") ?? "https://maven.fabricmc.net/";
                if (!baseUrl.EndsWith("/")) baseUrl += "/";
                string p = SafePaths.Under(Cfg.Libraries,rel);
                items.Add(new DlItem(baseUrl + rel, p, J.L(l, "size"), J.S(l, "sha1")));
                cp.Add(p);
            }
            foreach (var l in J.A(vj, "libraries") ?? new object[0])
            {
                if (!Rules.Allow(J.A(l, "rules"))) continue;
                string name = J.S(l, "name") ?? "";
                if (WrongArch(name)) continue;
                if (!seen.Add(LibKey(name))) continue;
                var art = J.O(J.O(l, "downloads"), "artifact");
                if (art == null) continue;
                string p = SafePaths.Under(Cfg.Libraries,J.S(art,"path"));
                items.Add(new DlItem(J.S(art, "url"), p, J.L(art, "size"), J.S(art, "sha1")));
                cp.Add(p);
                if (name.Contains(":natives-windows")) natives.Add(p);
            }

            // 4. Сам клиент
            var client = J.O(J.O(vj, "downloads"), "client");
            string clientJar = Path.Combine(Cfg.Versions, Cfg.McVersion, Cfg.McVersion + ".jar");
            items.Add(new DlItem(J.S(client, "url"), clientJar, J.L(client, "size"), J.S(client, "sha1")));
            cp.Add(clientJar);

            // 5. Конфиг логов
            string logArg = null;
            var logCl = J.O(J.O(vj, "logging"), "client");
            if (logCl != null && J.O(logCl, "file") != null)
            {
                var lf = J.O(logCl, "file");
                string lp = SafePaths.Under(Path.Combine(Cfg.Assets,"log_configs"),J.S(lf,"id"));
                items.Add(new DlItem(J.S(lf, "url"), lp, J.L(lf, "size"), J.S(lf, "sha1")));
                logArg = (J.S(logCl, "argument") ?? "-Dlog4j.configurationFile=${path}").Replace("${path}", lp);
            }

            DownloadAll(items, "Игра и библиотеки", true);

            // 6. Ресурсы (звуки, языки)
            var ai = J.O(vj, "assetIndex");
            string assetId = J.S(ai, "id");
            var idx = new DlItem(J.S(ai, "url"), SafePaths.Under(Path.Combine(Cfg.Assets,"indexes"),assetId+".json"), J.L(ai, "size"), J.S(ai, "sha1"));
            if (!Net.Valid(idx)) { if (!TryCopyFromMinecraft(idx)) Net.Download(idx); }
            var objs = J.O(J.Parse(SafePaths.ReadText(idx.Path,32*1024*1024)), "objects") ?? new Dictionary<string, object>();
            var assets = new List<DlItem>();
            var hashes = new HashSet<string>();
            foreach (var kv in objs)
            {
                string h = J.S(kv.Value, "hash");
                if(h==null||!System.Text.RegularExpressions.Regex.IsMatch(h,"^[0-9a-fA-F]{40}$"))throw new IOException("Недопустимый хеш ресурса.");
                if(!hashes.Add(h))continue;
                assets.Add(new DlItem(Cfg.AssetsUrl + h.Substring(0, 2) + "/" + h, Path.Combine(Cfg.Assets, "objects", h.Substring(0, 2), h), J.L(kv.Value, "size"), h));
            }
            DownloadAll(assets, "Ресурсы игры", true);

            // 7. Java
            var jv = J.O(vj, "javaVersion");
            string component = J.S(jv, "component") ?? "java-runtime-delta";
            int major = (int)Math.Max(21, J.L(jv, "majorVersion"));
            string javaw = EnsureJava(component, major);

            // 8. Нативные библиотеки
            R("Подготовка…", -1);
            string nativesDir = Path.Combine(Cfg.Root, "natives", Cfg.McVersion);
            ExtractNatives(natives, nativesDir, ForceVerify);

            // 9. Моды Montana и ключ
            R("Проверяю установленный Montana Visuals…", -1);
            ModSync.Sync(Path.Combine(Cfg.GameDir, "mods"));
            WriteKey();
            CopyFirstRunOptions();

            // 10. Запуск
            R("Запускаю Minecraft…", -1);
            return () => Launch(vj, fj, cp, javaw, nativesDir, logArg, assetId);
        }

        string EnsureJava(string component, int major)
        {
            string dir = Path.Combine(Cfg.Runtime, component);
            string javaw = Path.Combine(dir, "bin", "javaw.exe");
            string marker = Path.Combine(dir, ".montana-ok");
            if (File.Exists(javaw) && File.Exists(marker) && !ForceVerify) { R("Java " + major + ": уже установлена", -1); return javaw; }
            try
            {
                R("Скачиваю Java " + major + "…", -1);
                string plat = SysInfo.IsArm() ? "windows-arm64" : (Environment.Is64BitOperatingSystem ? "windows-x64" : "windows-x86");
                var all = J.Parse(Net.GetString(Cfg.JavaAllUrl));
                var arr = J.A(J.O(all, plat), component);
                if (arr == null || arr.Length == 0) throw new Exception("нет Java для " + plat);
                var man = J.Parse(Net.GetString(J.S(J.O(arr[0], "manifest"), "url")));
                var items = new List<DlItem>();
                foreach (var kv in J.O(man, "files") ?? new Dictionary<string, object>())
                {
                    string type = J.S(kv.Value, "type");
                    string p = SafePaths.Under(dir,kv.Key);
                    if (type == "directory") { Directory.CreateDirectory(p); continue; }
                    if (type != "file") continue;
                    var raw = J.O(J.O(kv.Value, "downloads"), "raw");
                    if (raw == null) continue;
                    items.Add(new DlItem(J.S(raw, "url"), p, J.L(raw, "size"), J.S(raw, "sha1")));
                }
                DownloadAll(items, "Java " + major, false);
                if (!File.Exists(javaw)) throw new Exception("javaw.exe не найден после скачивания");
                File.WriteAllText(marker, "ok");
                return javaw;
            }
            catch (Exception e)
            {
                string sys = FindSystemJava(major);
                if (sys != null) return sys;
                throw new Exception("Не удалось установить Java: " + e.Message);
            }
        }

        static string FindSystemJava(int major)
        {
            var cands = new List<string>();
            string jh = Environment.GetEnvironmentVariable("JAVA_HOME");
            if (!string.IsNullOrEmpty(jh)) cands.Add(Path.Combine(jh, "bin", "javaw.exe"));
            cands.Add(Path.Combine(Cfg.McRoot, "runtime", "java-runtime-delta", "windows-x64", "java-runtime-delta", "bin", "javaw.exe"));
            foreach (var pf in new[] { Environment.GetEnvironmentVariable("ProgramFiles"), Environment.GetEnvironmentVariable("ProgramW6432") })
            {
                if (string.IsNullOrEmpty(pf)) continue;
                foreach (var vendor in new[] { "Eclipse Adoptium", "Java", "Microsoft", "Zulu", "BellSoft", "Amazon Corretto" })
                {
                    string vd = Path.Combine(pf, vendor);
                    if (!Directory.Exists(vd)) continue;
                    foreach (var d in Directory.GetDirectories(vd))
                    {
                        string n = Path.GetFileName(d).ToLowerInvariant();
                        for (int v = major; v <= 30; v++)
                        {
                            if (n.Contains("-" + v + ".") || n.Contains("-" + v + "-") || n.EndsWith("-" + v) || n.Contains("jdk" + v) || n.Contains("jre" + v))
                            { cands.Add(Path.Combine(d, "bin", "javaw.exe")); break; }
                        }
                    }
                }
            }
            foreach (var c in cands) if (File.Exists(c)) return c;
            return null;
        }

        static void ExtractNatives(List<string> jars, string dir, bool force)
        {
            Directory.CreateDirectory(dir);
            if (!force && NativeCache.Ready(jars, dir)) return;
            foreach (var jar in jars)
            {
                if (!File.Exists(jar)) continue;
                using (var z = ZipFile.OpenRead(jar))
                {
                    foreach (var e in z.Entries)
                    {
                        if (e.FullName.StartsWith("META-INF") || !e.FullName.EndsWith(".dll", StringComparison.OrdinalIgnoreCase)) continue;
                        string p = SafePaths.Under(dir,Path.GetFileName(e.FullName));
                        if(e.Length<0||e.Length>256L*1024*1024)throw new IOException("Недопустимый размер native-библиотеки.");
                        if (!force && File.Exists(p) && new FileInfo(p).Length == e.Length) continue;
                        try { e.ExtractToFile(p, true); } catch (Exception ex) { throw new IOException("Не удалось распаковать нативную библиотеку: " + Path.GetFileName(p), ex); }
                    }
                }
            }
            NativeCache.Save(jars, dir);
        }

        void WriteKey()
        {
            if (string.IsNullOrWhiteSpace(S.Key)) return;
            LicenseKey.Install(S.Key);
        }

        static void CopyFirstRunOptions()
        {
            try
            {
                string dst = Path.Combine(Cfg.GameDir, "options.txt");
                if (File.Exists(dst)) return;
                string src = Path.Combine(Cfg.McRoot, "options.txt");
                if (File.Exists(src)) File.Copy(src, dst);
                else File.WriteAllText(dst, "lang:ru_ru\n", new UTF8Encoding(false));
            }
            catch { }
        }

        public static string OfflineUuid(string name)
        {
            byte[] h;
            using (var md5 = MD5.Create()) h = md5.ComputeHash(Encoding.UTF8.GetBytes("OfflinePlayer:" + name));
            h[6] = (byte)((h[6] & 0x0f) | 0x30);
            h[8] = (byte)((h[8] & 0x3f) | 0x80);
            return BitConverter.ToString(h).Replace("-", "").ToLowerInvariant();
        }

        static void AddArgs(List<string> dst, object[] src)
        {
            if (src == null) return;
            foreach (var a in src)
            {
                if (a is string) { dst.Add((string)a); continue; }
                if (!Rules.Allow(J.A(a, "rules"))) continue;
                var d = a as Dictionary<string, object>;
                object v;
                if (d == null || !d.TryGetValue("value", out v)) continue;
                if (v is string) dst.Add((string)v);
                else if (v is object[]) foreach (var x in (object[])v) dst.Add(Convert.ToString(x));
            }
        }

        public static string Quote(string a)
        {
            if (a.Length > 0 && a.IndexOfAny(new[] { ' ', '\t', '"' }) < 0) return a;
            var sb = new StringBuilder("\"");
            int bs = 0;
            foreach (char c in a)
            {
                if (c == '\\') { bs++; continue; }
                if (c == '"') { sb.Append('\\', bs * 2 + 1); sb.Append('"'); bs = 0; continue; }
                sb.Append('\\', bs); bs = 0; sb.Append(c);
            }
            sb.Append('\\', bs * 2);
            sb.Append('"');
            return sb.ToString();
        }

        Process Launch(Dictionary<string, object> vj, Dictionary<string, object> fj, List<string> cp, string javaw, string nativesDir, string logArg, string assetId)
        {
            Account acc = Acc ?? Accounts.Offline(S.Nick);
            string nick = acc.Name;
            var vars = new Dictionary<string, string>();
            vars["auth_player_name"] = nick;
            vars["version_name"] = Cfg.FabricId;
            vars["game_directory"] = Cfg.GameDir;
            vars["assets_root"] = Cfg.Assets;
            vars["assets_index_name"] = assetId;
            vars["auth_uuid"] = acc.IsMs ? acc.Uuid : OfflineUuid(nick);
            vars["auth_access_token"] = acc.IsMs ? acc.Token : "0";
            vars["clientid"] = acc.IsMs ? (AuthSettings.Valid(acc.ClientId) ? acc.ClientId : Cfg.MsClientId) : "0";
            vars["auth_xuid"] = string.IsNullOrEmpty(acc.Xuid) ? "0" : acc.Xuid;
            vars["user_type"] = acc.IsMs ? "msa" : "legacy";
            vars["user_properties"] = "{}";
            vars["version_type"] = "Montana";
            vars["natives_directory"] = nativesDir;
            vars["launcher_name"] = "MontanaLauncher";
            vars["launcher_version"] = Cfg.LauncherVersion;
            vars["classpath"] = string.Join(";", cp.ToArray());
            vars["classpath_separator"] = ";";
            vars["library_directory"] = Cfg.Libraries;

            var jvm = new List<string>();
            jvm.Add("-Xmx" + S.Ram + "M");
            jvm.Add("-Xms" + Math.Min(1024, S.Ram) + "M");
            jvm.Add("-XX:+UseG1GC");
            jvm.Add("-XX:+ParallelRefProcEnabled");
            jvm.Add("-XX:+DisableExplicitGC");
            jvm.Add("-Dfile.encoding=UTF-8");
            var vArgs = J.O(vj, "arguments");
            var fArgs = J.O(fj, "arguments");
            var vjvm = new List<string>();
            AddArgs(vjvm, J.A(vArgs, "jvm"));
            if (vjvm.Count == 0) { vjvm.Add("-Djava.library.path=${natives_directory}"); vjvm.Add("-cp"); vjvm.Add("${classpath}"); }
            jvm.AddRange(vjvm);
            if (logArg != null) jvm.Add(logArg);
            AddArgs(jvm, J.A(fArgs, "jvm"));

            var game = new List<string>();
            AddArgs(game, J.A(vArgs, "game"));
            AddArgs(game, J.A(fArgs, "game"));
            game.Add("--width"); game.Add(S.WindowWidth.ToString());
            game.Add("--height"); game.Add(S.WindowHeight.ToString());
            if (S.Fullscreen) game.Add("--fullscreen");

            string mainClass = J.S(fj, "mainClass") ?? J.S(vj, "mainClass");
            var all = new List<string>();
            foreach (var a in jvm) all.Add(Subst(a, vars));
            all.Add(mainClass);
            foreach (var a in game) all.Add(Subst(a, vars));

            var psi = new ProcessStartInfo(javaw);
            psi.Arguments = string.Join(" ", all.Select(a => Quote(a)).ToArray());
            psi.WorkingDirectory = Cfg.GameDir;
            psi.UseShellExecute = false;
            psi.CreateNoWindow = true;
            psi.RedirectStandardOutput = true;
            psi.RedirectStandardError = true;
            psi.StandardOutputEncoding = Encoding.UTF8;
            psi.StandardErrorEncoding = Encoding.UTF8;

            OutputLog = Path.Combine(Cfg.Logs, "game-output.log");
            var log = new StreamWriter(OutputLog, false, new UTF8Encoding(false));
            log.AutoFlush = false;
            log.WriteLine("# " + DateTime.Now + "  java: " + javaw);
            var lk = new object(); int bufferedLines = 0;
            var proc = new Process();
            proc.StartInfo = psi;
            proc.EnableRaisingEvents = true;
            DataReceivedEventHandler h = (s, e) =>
            {
                if (e.Data == null) return;
                if (System.Text.RegularExpressions.Regex.IsMatch(e.Data, @"^\s+-\s+montana\s+[^\s]+")) MontanaDetected = true;
                string safe = e.Data;
                if (Acc != null && Acc.IsMs && !string.IsNullOrEmpty(Acc.Token) && Acc.Token.Length > 10)
                    safe = safe.Replace(Acc.Token, "[REDACTED]");
                lock (lk) { try { log.WriteLine(safe); if (++bufferedLines % 32 == 0) log.Flush(); } catch { } }
            };
            proc.OutputDataReceived += h;
            proc.ErrorDataReceived += h;
            proc.Exited += (s, e) => { Thread.Sleep(300); lock (lk) { try { log.Dispose(); } catch { } } };
            if(!LicenseKey.Check(S.Key).Ok){log.Dispose();proc.Dispose();throw new InvalidOperationException("Срок ключа Montana закончился. Активируй новую лицензию.");}
            try{LicenseKey.Install(S.Key);proc.Start();}catch{log.Dispose();proc.Dispose();throw;}
            proc.BeginOutputReadLine();
            proc.BeginErrorReadLine();
            return proc;
        }

        static string Subst(string a, Dictionary<string, string> vars)
        {
            foreach (var kv in vars) a = a.Replace("${" + kv.Key + "}", kv.Value);
            return a;
        }
    }

}
