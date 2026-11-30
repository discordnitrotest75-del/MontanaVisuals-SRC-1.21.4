using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Text;
using System.Web.Script.Serialization;

namespace MontanaLauncher
{
    class LaunchTrace
    {
        readonly Stopwatch watch = Stopwatch.StartNew();
        readonly object sync = new object();
        readonly string path;
        public double ElapsedSeconds { get { return watch.Elapsed.TotalSeconds; } }
        public LaunchTrace()
        {
            Directory.CreateDirectory(Cfg.Logs); path = Path.Combine(Cfg.Logs, "launch-timing.log");
            File.WriteAllText(path, "# Montana " + Cfg.LauncherVersion + " / " + DateTime.UtcNow.ToString("o") + "\n# Timings are measured events, not a promise of menu-ready time.\n", new UTF8Encoding(false));
        }
        public void Mark(string name)
        {
            lock (sync)
            {
                try { File.AppendAllText(path, watch.Elapsed.TotalMilliseconds.ToString("0", System.Globalization.CultureInfo.InvariantCulture) + " ms | " + name.Replace("\n", " ") + "\n", new UTF8Encoding(false)); } catch { }
            }
        }
    }
    static class NativeCache
    {
        static string Marker(string dir) { return Path.Combine(dir, ".montana-native-cache.json"); }
        static string Signature(string file)
        {
            var f = new FileInfo(file);
            return f.FullName + "|" + f.Length + "|" + f.LastWriteTimeUtc.Ticks;
        }
        public static bool Ready(List<string> jars, string dir)
        {
            try
            {
                string marker = Marker(dir); if (!File.Exists(marker)) return false;
                var root = J.Parse(File.ReadAllText(marker));
                var oldJars = J.A(root, "jars"); var oldDlls = J.A(root, "dlls");
                if (oldJars == null || oldDlls == null || oldJars.Length != jars.Count) return false;
                for (int i = 0; i < jars.Count; i++) if (!File.Exists(jars[i]) || Convert.ToString(oldJars[i]) != Signature(jars[i])) return false;
                var current = Directory.GetFiles(dir, "*.dll");
                if (current.Length != oldDlls.Length) return false;
                var sigs = new HashSet<string>(current.Select(Signature), StringComparer.Ordinal);
                return oldDlls.All(v => sigs.Contains(Convert.ToString(v)));
            }
            catch { return false; }
        }
        public static void Save(List<string> jars, string dir)
        {
            try
            {
                var data = new Dictionary<string, object>();
                data["jars"] = jars.Select(Signature).ToArray();
                data["dlls"] = Directory.GetFiles(dir, "*.dll").Select(Signature).ToArray();
                string marker = Marker(dir), tmp = marker + ".tmp";
                File.WriteAllText(tmp, new JavaScriptSerializer().Serialize(data), new UTF8Encoding(false));
                if (File.Exists(marker)) File.Replace(tmp, marker, null); else File.Move(tmp, marker);
            }
            catch { }
        }
    }
}
