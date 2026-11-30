using System;
using System.IO;
using System.Reflection;
using System.Text;

namespace MontanaLauncher
{
    // Public application identifier only. Never store a Microsoft password or an app secret.
    static class AuthSettings
    {
        const string BuildClientId = "@@MS_CLIENT_ID@@";
        public static bool Valid(string value) { Guid id; return Guid.TryParse(value, out id) && id != Guid.Empty; }
        public static string ClientId
        {
            get
            {
                string dir = AppDomain.CurrentDomain.BaseDirectory;
                string[] files = { Path.Combine(dir, "ms-client-id.txt"), Path.Combine(dir, "..", "ms-client-id.txt"), Path.Combine(Cfg.Root, "ms-client-id.txt") };
                foreach (string file in files)
                {
                    try { string s = File.ReadAllText(file, Encoding.UTF8).Trim().Trim('\uFEFF'); if (Valid(s)) return s; } catch { }
                }
                return Valid(BuildClientId) ? BuildClientId : "";
            }
        }
    }
}
