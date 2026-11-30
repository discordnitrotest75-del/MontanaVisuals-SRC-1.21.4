using System;
using System.Collections.Generic;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Reflection;
using System.Security.Cryptography;
using System.Text;

namespace MontanaLauncher
{
    static class ModSync
    {
        public static readonly HashSet<string> Off = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        public static bool Required(string name)
        {
            return name.StartsWith("montana", StringComparison.OrdinalIgnoreCase) || name.StartsWith("fabric-api", StringComparison.OrdinalIgnoreCase) || name.StartsWith("fabric_api", StringComparison.OrdinalIgnoreCase);
        }
        public static List<string> Bundled()
        {
            return Assembly.GetExecutingAssembly().GetManifestResourceNames().Where(n => n.StartsWith("mods/") && n.EndsWith(".jar", StringComparison.OrdinalIgnoreCase)).Select(n => n.Substring(5)).OrderBy(n => Required(n) ? 0 : 1).ThenBy(n => n).ToList();
        }
        static readonly object cacheLock = new object();
        static readonly Dictionary<string, Dictionary<string, object>> descriptors = new Dictionary<string, Dictionary<string, object>>();
        static readonly Dictionary<string, string> expectedHashes = new Dictionary<string, string>();
        static bool payloadChecked;
        static Dictionary<string, object> ResourceDescriptor(string name)
        {
            lock (cacheLock)
            {
                Dictionary<string, object> found;
                if (!descriptors.TryGetValue(name, out found))
                {
                    using (var stream = Assembly.GetExecutingAssembly().GetManifestResourceStream("mods/" + name)) found = Descriptor(stream);
                    descriptors[name] = found;
                }
                return found;
            }
        }
        static string Hash(Stream stream)
        {
            using (var hash = SHA256.Create()) return BitConverter.ToString(hash.ComputeHash(stream)).Replace("-", "");
        }
        static bool Same(string file, Stream resource)
        {
            if (!File.Exists(file) || new FileInfo(file).Length != resource.Length) return false;
            string expected;
            lock (cacheLock)
            {
                string name = Path.GetFileName(file);
                if (!expectedHashes.TryGetValue(name, out expected)) { expected = Hash(resource); expectedHashes[name] = expected; }
            }
            // Installed JARs are still hashed every launch, including same-size corruption.
            using (var input = File.OpenRead(file)) return Hash(input) == expected;
        }
        internal static Dictionary<string, object> Descriptor(Stream stream)
        {
            using (var zip = new ZipArchive(stream, ZipArchiveMode.Read, true))
            {
                var entry = zip.GetEntry("fabric.mod.json");
                if (entry == null) throw new IOException("В файле мода нет fabric.mod.json");
                using (var reader = new StreamReader(entry.Open(), Encoding.UTF8)) return J.Parse(reader.ReadToEnd());
            }
        }
        static Dictionary<string, object> Descriptor(string file)
        { using (var stream = File.OpenRead(file)) return Descriptor(stream); }
        public static void VerifyPayload()
        {
            lock (cacheLock)
            {
                if (payloadChecked) return;
                var ids = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
                foreach (var fn in Bundled())
                {
                    string id = J.S(ResourceDescriptor(fn), "id");
                    if (string.IsNullOrEmpty(id) || !ids.Add(id)) throw new IOException("Дубликат или неверный мод: " + fn);
                }
                if (!ids.Contains("montana") || !ids.Contains("fabric-api")) throw new IOException("В пакете нет Montana или Fabric API.");
                payloadChecked = true;
            }
        }
        public static int Sync(string mods)
        {
            VerifyPayload(); Directory.CreateDirectory(mods);
            var asm = Assembly.GetExecutingAssembly();
            HashSet<string> off; lock (Off) off = new HashSet<string>(Off, StringComparer.OrdinalIgnoreCase);
            var names = Bundled().Where(n => Required(n) || !off.Contains(n)).ToList();
            var wanted = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
            foreach (string fn in names)
            {
                wanted[J.S(ResourceDescriptor(fn), "id")] = fn;
            }
            string listFile = Path.Combine(mods, ".montana-managed.txt");
            var old = new HashSet<string>(File.Exists(listFile) ? File.ReadAllLines(listFile) : new string[0], StringComparer.OrdinalIgnoreCase);
            string backup = Path.Combine(Cfg.Root, "backups", "mods-" + DateTime.Now.ToString("yyyyMMdd-HHmmss-fff"));
            foreach (string file in Directory.GetFiles(mods, "*.jar"))
            {
                string fn = Path.GetFileName(file);
                if (names.Contains(fn, StringComparer.OrdinalIgnoreCase)) continue;
                bool replace = old.Contains(fn) || fn.StartsWith("Montana-Visuals", StringComparison.OrdinalIgnoreCase);
                try
                {
                    string id = J.S(Descriptor(file), "id");
                    replace = replace || (!string.IsNullOrEmpty(id) && wanted.ContainsKey(id));
                }
                catch (InvalidDataException) { if (!replace) throw new IOException("Повреждён посторонний мод: " + fn + ". Перемести его из папки mods."); }
                if (!replace) continue;
                Directory.CreateDirectory(backup); File.Move(file, Path.Combine(backup, fn));
            }
            foreach (string fn in names)
            {
                string file = Path.Combine(mods, fn);
                using (var source = asm.GetManifestResourceStream("mods/" + fn))
                {
                    if (Same(file, source)) continue;
                    source.Position = 0; string tmp = file + ".part";
                    using (var output = File.Create(tmp)) source.CopyTo(output);
                    if (File.Exists(file)) File.Replace(tmp, file, null); else File.Move(tmp, file);
                }
            }
            var installed = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
            foreach (string file in Directory.GetFiles(mods, "*.jar"))
            {
                string filename = Path.GetFileName(file);
                string id = names.Contains(filename, StringComparer.OrdinalIgnoreCase) ? J.S(ResourceDescriptor(filename), "id") : J.S(Descriptor(file), "id");
                if (string.IsNullOrEmpty(id)) continue;
                if (installed.ContainsKey(id)) throw new IOException("Два мода с одним ID: " + Path.GetFileName(installed[id]) + " и " + Path.GetFileName(file));
                installed[id] = file;
            }
            if (!installed.ContainsKey("montana") || !installed.ContainsKey("fabric-api")) throw new IOException("Montana или Fabric API не установлены. Запуск остановлен.");
            File.WriteAllLines(listFile, names.ToArray());
            return names.Count;
        }
    }
}
