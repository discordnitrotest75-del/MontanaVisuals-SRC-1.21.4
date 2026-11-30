using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.Security.Cryptography;
using System.Text;
using System.Windows.Forms;
using System.Xml;
using System.Reflection;
using System.Collections.Generic;
using System.Globalization;
using System.Threading;

namespace MontanaAdmin {
 static class Signing {
  internal const string Modulus = "3tEpsR4PI4U6NhyNeUQngeBkenZJ9URTZY9F1fQnTH7sfGH2vU7BvlY95wCbwyi+///qygsfcp2OHVuDrx/EKq8ie2IHM4CaV23TTzNii3DQtfEUDeArxIv+meAkzZtY6iJ46OGlIoP3qjPZKoqw0gnDHOfTw3/kjVMJ9pRKvCd2UQTMB2FuIPpGdY6+J18wMrhnXJw7Rbx2ojq3QtNoLHv/KiD4OfAJgqQ3J45qWyMgHGgmDCWkQf+OPmi11QC17LJnxeJYYcM9/f2DBdPGXN+w++WiDfs4rZM+joaSMwj0q+E8PfSmWOAl1e7ptPDQH+TmL+3mSEyGpLatsalI/Q==";
  internal const string Exponent = "AQAB";
  internal static RSACryptoServiceProvider Provider() {
   var p = new CspParameters(24); p.Flags = CspProviderFlags.CreateEphemeralKey;
   var r = new RSACryptoServiceProvider(2048, p); r.PersistKeyInCsp = false; return r;
  }
  internal static bool Matches(RSACryptoServiceProvider rsa) {
   var p = rsa.ExportParameters(false);
   return Convert.ToBase64String(p.Modulus) == Modulus && Convert.ToBase64String(p.Exponent) == Exponent;
  }
  internal static string B64(byte[] b) { return Convert.ToBase64String(b).TrimEnd('=').Replace('+','-').Replace('/','_'); }
  internal static string Issue(RSACryptoServiceProvider rsa, DateTime until, string tier) {
   if (tier != "STANDARD" && tier != "MEDIA") throw new ArgumentException("Неизвестный тип лицензии.");
   const long end=253402214400L;
   string text="MONTANA2|"+end.ToString(System.Globalization.CultureInfo.InvariantCulture)+"|"+Guid.NewGuid().ToString("N")+"|"+tier;
   byte[] payload = Encoding.UTF8.GetBytes(text), signature = rsa.SignData(payload,"SHA256");
   if (!rsa.VerifyData(payload,"SHA256",signature)) throw new CryptographicException("Самопроверка подписи не пройдена.");
   return B64(payload) + "." + B64(signature);
  }
  internal static int SelfTest(string log) {
   try { using (var r = Provider()) {
    if (Matches(r)) throw new Exception("Fixture unexpectedly matches production public key.");
    foreach (string tier in new string[]{"STANDARD","MEDIA"}) {
     string key = Issue(r, DateTime.UtcNow.AddDays(1), tier); var parts=key.Split('.');
     if (parts.Length!=2) throw new Exception("Token format");
     byte[] payload=Decode(parts[0]),sig=Decode(parts[1]);
     if (!r.VerifyData(payload,"SHA256",sig)) throw new Exception("Signature verification");
     if (!Encoding.UTF8.GetString(payload).EndsWith("|"+tier)) throw new Exception("Tier");
     sig[0]^=1; if(r.VerifyData(payload,"SHA256",sig)) throw new Exception("Tamper accepted");
    }
    bool rejected=false;string local=Encoding.UTF8.GetString(Decode(Issue(r,DateTime.UtcNow.AddDays(-1),"STANDARD").Split('.')[0]));if(!local.StartsWith("MONTANA2|253402214400|"))throw new Exception("Portable key format");
    rejected=false;try{Issue(r,DateTime.UtcNow.AddDays(1),"INVALID");}catch(ArgumentException){rejected=true;}if(!rejected)throw new Exception("Invalid tier accepted");
   } File.WriteAllText(log,"PASS: ephemeral fixture only; Standard/Media signing and verification; portable local format; tamper/tier rejection. No owner private key loaded.\r\n");return 0;
   }catch(Exception e){File.WriteAllText(log,"FAIL: "+e.Message);return 1;}
  }
  static byte[] Decode(string x){x=x.Replace('-','+').Replace('_','/');while(x.Length%4!=0)x+="=";return Convert.FromBase64String(x);}
 }
 class Header : Panel {
  Image art;
  public Header(){DoubleBuffered=true;try{using(var s=Assembly.GetExecutingAssembly().GetManifestResourceStream("Montana.AdminArt.jpg"))using(var b=Image.FromStream(s)){art=new Bitmap(b);}}catch{} }
  protected override void OnPaint(PaintEventArgs e){base.OnPaint(e);var g=e.Graphics;g.Clear(Color.FromArgb(17,23,33));
   if(art!=null){float z=Math.Max((float)Width/art.Width,(float)Height/art.Height);float w=art.Width*z,h=art.Height*z;g.DrawImage(art,(Width-w)/2,(Height-h)/2,w,h);}
   using(var b=new LinearGradientBrush(ClientRectangle,Color.FromArgb(240,13,18,26),Color.FromArgb(65,13,18,26),0f))g.FillRectangle(b,ClientRectangle);
   using(var f=new Font("Segoe UI",12,FontStyle.Bold))using(var b=new SolidBrush(Color.FromArgb(175,204,244)))g.DrawString("MONTANA / OWNER TOOLS",f,b,28,25);
   using(var f=new Font("Segoe UI",27,FontStyle.Bold))using(var b=new SolidBrush(Color.White))g.DrawString("Ключи активации",f,b,25,59);
   using(var f=new Font("Segoe UI",11))using(var b=new SolidBrush(Color.FromArgb(225,231,240)))g.DrawString("Локальные ключи · без сервера, HWID и срока",f,b,28,117);
  }
  protected override void Dispose(bool disposing){if(disposing&&art!=null)art.Dispose();base.Dispose(disposing);}
 }

