using System;
using System.IO;
using System.Security.Cryptography;
using System.Text;
using System.Text.RegularExpressions;
namespace MontanaLauncher {
 // Historical class name retained for compatibility. No hardware/registry/WMI access.
 static class DeviceIdentity {
  static readonly object Gate=new object();
  internal static string FilePath { get { return Path.Combine(Cfg.GameDir,"montana","installation.id"); } }
  internal static string Current(){lock(Gate){
   var f=new FileInfo(FilePath);if(!f.Exists||f.Length!=64)throw new IOException("Активация установки не найдена. Введи новый ключ.");
   string id=File.ReadAllText(FilePath,Encoding.ASCII);
   if(!Regex.IsMatch(id,"^[0-9a-f]{64}$"))throw new IOException("Файл активации установки повреждён.");return id;
  }}
  internal static string Ensure(){lock(Gate){
   if(File.Exists(FilePath))return Current();
   Directory.CreateDirectory(Path.GetDirectoryName(FilePath));byte[] random=new byte[32];
   using(var rng=RandomNumberGenerator.Create())rng.GetBytes(random);
   string id=BitConverter.ToString(random).Replace("-","").ToLowerInvariant();Array.Clear(random,0,random.Length);
   try{using(var file=new FileStream(FilePath,FileMode.CreateNew,FileAccess.Write,FileShare.None)){byte[] bytes=Encoding.ASCII.GetBytes(id);file.Write(bytes,0,bytes.Length);file.Flush(true);}}
   catch(IOException){return Current();}return id;
  }}
  internal static string Display(){return "MIN1-"+Current();}
 }
}
