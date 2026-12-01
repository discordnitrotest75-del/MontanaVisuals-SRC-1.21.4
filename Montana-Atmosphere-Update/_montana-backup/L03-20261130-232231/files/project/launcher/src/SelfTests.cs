using System;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Reflection;
using System.Text;
using System.Windows.Forms;

namespace MontanaLauncher
{
    // Runs only when explicitly requested by the builder. Isolated from real accounts and worlds.
    static class SelfTests
    {
        static StreamWriter output;
        static void Check(bool condition, string name) { if (!condition) throw new Exception(name); output.WriteLine("PASS " + name); output.Flush(); }
        public static void Run(string log)
        {
            string testRoot = Path.Combine(Path.GetTempPath(), "Montana-check-" + Guid.NewGuid().ToString("N"));
            Directory.CreateDirectory(testRoot); Directory.CreateDirectory(Path.GetDirectoryName(Path.GetFullPath(log)));
            Environment.SetEnvironmentVariable("MONTANA_TEST_ROOT", testRoot);
            try
            {
                using (output = new StreamWriter(log, false, new UTF8Encoding(false)))
                {
                    foreach(string unsafePath in new[]{"../escape","..\\escape","C:\\escape","C:escape","/escape","file:stream","CON.jar","folder\\..\\escape"}){bool blocked=false;try{SafePaths.Under(testRoot,unsafePath);}catch(IOException){blocked=true;}Check(blocked,"Unsafe download path rejected: "+unsafePath);}
                    Check(SafePaths.Under(testRoot,"libraries/test.jar").StartsWith(testRoot,StringComparison.OrdinalIgnoreCase),"Safe child path accepted");
                    foreach(string badUrl in new[]{"http://example.com/file","file:///C:/file","https://localhost/file","https://user:pass@example.com/file"}){bool blocked=false;try{Net.RequireHttps(badUrl);}catch(IOException){blocked=true;}Check(blocked,"Unsafe download URL rejected");}
                    Net.RequireHttps("https://libraries.minecraft.net/test.jar");Check(true,"Public HTTPS URL accepted");
                    using(var small=new MemoryStream(Encoding.UTF8.GetBytes("hello")))Check(SafePaths.ReadText(small,5)=="hello","Bounded response reader");
                    bool oversized=false;try{using(var large=new MemoryStream(new byte[6]))SafePaths.ReadText(large,5);}catch(IOException){oversized=true;}Check(oversized,"Oversized metadata rejected");
                    var unspecifiedSizeItem=new DlItem("https://maven.fabricmc.net/fixture.jar",Path.Combine(testRoot,"unknown-size-fixture.jar"),-1,null);
                    Check(unspecifiedSizeItem.Size==-1,"Missing metadata size is accepted without network access");
                    File.WriteAllText(unspecifiedSizeItem.Path,"cached-library-fixture");
                    Check(Net.Valid(unspecifiedSizeItem),"Cached size-less Fabric library reused locally");
                    File.Delete(unspecifiedSizeItem.Path);
                    Check(!Net.Valid(unspecifiedSizeItem),"Missing cached library requires restoration");
                    var knownSizeItem=new DlItem("https://libraries.minecraft.net/fixture.jar",Path.Combine(testRoot,"known-size-fixture.jar"),42,null);
                    Check(knownSizeItem.Size==42,"Known metadata size is preserved");
                    foreach(long invalidDownloadSize in new long[]{-2,2147483649L}){bool sizeRejected=false;try{new DlItem("https://libraries.minecraft.net/fixture.jar",Path.Combine(testRoot,"invalid-size-fixture.jar"),invalidDownloadSize,null);}catch(IOException){sizeRejected=true;}Check(sizeRejected,"Out-of-range download size rejected");}
                    Check(AuthSettings.Valid("00000000-0000-0000-0000-000000000001"), "Application ID format");
                    Check(!AuthSettings.Valid("@@" + "MS_CLIENT_ID@@") && !AuthSettings.Valid("00000000-0000-0000-0000-000000000000"), "Placeholder ID rejected");
                    string request = "GET /?code=example&state=test HTTP/1.1\r\nHost: localhost\r\n\r\n";
                    using (var bytes = new MemoryStream(Encoding.ASCII.GetBytes(request))) Check(MsAuth.ReadRequest(bytes).StartsWith("GET /?code="), "Bounded browser callback reader");
                    bool rejected = false;
                    try { using (var bytes = new MemoryStream(Encoding.ASCII.GetBytes(new string('x', 20000)))) MsAuth.ReadRequest(bytes); } catch (IOException) { rejected = true; }
                    Check(rejected, "Oversized callback rejected");
                    Check(MsAuth.OAuthError("access_denied", "").Contains("отменён"), "Cancellation message");
                    Check(MsAuth.OAuthError("invalid_grant", "").Contains("истекли"), "Expired session message");
                    Check(MsAuth.OAuthError("invalid_client", "").Contains("Client ID"), "App registration message");
                    Check(AuthBridge.Available, "CmlLib helper bundled beside launcher");
                    Check(MsAuth.Configured, "Microsoft login available without custom client ID");
                    Check(AuthBridge.ErrorMessage("cancelled").Contains("отменён"), "Helper cancellation message");
                    Check(AuthBridge.ErrorMessage("webview").Contains("WebView2"), "WebView2 installation guidance");
                    var sample = new System.Collections.Generic.Dictionary<string, object>();
                    sample["name"] = "TestPlayer"; sample["uuid"] = "0123456789abcdef0123456789abcdef";
                    sample["token"] = "synthetic-token-for-local-test"; sample["xuid"] = "0";
                    var bridged = AuthBridge.ToAccount(sample);
                    Check(bridged.IsMs && bridged.ClientId == AuthBridge.Provider && bridged.Expires == 0, "Helper session routes to library refresh");
                    sample["uuid"] = "invalid"; bool invalidProfile = false;
                    try { AuthBridge.ToAccount(sample); } catch (AuthException) { invalidProfile = true; }
                    Check(invalidProfile, "Invalid helper profile rejected");
                    Check(Engine.Quote("plain") == "plain" && Engine.Quote("hello world") == "\"hello world\"", "Java argument quoting");
                    Check(Engine.Quote("a\"b") == "\"a\\\"b\"", "Embedded quote escaping");
                    Check(Engine.OfflineUuid("Player").Length == 32 && Engine.OfflineUuid("Player") != Engine.OfflineUuid("player"), "Offline profile IDs");
                    Check(Cfg.NeedsKey,"All release launchers require an active license");
                    long firstClock=LicenseTime.Now();Check(LicenseTime.Now()>=firstClock,"Monotonic in-session license clock");
                    Check(!LicenseKey.Check(new string('x',20000)).Ok,"Oversized license rejected");
                    bool installRejected=false;try{LicenseKey.Install("not-a-license");}catch(InvalidOperationException){installRejected=true;}
                    Check(installRejected&&!File.Exists(LicenseKey.FilePath),"Invalid license not installed");
                    string fake = "TU9OVEFOQTJ8MTIzNDU2Nzg5MDEyfDAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxfFNUQU5EQVJE.ABCDEFGHIJKLMNOPQRST";
                    Check(LicenseKey.Extract("Key: " + fake + "\nExpires: tomorrow") == fake, "Key from whole message");
                    Check(!LicenseKey.Check(fake).Ok && !LicenseKey.Check("").Ok, "Invalid signatures rejected");
                    Check(!ActivationGate.CanEnter(new Settings()), "Missing license cannot enter dashboard");
                    var rejectedSettings = new Settings(); rejectedSettings.Key = "invalid";
                    Check(!ActivationGate.CanEnter(rejectedSettings), "Invalid license cannot enter dashboard");
                    Directory.CreateDirectory(Path.GetDirectoryName(LicenseKey.FilePath));
                    File.WriteAllText(LicenseKey.FilePath,"invalid");
                    Check(!ActivationGate.CanEnter(new Settings()),"Invalid saved file cannot enter dashboard");
                    File.Delete(LicenseKey.FilePath);
                    File.WriteAllText(Path.Combine(Cfg.Root,"launcher.cfg"),"key="+fake);
                    var stale=Settings.Load();
                    Check(stale.Key==""&&!ActivationGate.CanEnter(stale),"Settings cache cannot bypass required key");
                    var config = new Settings(); config.Ram = 4096; config.WindowWidth = 1600; config.WindowHeight = 900; config.Winter = true;
                    config.Save(); var again = Settings.Load();
                    Check(again.WindowWidth == 1600 && again.WindowHeight == 900 && again.Winter, "Settings round trip");
                    ModSync.VerifyPayload(); Check(true, "Montana and Fabric API present in executable");
                    string mods = Path.Combine(Cfg.GameDir, "mods"); ModSync.Sync(mods);
                    var bundled = ModSync.Bundled(); Check(bundled.Count >= 2, "Bundled mod inventory");
                    string montana = bundled.First(n => n.StartsWith("Montana", StringComparison.OrdinalIgnoreCase));
                    string installed = Path.Combine(mods, montana);
                    File.Copy(installed, Path.Combine(mods, "old-montana-version.jar")); ModSync.Sync(mods);
                    Check(!File.Exists(Path.Combine(mods, "old-montana-version.jar")) && Directory.GetFiles(Path.Combine(Cfg.Root, "backups"), "old-montana-version.jar", SearchOption.AllDirectories).Length == 1, "Duplicate mod moved to backup");
                    byte[] original = File.ReadAllBytes(installed); byte[] corruptedJarBytes = (byte[])original.Clone(); corruptedJarBytes[corruptedJarBytes.Length - 1] ^= 1; File.WriteAllBytes(installed, corruptedJarBytes);
                    ModSync.Sync(mods); Check(File.ReadAllBytes(installed).SequenceEqual(original), "Same-size corrupted mod restored");
                    ModSync.Off.Add(montana); ModSync.Sync(mods); Check(File.Exists(installed), "Required Montana cannot be disabled"); ModSync.Off.Clear();
                    Check(Artwork.Winter != null, "Minecraft-style snowy village background embedded");
                    using (var field = new GlowField()) using (var frame = new Bitmap(946, 578, System.Drawing.Imaging.PixelFormat.Format32bppPArgb)) using (var g = Graphics.FromImage(frame))
                    {
                        field.Layout(new RectangleF(32, 474, 320, 52), frame.Size, 1); var clock = System.Diagnostics.Stopwatch.StartNew();
                        for (int i = 0; i < 300; i++) { field.Step(1 / 60f); field.Draw(g, true, 1); }
                        Check(field.Active > 0, "Glow particles: " + (clock.Elapsed.TotalMilliseconds / 300).ToString("0.000") + " ms/frame CPU, " + field.Active + " active");
                        var glass = new GlassAnim(); glass.Step(1, true, false); clock.Restart();
                        using (var backdrop = Glass.Blur(frame)) for (int i = 0; i < 300; i++) Glass.Paint(g, new RectangleF(32, 474, 260, 52), 26, backdrop, glass, true, true, null);
                        Check(true, "Glass button: " + (clock.Elapsed.TotalMilliseconds / 300).ToString("0.000") + " ms per paint");
                    }
                    MainForm.CheckIconFont();
                    string activationImages = Path.Combine(Path.GetDirectoryName(Path.GetFullPath(log)), "ui-check"); Directory.CreateDirectory(activationImages);
                    using (var activation = new ActivationForm(new Settings()))
                    {
                        activation.Show(); Application.DoEvents();
                        using (var image = new Bitmap(activation.ClientSize.Width, activation.ClientSize.Height)) { activation.DrawToBitmap(image, activation.ClientRectangle); image.Save(Path.Combine(activationImages, "activation.png")); }
                        activation.CaptureInvalidState(); Application.DoEvents();
                        using (var image = new Bitmap(activation.ClientSize.Width, activation.ClientSize.Height)) { activation.DrawToBitmap(image, activation.ClientRectangle); image.Save(Path.Combine(activationImages, "activation-invalid.png")); }
                        activation.Close(); Check(true, "Render activation and rejection");
                    }
                    string nativeDir = Path.Combine(testRoot, "native-test"); Directory.CreateDirectory(nativeDir);
                    string jarA = Path.Combine(testRoot, "test.jar"); File.WriteAllText(jarA, "synthetic-native-jar");
                    string dllA = Path.Combine(nativeDir, "test.dll"); File.WriteAllText(dllA, "synthetic-dll");
                    var nativeJars = new System.Collections.Generic.List<string> { jarA };
                    NativeCache.Save(nativeJars, nativeDir); Check(NativeCache.Ready(nativeJars, nativeDir), "Native metadata cache hit");
                    File.Delete(dllA); Check(!NativeCache.Ready(nativeJars, nativeDir), "Missing native invalidates cache");
                    using (var form = new MainForm(false))
                    {
                        form.Size = new Size(1280, 800); form.Show(); Application.DoEvents();
                        string images = Path.Combine(Path.GetDirectoryName(Path.GetFullPath(log)), "ui-check"); Directory.CreateDirectory(images);
                        foreach (string page in new[] { "home", "versions" }) { form.CapturePage(page, Path.Combine(images, page + ".png")); Check(true, "Render " + page); }
                        foreach (int category in new[] { SettingsOverlay.Game, SettingsOverlay.Accs, SettingsOverlay.Launcher, SettingsOverlay.Storage })
                        {
                            var dialog = form.OpenSettings(category); form.PerformLayout();
                            using (var image = new Bitmap(form.ClientSize.Width, form.ClientSize.Height)) { form.DrawToBitmap(image, form.ClientRectangle); image.Save(Path.Combine(images, "settings-" + category + ".png")); }
                            dialog.Close(); Check(true, "Render settings " + category);
                        }
                        form.Size = form.MinimumSize; form.CapturePage("home", Path.Combine(images, "home-small.png"));
                        Check(true, "Minimum-size home render"); form.Close();
                    }
                    output.WriteLine("PASS ALL LOCAL TESTS. Live Microsoft sign-in and Minecraft startup require manual verification.");
                }
            }
            finally
            {
                Environment.SetEnvironmentVariable("MONTANA_TEST_ROOT", null);
                try { Directory.Delete(testRoot, true); } catch { }
            }
        }
    }
}
