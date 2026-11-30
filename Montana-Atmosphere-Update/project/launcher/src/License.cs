// Montana Launcher - проверка ключа Montana. Логика 1:1 как в моде (dev.montana.License).
using System;
using System.IO;
using System.Security.Cryptography;
using System.Text;
using System.Text.RegularExpressions;

namespace MontanaLauncher
{
    class KeyResult
    {
        public bool Ok;
        public string Message = "";
        public string Clean = "";
        public DateTime Until;
        public string Tier = "";
    }

    static class LicenseTime
    {
        static readonly long Start=(long)(DateTime.UtcNow-new DateTime(1970,1,1,0,0,0,DateTimeKind.Utc)).TotalSeconds;
        static readonly System.Diagnostics.Stopwatch Elapsed=System.Diagnostics.Stopwatch.StartNew();
        static long last=Start;
        public static long Now(){lock(Elapsed){long wall=(long)(DateTime.UtcNow-new DateTime(1970,1,1,0,0,0,DateTimeKind.Utc)).TotalSeconds;last=Math.Max(last,Math.Max(wall,Start+(long)Elapsed.Elapsed.TotalSeconds));return last;}}
    }
    static class LicenseKey
    {
        // Ключ из исходников 0.9.8; сборщик подставляет актуальный из License.java.
        const string Fallback = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA3tEpsR4PI4U6NhyNeUQngeBkenZJ9URTZY9F1fQnTH7sfGH2vU7BvlY95wCbwyi+///qygsfcp2OHVuDrx/EKq8ie2IHM4CaV23TTzNii3DQtfEUDeArxIv+meAkzZtY6iJ46OGlIoP3qjPZKoqw0gnDHOfTw3/kjVMJ9pRKvCd2UQTMB2FuIPpGdY6+J18wMrhnXJw7Rbx2ojq3QtNoLHv/KiD4OfAJgqQ3J45qWyMgHGgmDCWkQf+OPmi11QC17LJnxeJYYcM9/f2DBdPGXN+w++WiDfs4rZM+joaSMwj0q+E8PfSmWOAl1e7ptPDQH+TmL+3mSEyGpLatsalI/QIDAQAB";
        static string Pub { get { return Cfg.PubKey.StartsWith("@@") ? Fallback : Cfg.PubKey; } }

        public static string FilePath { get { return Path.Combine(Path.Combine(Cfg.GameDir, "montana"), "license.key"); } }

        static readonly Regex Token = new Regex(@"[A-Za-z0-9_\-]{16,}\.[A-Za-z0-9_\-]{16,}");

        // Достаёт сам ключ, даже если вставили всё сообщение от админа или с переносами строк.
        public static string Extract(string text)
        {
            if (string.IsNullOrEmpty(text)) return "";
            var m = Token.Match(text);
            if (m.Success) return m.Value;
            string flat = Regex.Replace(text, @"\s+", "");
            int start = flat.IndexOf("TU9OVEFOQ", StringComparison.Ordinal);
            if (start >= 0) { m = Token.Match(flat.Substring(start)); if (m.Success) return m.Value; }
            return text.Trim();
        }

        static byte[] B64Url(string s)
        {
            s = s.Replace('-', '+').Replace('_', '/');
            while (s.Length % 4 != 0) s += "=";
            return Convert.FromBase64String(s);
        }

        static int Tl(byte[] b, ref int p, out int len)
        {
            int tag = b[p++];
            int l = b[p++];
            if ((l & 0x80) != 0) { int n = l & 0x7f; l = 0; for (int i = 0; i < n; i++) l = (l << 8) | b[p++]; }
            len = l;
            return tag;
        }
        static byte[] Int(byte[] b, int p, int len)
        {
            while (len > 1 && b[p] == 0) { p++; len--; }
            var r = new byte[len]; Array.Copy(b, p, r, 0, len); return r;
        }
        // SubjectPublicKeyInfo (X.509) -> RSAParameters
        static RSAParameters Spki(byte[] d)
        {
            int p = 0, len;
            Tl(d, ref p, out len);              // SEQUENCE
            Tl(d, ref p, out len); p += len;    // AlgorithmIdentifier
            Tl(d, ref p, out len); p++;         // BIT STRING + unused bits
            Tl(d, ref p, out len);              // SEQUENCE
            Tl(d, ref p, out len); byte[] n = Int(d, p, len); p += len;
            Tl(d, ref p, out len); byte[] e = Int(d, p, len);
            var r = new RSAParameters(); r.Modulus = n; r.Exponent = e; return r;
        }

