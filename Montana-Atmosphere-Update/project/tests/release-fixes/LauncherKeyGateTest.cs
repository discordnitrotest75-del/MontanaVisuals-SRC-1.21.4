using System;using System.IO;using System.Collections.Generic;using System.Windows.Forms;
namespace MontanaLauncher {
 static class Cfg {public static string PubKey;public static string Root;public static string GameDir{get{return Path.Combine(Root,"game");}}}
 class Settings{public string Key="";public void Save(){}}
 class ActivationForm:Form {public ActivationForm(Settings s){}}
 static class LauncherKeyGateTest{
  static int n;static void Check(bool b,string message){if(!b)throw new Exception(message);n++;}
  [STAThread]static void Main(string[] args){Cfg.Root=args[1];Directory.CreateDirectory(Cfg.Root);var p=new Dictionary<string,string>();foreach(string line in File.ReadAllLines(Path.Combine(args[0],"vectors.properties"))){int at=line.IndexOf('=');if(at>0)p[line.Substring(0,at)]=line.Substring(at+1);}Cfg.PubKey=File.ReadAllText(Path.Combine(args[0],"test-public.txt")).Trim();
   try{var s=new Settings();Check(!ActivationGate.CanEnter(s),"Missing key must prompt");s.Key=p["legacy2"];Check(!ActivationGate.CanEnter(s),"Memory-only key cannot bypass saved key gate");
   foreach(string kind in new[]{"legacy","legacy2","standard","media","expired","boundary"}){LicenseKey.Install(p[kind]);Check(ActivationGate.CanEnter(s),"Valid signed saved key accepted: "+kind);Check(LicenseKey.Check(s.Key).Ok,"Loaded signature checked");Check(ActivationGate.CanEnter(new Settings()),"Restart reuses installed key");File.Delete(LicenseKey.FilePath);Check(!ActivationGate.CanEnter(s),"Deleting key closes gate even with stale settings");}
   foreach(string kind in new[]{"bad-tier","bad-header","bad-id","bad-number","overflow","far-future","missing-field","extra-field","bad-signature"}){bool rejected=false;try{LicenseKey.Install(p[kind]);}catch(InvalidOperationException){rejected=true;}Check(rejected,"Invalid key rejected: "+kind);Check(!ActivationGate.CanEnter(s),"No activation after invalid install");}
   Directory.CreateDirectory(Path.GetDirectoryName(LicenseKey.FilePath));File.WriteAllText(LicenseKey.FilePath,"invalid");Check(!ActivationGate.CanEnter(s),"Corrupt file denied");File.WriteAllText(LicenseKey.FilePath,new string('a',8193));Check(!ActivationGate.CanEnter(s),"Oversized file denied");File.Delete(LicenseKey.FilePath);Console.WriteLine("PASS native launcher/verifier gate checks="+n+"; ephemeral signer only");}
   finally{if(Directory.Exists(Cfg.Root))Directory.Delete(Cfg.Root,true);}
  }
 }
}