 sealed class LicenseRecord {
  internal string Id,Recipient,Comment,Tier,Token;
  internal DateTime CreatedUtc,ExpiresUtc;
 }
 static class OwnerStore {
  internal static readonly string Root=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"Montana","OwnerTools");
  const int MaxBytes=16777216;
  static readonly byte[] Entropy=Encoding.UTF8.GetBytes("Montana.OwnerTools.v1.WindowsCurrentUser");
  internal static void Save(string root,string name,byte[] plain){
   if(plain==null||plain.Length>MaxBytes)throw new IOException("Локальные данные превышают допустимый размер.");
   Directory.CreateDirectory(root);byte[] encrypted=null;
   string target=Path.Combine(root,name),temp=target+"."+Guid.NewGuid().ToString("N")+".tmp";
   try{
    encrypted=ProtectedData.Protect(plain,Entropy,DataProtectionScope.CurrentUser);
    using(var file=new FileStream(temp,FileMode.CreateNew,FileAccess.Write,FileShare.None)){file.Write(encrypted,0,encrypted.Length);file.Flush(true);}
    if(File.Exists(target))File.Replace(temp,target,null);else File.Move(temp,target);
   }finally{if(encrypted!=null)Array.Clear(encrypted,0,encrypted.Length);if(File.Exists(temp))File.Delete(temp);}
  }
  internal static byte[] Load(string root,string name){
   string path=Path.Combine(root,name);var file=new FileInfo(path);
   if(!file.Exists)return null;
   if(file.Length<1||file.Length>MaxBytes+65536)throw new IOException("Повреждён или слишком велик файл локальных данных.");
   byte[] data=File.ReadAllBytes(path);try{return ProtectedData.Unprotect(data,Entropy,DataProtectionScope.CurrentUser);}finally{Array.Clear(data,0,data.Length);}
  }
  internal static XmlDocument Parse(byte[] data){
   var doc=new XmlDocument();doc.XmlResolver=null;
   var settings=new XmlReaderSettings{DtdProcessing=DtdProcessing.Prohibit,XmlResolver=null,MaxCharactersInDocument=MaxBytes};
   using(var mem=new MemoryStream(data,false))using(var reader=XmlReader.Create(mem,settings))doc.Load(reader);
   return doc;
  }
  internal static RSACryptoServiceProvider Import(byte[] data,bool production){
   if(data.Length>65536)throw new IOException("XML слишком большой.");
   var doc=Parse(data);var rsa=Signing.Provider();
   try{rsa.FromXmlString(doc.OuterXml);if(rsa.PublicOnly)throw new CryptographicException("Нужен приватный RSA-ключ, а не публичный.");if(production&&!Signing.Matches(rsa))throw new CryptographicException("Этот XML не соответствует публичному ключу Montana. Существующие лицензии не изменены.");return rsa;}
   catch{rsa.Dispose();throw;}
  }
  static void Field(XmlDocument doc,XmlElement node,string name,string value){var e=doc.CreateElement(name);e.InnerText=value??"";node.AppendChild(e);}
  internal static void SaveHistory(string root,List<LicenseRecord> records){
   if(records.Count>50000)throw new IOException("Достигнут лимит 50 000 записей. Сохрани архив истории перед дальнейшей выдачей.");
   var doc=new XmlDocument();var parent=doc.CreateElement("MontanaOwnerHistory");parent.SetAttribute("version","1");doc.AppendChild(parent);
   foreach(var r in records){var n=doc.CreateElement("License");parent.AppendChild(n);
    Field(doc,n,"Id",r.Id);Field(doc,n,"Recipient",r.Recipient);Field(doc,n,"Comment",r.Comment);Field(doc,n,"Tier",r.Tier);Field(doc,n,"Token",r.Token);
    Field(doc,n,"CreatedUtc",r.CreatedUtc.ToString("o",CultureInfo.InvariantCulture));Field(doc,n,"ExpiresUtc",r.ExpiresUtc.ToString("o",CultureInfo.InvariantCulture));
   }
   byte[] plain=Encoding.UTF8.GetBytes(doc.OuterXml);try{Save(root,"history.dpapi",plain);}finally{Array.Clear(plain,0,plain.Length);}
  }
  static string Value(XmlNode n,string field,int max){var child=n.SelectSingleNode(field);if(child==null||child.InnerText.Length>max)throw new IOException("Повреждена запись истории: "+field);return child.InnerText;}
  internal static List<LicenseRecord> LoadHistory(string root){
   var list=new List<LicenseRecord>();byte[] plain=Load(root,"history.dpapi");if(plain==null)return list;
   try{var doc=Parse(plain);if(doc.DocumentElement==null||doc.DocumentElement.Name!="MontanaOwnerHistory"||doc.DocumentElement.GetAttribute("version")!="1")throw new IOException("Неизвестный формат истории.");
    foreach(XmlNode n in doc.DocumentElement.ChildNodes){if(n.NodeType!=XmlNodeType.Element)continue;if(n.Name!="License"||list.Count>=50000)throw new IOException("Некорректная история.");
     var r=new LicenseRecord{Id=Value(n,"Id",64),Recipient=Value(n,"Recipient",120),Comment=Value(n,"Comment",500),Tier=Value(n,"Tier",16),Token=Value(n,"Token",8192)};
     r.CreatedUtc=DateTime.ParseExact(Value(n,"CreatedUtc",64),"o",CultureInfo.InvariantCulture,DateTimeStyles.RoundtripKind).ToUniversalTime();
     r.ExpiresUtc=DateTime.ParseExact(Value(n,"ExpiresUtc",64),"o",CultureInfo.InvariantCulture,DateTimeStyles.RoundtripKind).ToUniversalTime();
     if(r.Tier!="STANDARD"&&r.Tier!="MEDIA")throw new IOException("Неизвестный тип лицензии в истории.");list.Add(r);
    }return list;
   }finally{Array.Clear(plain,0,plain.Length);}
  }
  internal static string SelfTest(){
   string dir=Path.Combine(Path.GetTempPath(),"Montana-owner-test-"+Guid.NewGuid().ToString("N"));int checks=0;
   try{
    byte[] plain=Encoding.UTF8.GetBytes("ephemeral fixture: not an owner key");Save(dir,"sample.dpapi",plain);var back=Load(dir,"sample.dpapi");if(Encoding.UTF8.GetString(back)!=Encoding.UTF8.GetString(plain))throw new Exception("DPAPI roundtrip");checks++;
    if(Encoding.UTF8.GetString(File.ReadAllBytes(Path.Combine(dir,"sample.dpapi"))).Contains("ephemeral fixture"))throw new Exception("Plaintext at rest");checks++;
    Save(dir,"sample.dpapi",Encoding.UTF8.GetBytes("replacement"));if(Encoding.UTF8.GetString(Load(dir,"sample.dpapi"))!="replacement")throw new Exception("Atomic replacement");checks++;
    var list=new List<LicenseRecord>();list.Add(new LicenseRecord{Id=Guid.NewGuid().ToString("N"),Recipient="Тест & <ник>",Comment="Комментарий: 🏔",Tier="STANDARD",Token="fixture.only",CreatedUtc=DateTime.UtcNow,ExpiresUtc=DateTime.UtcNow.AddDays(30)});
    SaveHistory(dir,list);var loaded=LoadHistory(dir);if(loaded.Count!=1||loaded[0].Recipient!=list[0].Recipient||loaded[0].Comment!=list[0].Comment||loaded[0].Token!="fixture.only"||loaded[0].ExpiresUtc!=list[0].ExpiresUtc)throw new Exception("History roundtrip");checks++;
    list.Add(new LicenseRecord{Id=Guid.NewGuid().ToString("N"),Recipient="Другой",Comment="",Tier="MEDIA",Token="second.fixture",CreatedUtc=DateTime.UtcNow,ExpiresUtc=DateTime.UtcNow.AddDays(1)});SaveHistory(dir,list);if(LoadHistory(dir).Count!=2)throw new Exception("History append");checks++;
    using(var fixture=Signing.Provider()){byte[] xml=Encoding.UTF8.GetBytes(fixture.ToXmlString(true));try{Save(dir,"owner-key.dpapi",xml);using(var restored=Import(Load(dir,"owner-key.dpapi"),false)){byte[] msg=Encoding.UTF8.GetBytes("test");if(!fixture.VerifyData(msg,"SHA256",restored.SignData(msg,"SHA256")))throw new Exception("Private key restore");checks++;}
     bool rejected=false;try{using(var ignored=Import(xml,true)){} }catch(CryptographicException){rejected=true;}if(!rejected)throw new Exception("Foreign key accepted");checks++;
    }finally{Array.Clear(xml,0,xml.Length);}}
    var damaged=File.ReadAllBytes(Path.Combine(dir,"sample.dpapi"));damaged[damaged.Length/2]^=1;File.WriteAllBytes(Path.Combine(dir,"sample.dpapi"),damaged);bool bad=false;try{Load(dir,"sample.dpapi");}catch(CryptographicException){bad=true;}if(!bad)throw new Exception("Damaged DPAPI accepted");checks++;
    bad=false;try{Parse(Encoding.UTF8.GetBytes("<!DOCTYPE x [<!ENTITY y SYSTEM 'file:///C:/not-a-real-file'>]><x>&y;</x>"));}catch(XmlException){bad=true;}if(!bad)throw new Exception("DTD accepted");checks++;
    return "PASS: owner-store checks="+checks+"; isolated temporary fixtures only; no production owner key loaded.\r\n";
   }finally{if(Directory.Exists(dir))Directory.Delete(dir,true);}
  }
 }
 class AdminForm : Form {
  RSACryptoServiceProvider signer;
  readonly List<LicenseRecord> records=new List<LicenseRecord>();bool historyReady;
  Label keyState,summary,notice,dateHint,historyCount;TextBox token,recipient,comment,search,historyToken;ComboBox tier;
  DateTimePicker expiryDate,expiryTime;Button create,copy,forget,historyCopy;Panel left,right;Header header;DataGridView grid;TabControl tabs;
  Color bg=Color.FromArgb(12,16,27),card=Color.FromArgb(22,27,35),text=Color.FromArgb(242,244,248),dim=Color.FromArgb(161,172,190),accent=Color.FromArgb(154,168,198);
  public AdminForm(){Text="Montana Admin — выдача и история ключей";StartPosition=FormStartPosition.CenterScreen;MinimumSize=new Size(940,640);ClientSize=new Size(1100,850);BackColor=bg;ForeColor=text;Font=new Font("Segoe UI",10);AutoScaleMode=AutoScaleMode.Dpi;
   try{Icon=Icon.ExtractAssociatedIcon(Application.ExecutablePath);}catch{}
   var root=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=1,RowCount=3,Padding=new Padding(0),Margin=new Padding(0)};
   root.RowStyles.Add(new RowStyle(SizeType.Absolute,176));root.RowStyles.Add(new RowStyle(SizeType.Percent,100));root.RowStyles.Add(new RowStyle(SizeType.Absolute,50));Controls.Add(root);
   header=new Header{Dock=DockStyle.Fill,Margin=new Padding(0)};root.Controls.Add(header,0,0);
   var social=new LinkLabel{Text="t.me/montanavisuals",AutoSize=true,Left=30,Top=148,BackColor=Color.Transparent,LinkColor=Color.White,ActiveLinkColor=Color.FromArgb(200,215,240),VisitedLinkColor=Color.White};
   social.LinkClicked+=(o,e)=>{try{System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo("https://t.me/montanavisuals"){UseShellExecute=true});}catch(Exception ex){Error("Не удалось открыть Telegram: "+ex.Message);}};header.Controls.Add(social);
   tabs=new TabControl{Dock=DockStyle.Fill,Padding=new Point(22,8),Margin=new Padding(20,8,20,4)};root.Controls.Add(tabs,0,1);
   var issuePage=new TabPage("Выдать ключ"){BackColor=bg,AutoScroll=true};var historyPage=new TabPage("История выдачи"){BackColor=bg};tabs.TabPages.Add(issuePage);tabs.TabPages.Add(historyPage);
   var tabIcons=new ImageList{ImageSize=new Size(20,20),ColorDepth=ColorDepth.Depth32Bit};tabIcons.Images.Add("key",SmallIcon("key",text));tabIcons.Images.Add("history",SmallIcon("history",text));tabs.ImageList=tabIcons;tabs.DrawMode=TabDrawMode.OwnerDrawFixed;tabs.SizeMode=TabSizeMode.Fixed;tabs.ItemSize=new Size(175,38);
   tabs.DrawItem+=(sender,e)=>{var r=e.Bounds;bool on=e.Index==tabs.SelectedIndex;using(var brush=new SolidBrush(on?card:bg))e.Graphics.FillRectangle(brush,r);e.Graphics.DrawImage(tabIcons.Images[e.Index],r.Left+10,r.Top+(r.Height-20)/2,20,20);TextRenderer.DrawText(e.Graphics,tabs.TabPages[e.Index].Text,tabs.Font,new Rectangle(r.Left+39,r.Top,r.Width-44,r.Height),on?text:dim,TextFormatFlags.Left|TextFormatFlags.VerticalCenter|TextFormatFlags.EndEllipsis);if(on)using(var pen=new Pen(accent,2))e.Graphics.DrawLine(pen,r.Left+6,r.Bottom-2,r.Right-6,r.Bottom-2);};issuePage.ImageKey="key";historyPage.ImageKey="history";FormClosed+=(o,e)=>tabIcons.Dispose();
   var cards=new TableLayoutPanel{Dock=DockStyle.Top,Height=590,ColumnCount=2,RowCount=1,Padding=new Padding(0)};cards.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,50));cards.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,50));issuePage.Controls.Add(cards);
   left=new Panel{BackColor=card,Dock=DockStyle.Fill,Margin=new Padding(0,0,10,0)};right=new Panel{BackColor=card,Dock=DockStyle.Fill,Margin=new Padding(10,0,0,0)};cards.Controls.Add(left,0,0);cards.Controls.Add(right,1,0);
   AddLabel(left,"1. Ключ владельца",20,14,380,26,13,true);
   keyState=AddLabel(left,"Проверка сохранённого ключа…",20,46,380,38,10,false);
   var load=AddButton(left,"Импортировать XML и запомнить",20,90,380,36,false);load.Click+=LoadKey;
   forget=AddButton(left,"Забыть сохранённый ключ",20,134,380,32,false);forget.Click+=ForgetKey;
   AddLabel(left,"2. Получатель и тип ключа",20,181,380,27,13,true);
   AddLabel(left,"Кому выдать (ник / @Discord)",20,216,380,23,10,false);
   recipient=Input(left,20,244,380,29,false);recipient.MaxLength=120;
   AddLabel(left,"Тип лицензии",20,284,380,22,10,false);
   tier=new ComboBox{DropDownStyle=ComboBoxStyle.DropDownList,Font=new Font("Segoe UI",11)};tier.Items.AddRange(new object[]{"Standard","Media"});tier.SelectedIndex=0;tier.SetBounds(20,311,380,30);left.Controls.Add(tier);
   AddLabel(left,"Без срока · поля даты отключены",20,352,380,22,10,false);
   var dateRow=new TableLayoutPanel{Left=20,Top=380,Width=380,Height=34,ColumnCount=2,RowCount=1,Margin=new Padding(0)};dateRow.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,65));dateRow.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,35));left.Controls.Add(dateRow);
   expiryDate=new DateTimePicker{Format=DateTimePickerFormat.Custom,CustomFormat="dd MMMM yyyy",MinDate=DateTime.Today,MaxDate=DateTime.Today.AddYears(10),Value=DateTime.Today.AddDays(30),Dock=DockStyle.Fill};
   expiryTime=new DateTimePicker{Format=DateTimePickerFormat.Custom,CustomFormat="HH:mm",ShowUpDown=true,Value=DateTime.Now,Dock=DockStyle.Fill};dateRow.Controls.Add(expiryDate,0,0);dateRow.Controls.Add(expiryTime,1,0);
   var quick=new TableLayoutPanel{Left=20,Top=424,Width=380,Height=34,ColumnCount=5,RowCount=1};left.Controls.Add(quick);
   string[] labels={"1 день","7 дней","30 дней","90 дней","Год"};int[] days={1,7,30,90,365};
   for(int i=0;i<5;i++){quick.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,20));int period=days[i];var b=AddButton(quick,labels[i],0,0,68,30,false);b.Font=new Font("Segoe UI",9);b.Dock=DockStyle.Fill;b.Margin=new Padding(2,0,2,0);quick.SetCellPosition(b,new TableLayoutPanelCellPosition(i,0));b.Click+=(o,e)=>{var until=DateTime.Now.AddDays(period);expiryDate.Value=until;expiryTime.Value=until;UpdateDateHint();};}
   dateRow.Enabled=false;quick.Enabled=false;
   dateHint=AddLabel(left,"",20,470,380,46,9,false);expiryDate.ValueChanged+=(o,e)=>UpdateDateHint();expiryTime.ValueChanged+=(o,e)=>UpdateDateHint();UpdateDateHint();
   create=AddButton(left,"Создать и записать в историю",20,534,380,40,true);create.Enabled=false;create.Click+=Generate;
   AddLabel(right,"3. Комментарий и готовый ключ",20,14,380,27,13,true);
   AddLabel(right,"Заметка о выдаче (необязательно)",20,53,380,23,10,false);
   comment=Input(right,20,84,380,72,true);comment.MaxLength=500;
   AddLabel(right,"Подписанный ключ без HWID и сервера.\nЛокальная активация без срока.",20,163,380,48,10,false);
   token=Input(right,20,223,380,176,true);token.ReadOnly=true;token.Font=new Font("Consolas",10);
   summary=AddLabel(right,"История доступна во второй вкладке.\nКлюч не привязан к компьютеру; проверка локальная.",20,416,380,70,10,false);
   copy=AddButton(right,"Скопировать ключ",20,534,380,40,false);copy.Enabled=false;copy.Click+=(o,e)=>CopyToken(token.Text);
   left.Resize+=(o,e)=>Fit(left);right.Resize+=(o,e)=>Fit(right);
   BuildHistory(historyPage);
   notice=AddLabel(root,"Локальное хранение: шифрование Windows для текущего пользователя. Не передавай админку и приватный XML игрокам.",0,0,900,46,9,false);notice.Dock=DockStyle.Fill;notice.Padding=new Padding(22,6,22,0);root.SetCellPosition(notice,new TableLayoutPanelCellPosition(0,2));
   Shown+=(o,e)=>{Fit(left);Fit(right);LoadLocal();};FormClosed+=(o,e)=>{if(signer!=null)signer.Dispose();};
   var area=Screen.FromControl(this).WorkingArea;Size=new Size(Math.Min(Width,area.Width),Math.Min(Height,area.Height));
  }
  void Fit(Panel panel){foreach(Control c in panel.Controls)c.Width=Math.Max(100,panel.ClientSize.Width-40);}
  TextBox Input(Control p,int x,int y,int w,int h,bool multiline){var box=new TextBox{Multiline=multiline,ScrollBars=multiline?ScrollBars.Vertical:ScrollBars.None,BackColor=bg,ForeColor=text,BorderStyle=BorderStyle.FixedSingle,Font=new Font("Segoe UI",11)};box.SetBounds(x,y,w,h);p.Controls.Add(box);return box;}
  Label AddLabel(Control p,string t,int x,int y,int w,int h,float size,bool bold){var l=new Label{Text=t,ForeColor=bold?text:dim,Font=new Font("Segoe UI",size,bold?FontStyle.Bold:FontStyle.Regular),AutoSize=false};l.SetBounds(x,y,w,h);p.Controls.Add(l);return l;}
  Button AddButton(Control p,string t,int x,int y,int w,int h,bool primary){var b=new Button{Text=t,FlatStyle=FlatStyle.Flat,BackColor=primary?accent:Color.FromArgb(38,49,66),ForeColor=primary?bg:text,Font=new Font("Segoe UI",10,FontStyle.Bold),Cursor=Cursors.Hand};b.FlatAppearance.BorderSize=0;
   if(w>=180){string kind=t.Contains("Скоп")?"copy":t.Contains("Забыть")?"trash":t.Contains("Импорт")?"import":t.Contains("Создать")?"key":t.Contains("истор")?"history":"action";b.Image=SmallIcon(kind,primary?bg:text);b.ImageAlign=ContentAlignment.MiddleLeft;b.TextImageRelation=TextImageRelation.ImageBeforeText;b.Padding=new Padding(10,0,10,0);b.Disposed+=(sender,e)=>{if(b.Image!=null)b.Image.Dispose();};}
   b.SetBounds(x,y,w,h);p.Controls.Add(b);return b;}
  static Bitmap SmallIcon(string kind,Color color){var image=new Bitmap(20,20);using(var g=Graphics.FromImage(image))using(var p=new Pen(color,1.7f)){g.SmoothingMode=SmoothingMode.AntiAlias;p.StartCap=LineCap.Round;p.EndCap=LineCap.Round;
   if(kind=="copy"){g.DrawRectangle(p,7,6,9,11);g.DrawLines(p,new[]{new Point(4,13),new Point(3,13),new Point(3,3),new Point(12,3)});}
   else if(kind=="key"){g.DrawEllipse(p,2,2,7,7);g.DrawLine(p,8,8,17,17);g.DrawLine(p,12,12,15,9);g.DrawLine(p,15,15,18,12);}
   else if(kind=="trash"){g.DrawLine(p,4,5,16,5);g.DrawLine(p,7,2,13,2);g.DrawLines(p,new[]{new Point(5,8),new Point(6,17),new Point(14,17),new Point(15,8)});}
   else if(kind=="history"){g.DrawEllipse(p,3,3,14,14);g.DrawLine(p,10,6,10,10);g.DrawLine(p,10,10,14,12);}
   else if(kind=="import"){g.DrawLines(p,new[]{new Point(3,9),new Point(3,17),new Point(17,17),new Point(17,9)});g.DrawLine(p,10,2,10,12);g.DrawLine(p,6,8,10,12);g.DrawLine(p,10,12,14,8);}
   else{g.DrawEllipse(p,3,3,14,14);g.DrawLines(p,new[]{new Point(6,10),new Point(9,13),new Point(14,7)});}
  }return image;}
  void Error(string message){MessageBox.Show(this,message,"Montana Admin",MessageBoxButtons.OK,MessageBoxIcon.Warning);}
  DateTime Expiry(){DateTime local=DateTime.SpecifyKind(expiryDate.Value.Date.Add(expiryTime.Value.TimeOfDay).AddSeconds(-expiryTime.Value.Second).AddMilliseconds(-expiryTime.Value.Millisecond),DateTimeKind.Local);if(TimeZoneInfo.Local.IsInvalidTime(local)||TimeZoneInfo.Local.IsAmbiguousTime(local))throw new ArgumentException("Выбрано неоднозначное время перевода часов. Выбери другой час.");return local;}
  void UpdateDateHint(){if(dateHint!=null)dateHint.Text="Без срока и HWID. Сервер для ключа не нужен.";}
  void LoadLocal(){
   try{records.AddRange(OwnerStore.LoadHistory(OwnerStore.Root));historyReady=true;}
   catch(Exception ex){historyReady=false;Error("Не удалось прочитать историю. Выдача отключена, чтобы не затереть записи.\nСохрани резервную копию папки данных и восстанови history.dpapi.\n"+ex.Message);}
   RefreshHistory();byte[] xml=null;
   try{xml=OwnerStore.Load(OwnerStore.Root,"owner-key.dpapi");if(xml!=null){signer=OwnerStore.Import(xml,true);keyState.Text="Ключ восстановлен автоматически.\nЗашифрован для твоего пользователя Windows.";keyState.ForeColor=Color.FromArgb(143,218,178);}else keyState.Text="Импортируй приватный XML один раз.\nПри следующих запусках он загрузится сам.";}
   catch(Exception ex){keyState.Text="Сохранённый ключ недоступен. Импортируй исходный XML заново.";Error("Автозагрузка ключа не удалась. Это возможно при смене пользователя или повреждении файла.\n"+ex.Message);}
   finally{if(xml!=null)Array.Clear(xml,0,xml.Length);create.Enabled=signer!=null&&historyReady;forget.Enabled=signer!=null||File.Exists(Path.Combine(OwnerStore.Root,"owner-key.dpapi"));}
  }
  void LoadKey(object sender,EventArgs e){using(var d=new OpenFileDialog{Title="Приватный XML владельца — импорт один раз",Filter="RSA XML (*.xml)|*.xml",CheckFileExists=true}){
   if(d.ShowDialog(this)!=DialogResult.OK)return;RSACryptoServiceProvider next=null;byte[] xml=null;
   try{if(new FileInfo(d.FileName).Length>65536)throw new IOException("XML слишком большой.");xml=File.ReadAllBytes(d.FileName);next=OwnerStore.Import(xml,true);OwnerStore.Save(OwnerStore.Root,"owner-key.dpapi",xml);
    if(signer!=null)signer.Dispose();signer=next;next=null;keyState.Text="Ключ сохранён. Повторный импорт не нужен.\nШифрование Windows / текущий пользователь.";keyState.ForeColor=Color.FromArgb(143,218,178);create.Enabled=historyReady;forget.Enabled=true;
   }catch(Exception ex){Error("Не удалось импортировать и сохранить ключ.\n"+ex.Message);}finally{if(next!=null)next.Dispose();if(xml!=null)Array.Clear(xml,0,xml.Length);}
  }}
  void ForgetKey(object sender,EventArgs e){if(MessageBox.Show(this,"Удалить сохранённый ключ с этого компьютера?\nИстория останется. Для новой выдачи потребуется исходный приватный XML.","Забыть ключ",MessageBoxButtons.YesNo,MessageBoxIcon.Question)!=DialogResult.Yes)return;
   try{string file=Path.Combine(OwnerStore.Root,"owner-key.dpapi");if(File.Exists(file))File.Delete(file);if(signer!=null){signer.Dispose();signer=null;}create.Enabled=false;forget.Enabled=false;keyState.Text="Ключ удалён из локального хранилища.\nИстория выдачи сохранена.";}catch(Exception ex){Error("Не удалось удалить сохранённый ключ.\n"+ex.Message);}
  }
  void Generate(object sender,EventArgs e){try{
   if(!historyReady)throw new Exception("История недоступна. Новая выдача отключена для сохранности данных.");if(signer==null||!Signing.Matches(signer))throw new Exception("Сначала импортируй подходящий приватный ключ.");
   string who=recipient.Text.Trim();if(who.Length==0){recipient.Focus();throw new Exception("Укажи получателя: ник, имя или @Discord.");}
   var until=new DateTime(9999,12,31,0,0,0,DateTimeKind.Utc);string t=tier.SelectedIndex==1?"MEDIA":"STANDARD";string issued=Signing.Issue(signer,until,t);
   var record=new LicenseRecord{Id=Guid.NewGuid().ToString("N"),Recipient=who,Comment=comment.Text.Trim(),Tier=t,Token=issued,CreatedUtc=DateTime.UtcNow,ExpiresUtc=until.ToUniversalTime()};
   var next=new List<LicenseRecord>(records);next.Add(record);OwnerStore.SaveHistory(OwnerStore.Root,next);records.Add(record);
   token.Text=issued;copy.Enabled=true;summary.Text="Получатель: "+who+"\n"+tier.Text+" · активировать до "+until.ToString("dd.MM.yyyy HH:mm")+"\nСохранено в истории; подпись проверена.";RefreshHistory();
  }catch(Exception ex){Error("Новая выдача не завершена.\n"+ex.Message);}}
  void CopyToken(string value){if(string.IsNullOrEmpty(value))return;try{Clipboard.SetDataObject(value,true,8,50);}catch(Exception ex){Error("Буфер обмена занят. Попробуй снова.\n"+ex.Message);}}
  void BuildHistory(TabPage page){
   var layout=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=1,RowCount=4,Padding=new Padding(12)};layout.RowStyles.Add(new RowStyle(SizeType.Absolute,38));layout.RowStyles.Add(new RowStyle(SizeType.Percent,100));layout.RowStyles.Add(new RowStyle(SizeType.Absolute,78));layout.RowStyles.Add(new RowStyle(SizeType.Absolute,42));page.Controls.Add(layout);
   search=new TextBox{Dock=DockStyle.Fill,BackColor=card,ForeColor=text,Font=new Font("Segoe UI",11)};search.AccessibleName="Поиск по получателю, заметке, типу и датам";layout.Controls.Add(search,0,0);search.TextChanged+=(o,e)=>RefreshHistory();
   grid=new DataGridView{Dock=DockStyle.Fill,ReadOnly=true,AllowUserToAddRows=false,AllowUserToDeleteRows=false,AllowUserToResizeRows=false,MultiSelect=false,SelectionMode=DataGridViewSelectionMode.FullRowSelect,AutoSizeColumnsMode=DataGridViewAutoSizeColumnsMode.Fill,RowHeadersVisible=false,BackgroundColor=bg,BorderStyle=BorderStyle.None,EnableHeadersVisualStyles=false};
   grid.DefaultCellStyle.BackColor=card;grid.DefaultCellStyle.ForeColor=text;grid.DefaultCellStyle.SelectionBackColor=Color.FromArgb(55,72,104);grid.DefaultCellStyle.SelectionForeColor=Color.White;grid.DefaultCellStyle.WrapMode=DataGridViewTriState.False;grid.ColumnHeadersDefaultCellStyle.BackColor=Color.FromArgb(30,39,55);grid.ColumnHeadersDefaultCellStyle.ForeColor=text;grid.ColumnHeadersHeight=36;grid.RowTemplate.Height=32;
   foreach(string title in new string[]{"Создан (местное)","Кому","Тип","Действует до","Срок","Комментарий"})grid.Columns.Add("c"+grid.Columns.Count,title);
   grid.Columns[0].FillWeight=130;grid.Columns[1].FillWeight=120;grid.Columns[2].FillWeight=65;grid.Columns[3].FillWeight=130;grid.Columns[4].FillWeight=80;grid.Columns[5].FillWeight=140;
   grid.Columns[0].ValueType=typeof(DateTime);grid.Columns[0].DefaultCellStyle.Format="dd.MM.yyyy HH:mm";grid.Columns[3].ValueType=typeof(DateTime);grid.Columns[3].DefaultCellStyle.Format="dd.MM.yyyy HH:mm";
   layout.Controls.Add(grid,0,1);grid.SelectionChanged+=(o,e)=>SelectHistory();grid.CellDoubleClick+=(o,e)=>{if(e.RowIndex>=0)CopySelected();};
   historyToken=new TextBox{Dock=DockStyle.Fill,Multiline=true,ReadOnly=true,ScrollBars=ScrollBars.Vertical,BackColor=bg,ForeColor=text,Font=new Font("Consolas",9)};layout.Controls.Add(historyToken,0,2);
   var bottom=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=3,RowCount=1};bottom.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));bottom.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,185));bottom.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,155));layout.Controls.Add(bottom,0,3);
   historyCount=AddLabel(bottom,"Поиск: получатель, заметка, тип, дата",0,0,300,38,9,false);historyCount.Dock=DockStyle.Fill;bottom.SetCellPosition(historyCount,new TableLayoutPanelCellPosition(0,0));
   historyCopy=AddButton(bottom,"Скопировать ключ",0,0,180,34,false);historyCopy.Dock=DockStyle.Fill;historyCopy.Enabled=false;bottom.SetCellPosition(historyCopy,new TableLayoutPanelCellPosition(1,0));historyCopy.Click+=(o,e)=>CopySelected();
   var folder=AddButton(bottom,"Папка данных",0,0,150,34,false);folder.Dock=DockStyle.Fill;bottom.SetCellPosition(folder,new TableLayoutPanelCellPosition(2,0));folder.Click+=(o,e)=>{try{Directory.CreateDirectory(OwnerStore.Root);System.Diagnostics.Process.Start("explorer.exe",OwnerStore.Root);}catch(Exception ex){Error(ex.Message);}};
   tabs.SelectedIndexChanged+=(o,e)=>{if(tabs.SelectedIndex==1)RefreshHistory();};
  }
  void RefreshHistory(){if(grid==null)return;string query=search==null?"":search.Text.Trim();grid.Rows.Clear();
   for(int i=records.Count-1;i>=0;i--){var r=records[i];string created=r.CreatedUtc.ToLocalTime().ToString("dd.MM.yyyy HH:mm"),end=r.ExpiresUtc.ToLocalTime().ToString("dd.MM.yyyy HH:mm");
    if(query.Length>0&&(r.Recipient+" "+r.Comment+" "+r.Tier+" "+created+" "+end).IndexOf(query,StringComparison.OrdinalIgnoreCase)<0)continue;
    int index=grid.Rows.Add(r.CreatedUtc.ToLocalTime(),r.Recipient,r.Tier,r.ExpiresUtc.ToLocalTime(),r.ExpiresUtc>DateTime.UtcNow?"Действует":"Истёк",r.Comment);grid.Rows[index].Tag=r;
   }
   if(historyCount!=null)historyCount.Text="Записей: "+grid.Rows.Count+" / "+records.Count+" · поиск по нику / дате";SelectHistory();
  }
  void SelectHistory(){if(historyToken==null||historyCopy==null)return;var row=grid.CurrentRow;var record=row==null?null:row.Tag as LicenseRecord;historyToken.Text=record==null?"":record.Token;historyCopy.Enabled=record!=null;}
  void CopySelected(){var row=grid.CurrentRow;if(row!=null){var record=row.Tag as LicenseRecord;if(record!=null)CopyToken(record.Token);}}
 }
 static class Program {
  [STAThread] static int Main(string[] args){
   if(args.Length==2&&args[0]=="--self-test"){
    int code=Signing.SelfTest(args[1]);if(code!=0)return code;
    try{File.AppendAllText(args[1],OwnerStore.SelfTest());return 0;}catch(Exception ex){File.AppendAllText(args[1],"FAIL owner-store: "+ex.Message+"\r\n");return 1;}
   }
   Application.EnableVisualStyles();Application.SetCompatibleTextRenderingDefault(false);
   bool owns;string user=System.Security.Principal.WindowsIdentity.GetCurrent().User.Value;
   using(var mutex=new Mutex(true,"Local\\MontanaOwnerTools-"+user,out owns)){
    if(!owns){MessageBox.Show("Montana Admin уже открыта. Используй первое окно, чтобы история не перезаписывалась.","Montana Admin",MessageBoxButtons.OK,MessageBoxIcon.Information);return 0;}
    try{Application.Run(new AdminForm());}finally{mutex.ReleaseMutex();}
   }return 0;
  }
 }
}