        static bool Verify(byte[] data, byte[] sig)
        {
            var prm = Spki(Convert.FromBase64String(Pub));
            try
            {
                var cp = new CspParameters(24); cp.Flags = CspProviderFlags.CreateEphemeralKey;
                using (var rsa = new RSACryptoServiceProvider(cp)) { rsa.PersistKeyInCsp = false; rsa.ImportParameters(prm); return rsa.VerifyData(data, "SHA256", sig); }
            }
            catch (CryptographicException)
            {
                using (var rsa = new RSACryptoServiceProvider()) { rsa.PersistKeyInCsp = false; rsa.ImportParameters(prm); return rsa.VerifyData(data, "SHA256", sig); }
            }
        }

        internal static KeyResult CheckActivationTicket(string text) { return Check(text); }

        public static KeyResult Check(string text)
        {
            var r = new KeyResult();
            if(text!=null&&text.Length>16384){r.Message="Слишком длинный ключ";return r;}
            string k = Extract(text);
            r.Clean = k;
            if (k.Length == 0) { r.Message = "Вставь ключ Montana"; return r; }
            string[] parts = k.Split('.');
            if (parts.Length != 2 || k.Length > 4096) { r.Message = "Это не похоже на ключ Montana"; return r; }
            byte[] payload, sig;
            try { payload = B64Url(parts[0]); sig = B64Url(parts[1]); }
            catch { r.Message = "Ключ повреждён: скопируй его целиком"; return r; }
            bool ok;
            try { ok = Verify(payload, sig); } catch (Exception ex) { r.Message = "Не удалось проверить ключ: " + ex.Message; return r; }
            if (!ok) { r.Message = "Ключ не подходит к этой версии Montana"; return r; }
            foreach(byte value in payload)if(value>127){r.Message="Invalid key encoding";return r;}
            string[] f=Encoding.ASCII.GetString(payload).Split('|');
            bool legacy=f.Length==3&&f[0]=="MONTANA1";
            bool portable=f.Length==4&&(f[0]=="MONTANA2"||f[0]=="MONTANA4");
            bool migrated=f.Length==5&&(f[0]=="MONTANA3"||f[0]=="MONTANA5")&&Regex.IsMatch(f[4],"^[0-9a-f]{64}$");
            if(!(legacy||portable||migrated)||!Regex.IsMatch(f[1],"^[1-9][0-9]{0,11}$")||!Regex.IsMatch(f[2],"^[0-9a-f]{32}$")||(!legacy&&f[3]!="STANDARD"&&f[3]!="MEDIA")){r.Message="Invalid owner-signed Montana key";return r;}
            long stamp;if(!long.TryParse(f[1],out stamp)||stamp>253402214400L){r.Message="Invalid key timestamp";return r;}
            r.Until=DateTime.MaxValue;
            r.Tier=!legacy&&f[3]=="MEDIA"?"Media":"Standard";
            r.Ok = true;
            r.Message = "Активировано до удаления Montana · " + r.Tier;
            return r;
        }

        // Кладёт ключ туда, где его читает мод: <папка игры>\montana\license.key
        public static void Install(string text)
        {
            var checkedKey=Check(text);
            if(!checkedKey.Ok)throw new InvalidOperationException(checkedKey.Message);
            string k=checkedKey.Clean;
            if (File.Exists(FilePath) && new FileInfo(FilePath).Length<=8192 && File.ReadAllText(FilePath, Encoding.UTF8).Trim() == k) return;
            Directory.CreateDirectory(Path.GetDirectoryName(FilePath));
            string tmp = FilePath + "." + Guid.NewGuid().ToString("N") + ".tmp";
            try { using(var stream=new FileStream(tmp,FileMode.CreateNew,FileAccess.Write,FileShare.None)) {
                byte[] bytes=new UTF8Encoding(false).GetBytes(k);stream.Write(bytes,0,bytes.Length);stream.Flush(true);
            }
            if (File.Exists(FilePath)) File.Replace(tmp, FilePath, null); else File.Move(tmp, FilePath);
            } finally { if(File.Exists(tmp))File.Delete(tmp); }
        }

        // Only the canonical, currently saved owner-signed key may activate this launcher.
        internal static KeyResult ReadInstalled()
        {
            try {
                if(!File.Exists(FilePath)||new FileInfo(FilePath).Length>8192)return Check("");
                return Check(File.ReadAllText(FilePath,Encoding.UTF8));
            } catch { return Check(""); }
        }
        public static string FindExisting()
        {
            var key=ReadInstalled();return key.Ok?key.Clean:null;
        }
    }
}
