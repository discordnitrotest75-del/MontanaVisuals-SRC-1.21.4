using System;
using System.IO;
using System.Text;
namespace MontanaLauncher {
 static class SafePaths {
  internal static string Under(string root,string relative){
   if(string.IsNullOrWhiteSpace(relative)||relative.Length>2048||Path.IsPathRooted(relative)||relative.IndexOf(':')>=0)throw new IOException("Небезопасный путь в метаданных загрузки.");
   string normalized=relative.Replace('/',Path.DirectorySeparatorChar).Replace('\\',Path.DirectorySeparatorChar);
   foreach(string part in normalized.Split(Path.DirectorySeparatorChar)){
    if(part.Length==0||part=="."||part==".."||part.EndsWith(".")||part.EndsWith(" ")||part.IndexOfAny(Path.GetInvalidFileNameChars())>=0)throw new IOException("Недопустимый компонент пути.");
    string stem=part.Split('.')[0].ToUpperInvariant();if(stem=="CON"||stem=="PRN"||stem=="AUX"||stem=="NUL"||System.Text.RegularExpressions.Regex.IsMatch(stem,"^(COM|LPT)[1-9]$"))throw new IOException("Зарезервированное имя файла Windows.");
   }
   string prefix=Path.GetFullPath(root).TrimEnd(Path.DirectorySeparatorChar,Path.AltDirectorySeparatorChar)+Path.DirectorySeparatorChar;
   string target=Path.GetFullPath(Path.Combine(prefix,normalized));if(!target.StartsWith(prefix,StringComparison.OrdinalIgnoreCase))throw new IOException("Путь выходит за папку назначения.");return target;
  }
  internal static void RequireRoot(string path){string prefix=Path.GetFullPath(Cfg.Root).TrimEnd(Path.DirectorySeparatorChar,Path.AltDirectorySeparatorChar)+Path.DirectorySeparatorChar;string full=Path.GetFullPath(path);if(!full.StartsWith(prefix,StringComparison.OrdinalIgnoreCase))throw new IOException("Загрузка за пределы Montana запрещена.");}
  internal static string ReadText(string path,int limit){using(var file=File.OpenRead(path))return ReadText(file,limit);}
  internal static string ReadText(Stream input,int limit){using(var output=new MemoryStream()){byte[] block=new byte[16384];int count;while((count=input.Read(block,0,block.Length))>0){if(output.Length+count>limit)throw new IOException("Ответ превышает допустимый размер.");output.Write(block,0,count);}return Encoding.UTF8.GetString(output.ToArray());}}
 }
}
