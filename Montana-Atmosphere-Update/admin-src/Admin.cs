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
 // Black / white header: monochrome wallpaper fading into black, pixel title, page switcher.
 class Header : Panel {
  Image art;float intro;readonly Tween fade;
  public Header(){DoubleBuffered=true;SetStyle(ControlStyles.ResizeRedraw,true);try{using(var s=Assembly.GetExecutingAssembly().GetManifestResourceStream("Montana.AdminArt.jpg"))using(var b=Image.FromStream(s)){art=new Bitmap(b);}}catch{}
   fade=new Tween(dt=>{intro=Math.Min(1f,intro+dt/0.45f);Invalidate();return intro<1f;});}
  protected override void OnHandleCreated(EventArgs e){base.OnHandleCreated(e);fade.Start();}
  protected override void OnPaint(PaintEventArgs e){var g=e.Graphics;g.Clear(Pal.Bg);
   if(art!=null){float z=Math.Max((float)Width/art.Width,(float)Height/art.Height);float w=art.Width*z,h=art.Height*z;
    g.InterpolationMode=InterpolationMode.HighQualityBicubic;
    float ease=1f-(1f-intro)*(1f-intro);
    using(var ia=new System.Drawing.Imaging.ImageAttributes()){var cm=new System.Drawing.Imaging.ColorMatrix();cm.Matrix33=ease;ia.SetColorMatrix(cm);
     g.DrawImage(art,new Rectangle((int)((Width-w)/2),(int)((Height-h)/2+(1f-ease)*8f),(int)w,(int)h),0,0,art.Width,art.Height,GraphicsUnit.Pixel,ia);}}
   var full=new Rectangle(0,0,Math.Max(1,Width),Math.Max(1,Height));
   using(var b=new LinearGradientBrush(full,Color.FromArgb(250,0,0,0),Color.FromArgb(40,0,0,0),0f)){var blend=new ColorBlend();blend.Colors=new[]{Color.FromArgb(252,0,0,0),Color.FromArgb(215,0,0,0),Color.FromArgb(40,0,0,0)};blend.Positions=new[]{0f,0.45f,1f};b.InterpolationColors=blend;g.FillRectangle(b,full);}
   using(var b=new LinearGradientBrush(full,Color.FromArgb(0,0,0,0),Color.FromArgb(255,0,0,0),90f)){var blend=new ColorBlend();blend.Colors=new[]{Color.FromArgb(0,0,0,0),Color.FromArgb(0,0,0,0),Color.FromArgb(255,0,0,0)};blend.Positions=new[]{0f,0.6f,1f};b.InterpolationColors=blend;g.FillRectangle(b,full);}
   PxIcons.Draw(g,"logo",Color.White,new RectangleF(28,22,18,18),2);
   Px.Draw(g,"MONTANA",2,Color.White,new RectangleF(54,22,200,18),StringAlignment.Near);
   Px.Draw(g,"OWNER",2,Pal.Dim,new RectangleF(54+Px.Measure("MONTANA",2)+12,22,120,18),StringAlignment.Near);
   Px.Draw(g,"Ключи активации",5,Color.White,new RectangleF(28,54,Math.Max(10,Width-56),40),StringAlignment.Near);
   TextRenderer.DrawText(g,"Локально · без сервера, HWID и срока",Font,new Point(26,100),Pal.Dim,TextFormatFlags.NoPadding);
   using(var pen=new Pen(Pal.Line))g.DrawLine(pen,0,Height-1,Width,Height-1);
  }
  protected override void Dispose(bool disposing){if(disposing){fade.Dispose();if(art!=null)art.Dispose();}base.Dispose(disposing);}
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
  Color bg=Pal.Bg,card=Pal.Card,text=Pal.Text,dim=Pal.Sub;
  public AdminForm(){Text="Montana Admin — выдача и история ключей";StartPosition=FormStartPosition.CenterScreen;MinimumSize=new Size(940,640);ClientSize=new Size(1100,720);BackColor=bg;ForeColor=text;Font=new Font("Segoe UI",10);AutoScaleMode=AutoScaleMode.Dpi;DoubleBuffered=true;
   try{Icon=Icon.ExtractAssociatedIcon(Application.ExecutablePath);}catch{}
   var root=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=1,RowCount=3,Padding=new Padding(0),Margin=new Padding(0),BackColor=bg};
   root.RowStyles.Add(new RowStyle(SizeType.Absolute,176));root.RowStyles.Add(new RowStyle(SizeType.Percent,100));root.RowStyles.Add(new RowStyle(SizeType.Absolute,40));Controls.Add(root);
   header=new Header{Dock=DockStyle.Fill,Margin=new Padding(0)};root.Controls.Add(header,0,0);
   var social=new LinkLabel{Text="t.me/montanavisuals",AutoSize=true,Top=22,BackColor=Color.Transparent,LinkColor=Pal.Dim,ActiveLinkColor=Color.White,VisitedLinkColor=Pal.Dim,LinkBehavior=LinkBehavior.HoverUnderline,Font=new Font("Segoe UI",9),TabStop=false};
   social.LinkClicked+=(o,e)=>{try{System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo("https://t.me/montanavisuals"){UseShellExecute=true});}catch(Exception ex){Error("Не удалось открыть Telegram: "+ex.Message);}};header.Controls.Add(social);
   social.MouseEnter+=(o,e)=>social.LinkColor=Color.White;social.MouseLeave+=(o,e)=>social.LinkColor=Pal.Dim;
   Action placeSocial=()=>social.Left=Math.Max(300,header.ClientSize.Width-social.Width-26);header.Resize+=(o,e)=>placeSocial();header.Layout+=(o,e)=>placeSocial();social.SizeChanged+=(o,e)=>placeSocial();placeSocial();
   tabs=new PageHost{Dock=DockStyle.Fill,Margin=new Padding(24,18,24,0)};root.Controls.Add(tabs,0,1);
   var issuePage=new TabPage("Выдать ключ"){BackColor=bg,UseVisualStyleBackColor=false,AutoScroll=true};var historyPage=new TabPage("История выдачи"){BackColor=bg,UseVisualStyleBackColor=false};tabs.TabPages.Add(issuePage);tabs.TabPages.Add(historyPage);
   var nav=new NavStrip(new string[]{issuePage.Text,"История"},new string[]{"key","history"}){Left=20,Top=134,Width=360,Height=34};header.Controls.Add(nav);
   nav.Picked+=i=>tabs.SelectedIndex=i;tabs.SelectedIndexChanged+=(o,e)=>nav.SetActive(tabs.SelectedIndex);
   var cards=new TableLayoutPanel{Dock=DockStyle.Top,Height=470,ColumnCount=2,RowCount=1,Padding=new Padding(0),BackColor=bg};cards.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,50));cards.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,50));issuePage.Controls.Add(cards);
   left=Card(new Padding(0,0,10,0));right=Card(new Padding(10,0,0,0));cards.Controls.Add(left,0,0);cards.Controls.Add(right,1,0);
   AddLabel(left,"1. Ключ владельца",20,18,380,22,13,true);
   keyState=AddLabel(left,"Проверка сохранённого ключа…",20,50,380,40,10,false);
   keyState.ForeColorChanged+=(o,e)=>{var c=keyState.ForeColor;if(c.R!=c.G||c.G!=c.B)keyState.ForeColor=text;};
   var load=AddButton(left,"Импортировать XML и запомнить",20,96,380,38,false);load.Click+=LoadKey;
   forget=AddButton(left,"Забыть сохранённый ключ",20,142,380,34,false);forget.Click+=ForgetKey;
   AddLabel(left,"2. Получатель",20,200,380,22,13,true);
   AddLabel(left,"Кому выдать (ник / @Discord)",20,234,380,22,10,false);
   recipient=Input(left,20,260,380,29,false);recipient.MaxLength=120;
   AddLabel(left,"Тип лицензии",20,302,380,22,10,false);
   tier=new ComboBox{DropDownStyle=ComboBoxStyle.DropDownList,FlatStyle=FlatStyle.Flat,BackColor=Pal.Card2,ForeColor=text,Font=new Font("Segoe UI",11)};tier.Items.AddRange(new object[]{"Standard","Media"});tier.SelectedIndex=0;tier.SetBounds(20,328,380,30);left.Controls.Add(tier);
   // Keys are issued without a term: the old date pickers were always disabled, so they stay in code but are hidden.
   var dateRow=new TableLayoutPanel{Left=20,Top=380,Width=380,Height=34,ColumnCount=2,RowCount=1,Margin=new Padding(0),Visible=false};dateRow.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,65));dateRow.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,35));left.Controls.Add(dateRow);
   expiryDate=new DateTimePicker{Format=DateTimePickerFormat.Custom,CustomFormat="dd MMMM yyyy",MinDate=DateTime.Today,MaxDate=DateTime.Today.AddYears(10),Value=DateTime.Today.AddDays(30),Dock=DockStyle.Fill};
   expiryTime=new DateTimePicker{Format=DateTimePickerFormat.Custom,CustomFormat="HH:mm",ShowUpDown=true,Value=DateTime.Now,Dock=DockStyle.Fill};dateRow.Controls.Add(expiryDate,0,0);dateRow.Controls.Add(expiryTime,1,0);
   var quick=new TableLayoutPanel{Left=20,Top=424,Width=380,Height=34,ColumnCount=5,RowCount=1,Visible=false};left.Controls.Add(quick);
   string[] labels={"1 день","7 дней","30 дней","90 дней","Год"};int[] days={1,7,30,90,365};
   for(int i=0;i<5;i++){quick.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,20));int period=days[i];var b=AddButton(quick,labels[i],0,0,68,30,false);b.Font=new Font("Segoe UI",9);b.Dock=DockStyle.Fill;b.Margin=new Padding(2,0,2,0);quick.SetCellPosition(b,new TableLayoutPanelCellPosition(i,0));b.Click+=(o,e)=>{var until=DateTime.Now.AddDays(period);expiryDate.Value=until;expiryTime.Value=until;UpdateDateHint();};}
   dateRow.Enabled=false;quick.Enabled=false;
   dateHint=AddLabel(left,"",20,470,380,46,9,false);dateHint.Visible=false;expiryDate.ValueChanged+=(o,e)=>UpdateDateHint();expiryTime.ValueChanged+=(o,e)=>UpdateDateHint();UpdateDateHint();
   create=AddButton(left,"Создать и записать в историю",20,408,380,42,true);create.Enabled=false;create.Click+=Generate;
   AddLabel(right,"3. Готовый ключ",20,18,380,22,13,true);
   AddLabel(right,"Заметка о выдаче (необязательно)",20,50,380,22,10,false);
   comment=Input(right,20,76,380,56,true);comment.MaxLength=500;
   token=Input(right,20,144,380,196,true);token.ReadOnly=true;token.Font=new Font("Consolas",10);
   summary=AddLabel(right,"Ключ появится здесь после создания.",20,348,380,56,10,false);
   copy=AddButton(right,"Скопировать ключ",20,408,380,42,false);copy.Enabled=false;copy.Click+=(o,e)=>CopyToken(token.Text);
   left.Resize+=(o,e)=>Fit(left);right.Resize+=(o,e)=>Fit(right);
   BuildHistory(historyPage);
   notice=AddLabel(root,"Только для владельца: не передавай админку и приватный XML игрокам. Данные зашифрованы Windows для текущего пользователя.",0,0,900,40,9,false);notice.ForeColor=Pal.Dim;notice.Dock=DockStyle.Fill;notice.Padding=new Padding(24,10,24,0);root.SetCellPosition(notice,new TableLayoutPanelCellPosition(0,2));
   Shown+=(o,e)=>{Fit(left);Fit(right);LoadLocal();};FormClosed+=(o,e)=>{if(signer!=null)signer.Dispose();};
   var area=Screen.FromControl(this).WorkingArea;Size=new Size(Math.Min(Width,area.Width),Math.Min(Height,area.Height));
  }
  Panel Card(Padding margin){var p=new Panel{BackColor=card,Dock=DockStyle.Fill,Margin=margin};p.Paint+=(o,e)=>{using(var pen=new Pen(Pal.Line))e.Graphics.DrawRectangle(pen,0,0,p.ClientSize.Width-1,p.ClientSize.Height-1);};p.Resize+=(o,e)=>p.Invalidate();return p;}
  void Fit(Panel panel){foreach(Control c in panel.Controls)c.Width=Math.Max(100,panel.ClientSize.Width-40);}
  TextBox Input(Control p,int x,int y,int w,int h,bool multiline){var box=new TextBox{Multiline=multiline,ScrollBars=multiline?ScrollBars.Vertical:ScrollBars.None,BackColor=bg,ForeColor=text,BorderStyle=BorderStyle.FixedSingle,Font=new Font("Segoe UI",11)};box.SetBounds(x,y,w,h);p.Controls.Add(box);return box;}
  Label AddLabel(Control p,string t,int x,int y,int w,int h,float size,bool bold){Label l=bold?new PixelLabel():new Label();l.Text=t;l.ForeColor=bold?text:dim;l.BackColor=Color.Transparent;l.Font=new Font("Segoe UI",size,bold?FontStyle.Bold:FontStyle.Regular);l.AutoSize=false;l.SetBounds(x,y,w,h);p.Controls.Add(l);return l;}
  Button AddButton(Control p,string t,int x,int y,int w,int h,bool primary){var b=new FlatButton{Text=t,Primary=primary};
   if(w>=140)b.Glyph=t.Contains("Скоп")?"copy":t.Contains("Забыть")?"delete":t.Contains("Импорт")?"import":t.Contains("Создать")?"key":t.Contains("Папка")?"folder":t.Contains("истор")?"history":"check";
   b.SetBounds(x,y,w,h);p.Controls.Add(b);return b;}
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
   var layout=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=1,RowCount=4,Padding=new Padding(0),BackColor=bg};layout.RowStyles.Add(new RowStyle(SizeType.Absolute,40));layout.RowStyles.Add(new RowStyle(SizeType.Percent,100));layout.RowStyles.Add(new RowStyle(SizeType.Absolute,78));layout.RowStyles.Add(new RowStyle(SizeType.Absolute,46));page.Controls.Add(layout);
   search=new TextBox{Dock=DockStyle.Fill,BackColor=Pal.Card2,ForeColor=text,BorderStyle=BorderStyle.FixedSingle,Font=new Font("Segoe UI",11),Margin=new Padding(0,0,0,8)};search.AccessibleName="Поиск по получателю, заметке, типу и датам";layout.Controls.Add(search,0,0);search.TextChanged+=(o,e)=>RefreshHistory();
   grid=new DataGridView{Dock=DockStyle.Fill,ReadOnly=true,AllowUserToAddRows=false,AllowUserToDeleteRows=false,AllowUserToResizeRows=false,MultiSelect=false,SelectionMode=DataGridViewSelectionMode.FullRowSelect,AutoSizeColumnsMode=DataGridViewAutoSizeColumnsMode.Fill,RowHeadersVisible=false,BackgroundColor=bg,BorderStyle=BorderStyle.None,EnableHeadersVisualStyles=false,
    GridColor=Pal.Line,CellBorderStyle=DataGridViewCellBorderStyle.SingleHorizontal,ColumnHeadersBorderStyle=DataGridViewHeaderBorderStyle.None,ColumnHeadersHeightSizeMode=DataGridViewColumnHeadersHeightSizeMode.DisableResizing};
   grid.DefaultCellStyle.BackColor=card;grid.DefaultCellStyle.ForeColor=text;grid.DefaultCellStyle.SelectionBackColor=Pal.Select;grid.DefaultCellStyle.SelectionForeColor=Color.White;grid.DefaultCellStyle.WrapMode=DataGridViewTriState.False;grid.DefaultCellStyle.Padding=new Padding(8,0,8,0);
   grid.ColumnHeadersDefaultCellStyle.BackColor=Pal.Card2;grid.ColumnHeadersDefaultCellStyle.ForeColor=Pal.Sub;grid.ColumnHeadersDefaultCellStyle.SelectionBackColor=Pal.Card2;grid.ColumnHeadersDefaultCellStyle.Font=Pal.Semi(9);grid.ColumnHeadersDefaultCellStyle.Padding=new Padding(8,0,8,0);grid.ColumnHeadersHeight=36;grid.RowTemplate.Height=32;
   foreach(string title in new string[]{"Создан (местное)","Кому","Тип","Действует до","Срок","Комментарий"})grid.Columns.Add("c"+grid.Columns.Count,title);
   grid.Columns[0].FillWeight=130;grid.Columns[1].FillWeight=120;grid.Columns[2].FillWeight=65;grid.Columns[3].FillWeight=130;grid.Columns[4].FillWeight=80;grid.Columns[5].FillWeight=140;
   grid.Columns[0].ValueType=typeof(DateTime);grid.Columns[0].DefaultCellStyle.Format="dd.MM.yyyy HH:mm";grid.Columns[3].ValueType=typeof(DateTime);grid.Columns[3].DefaultCellStyle.Format="dd.MM.yyyy HH:mm";
   layout.Controls.Add(grid,0,1);grid.SelectionChanged+=(o,e)=>SelectHistory();grid.CellDoubleClick+=(o,e)=>{if(e.RowIndex>=0)CopySelected();};
   historyToken=new TextBox{Dock=DockStyle.Fill,Multiline=true,ReadOnly=true,ScrollBars=ScrollBars.Vertical,BackColor=bg,ForeColor=text,BorderStyle=BorderStyle.FixedSingle,Font=new Font("Consolas",9),Margin=new Padding(0,8,0,0)};layout.Controls.Add(historyToken,0,2);
   var bottom=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=3,RowCount=1,BackColor=bg,Margin=new Padding(0,6,0,0)};bottom.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));bottom.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,195));bottom.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,165));layout.Controls.Add(bottom,0,3);
   historyCount=AddLabel(bottom,"Поиск: получатель, заметка, тип, дата",0,0,300,38,9,false);historyCount.ForeColor=Pal.Dim;historyCount.TextAlign=ContentAlignment.MiddleLeft;historyCount.Dock=DockStyle.Fill;bottom.SetCellPosition(historyCount,new TableLayoutPanelCellPosition(0,0));
   historyCopy=AddButton(bottom,"Скопировать ключ",0,0,180,34,false);historyCopy.Dock=DockStyle.Fill;historyCopy.Margin=new Padding(6,2,0,2);historyCopy.Enabled=false;bottom.SetCellPosition(historyCopy,new TableLayoutPanelCellPosition(1,0));historyCopy.Click+=(o,e)=>CopySelected();
   var folder=AddButton(bottom,"Папка данных",0,0,150,34,false);folder.Dock=DockStyle.Fill;folder.Margin=new Padding(6,2,0,2);bottom.SetCellPosition(folder,new TableLayoutPanelCellPosition(2,0));folder.Click+=(o,e)=>{try{Directory.CreateDirectory(OwnerStore.Root);System.Diagnostics.Process.Start("explorer.exe",OwnerStore.Root);}catch(Exception ex){Error(ex.Message);}};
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

 // ===== Visual layer (black / white, matches the Montana launcher) =====
 // Everything below is drawing only: palette, 5x7 pixel font, 9x9 pixel icons, animated controls.
 static class Pal {
  internal static readonly Color Bg=Color.FromArgb(0,0,0),Card=Color.FromArgb(10,10,10),Card2=Color.FromArgb(22,22,22),Line=Color.FromArgb(38,38,38),
   Text=Color.FromArgb(245,245,245),Sub=Color.FromArgb(170,170,170),Dim=Color.FromArgb(128,128,128),Select=Color.FromArgb(44,44,44);
  internal static Color Mix(Color a,Color b,float t){t=Math.Max(0,Math.Min(1,t));return Color.FromArgb((int)(a.A+(b.A-a.A)*t),(int)(a.R+(b.R-a.R)*t),(int)(a.G+(b.G-a.G)*t),(int)(a.B+(b.B-a.B)*t));}
  internal static float Approach(float v,float target,float dt,float speed){float n=v+(target-v)*Math.Min(1f,dt*speed);return Math.Abs(target-n)<0.01f?target:n;}
  internal static Font Semi(float size){try{return new Font("Segoe UI Semibold",size);}catch{return new Font("Segoe UI",size,FontStyle.Bold);}}
 }
 // Same 5x7 bitmap font as the launcher (Latin, digits, Cyrillic capitals).
 static class Px {
  static readonly Dictionary<char,string[]> map=new Dictionary<char,string[]>();
  static void Add(string chars,string rows){var r=rows.Split('|');foreach(char c in chars)map[c]=r;}
  static Px(){
   Add("AА", ".XXX.|X...X|X...X|XXXXX|X...X|X...X|X...X");
   Add("BВ", "XXXX.|X...X|X...X|XXXX.|X...X|X...X|XXXX.");
   Add("CС", ".XXX.|X...X|X....|X....|X....|X...X|.XXX.");
   Add("D", "XXXX.|X...X|X...X|X...X|X...X|X...X|XXXX.");
   Add("EЕЁ", "XXXXX|X....|X....|XXXX.|X....|X....|XXXXX");
   Add("F", "XXXXX|X....|X....|XXXX.|X....|X....|X....");
   Add("G", ".XXX.|X...X|X....|X.XXX|X...X|X...X|.XXXX");
   Add("HН", "X...X|X...X|X...X|XXXXX|X...X|X...X|X...X");
   Add("I", ".XXX.|..X..|..X..|..X..|..X..|..X..|.XXX.");
   Add("J", "..XXX|...X.|...X.|...X.|...X.|X..X.|.XX..");
   Add("KК", "X...X|X..X.|X.X..|XX...|X.X..|X..X.|X...X");
   Add("L", "X....|X....|X....|X....|X....|X....|XXXXX");
   Add("MМ", "X...X|XX.XX|X.X.X|X.X.X|X...X|X...X|X...X");
   Add("N", "X...X|X...X|XX..X|X.X.X|X..XX|X...X|X...X");
   Add("OО0", ".XXX.|X...X|X...X|X...X|X...X|X...X|.XXX.");
   Add("PР", "XXXX.|X...X|X...X|XXXX.|X....|X....|X....");
   Add("Q", ".XXX.|X...X|X...X|X...X|X.X.X|X..X.|.XX.X");
   Add("R", "XXXX.|X...X|X...X|XXXX.|X.X..|X..X.|X...X");
   Add("S", ".XXXX|X....|X....|.XXX.|....X|....X|XXXX.");
   Add("TТ", "XXXXX|..X..|..X..|..X..|..X..|..X..|..X..");
   Add("U", "X...X|X...X|X...X|X...X|X...X|X...X|.XXX.");
   Add("V", "X...X|X...X|X...X|X...X|X...X|.X.X.|..X..");
   Add("W", "X...X|X...X|X...X|X.X.X|X.X.X|X.X.X|.X.X.");
   Add("XХ", "X...X|X...X|.X.X.|..X..|.X.X.|X...X|X...X");
   Add("Y", "X...X|X...X|.X.X.|..X..|..X..|..X..|..X..");
   Add("Z", "XXXXX|....X|...X.|..X..|.X...|X....|XXXXX");
   Add("1", "..X..|.XX..|..X..|..X..|..X..|..X..|.XXX.");
   Add("2", ".XXX.|X...X|....X|...X.|..X..|.X...|XXXXX");
   Add("3З", "XXXX.|....X|....X|.XXX.|....X|....X|XXXX.");
   Add("4", "...X.|..XX.|.X.X.|X..X.|XXXXX|...X.|...X.");
   Add("5", "XXXXX|X....|XXXX.|....X|....X|X...X|.XXX.");
   Add("6", "..XX.|.X...|X....|XXXX.|X...X|X...X|.XXX.");
   Add("7", "XXXXX|....X|...X.|..X..|.X...|.X...|.X...");
   Add("8", ".XXX.|X...X|X...X|.XXX.|X...X|X...X|.XXX.");
   Add("9", ".XXX.|X...X|X...X|.XXXX|....X|...X.|.XX..");
   Add("Б", "XXXXX|X....|X....|XXXX.|X...X|X...X|XXXX.");
   Add("Г", "XXXXX|X....|X....|X....|X....|X....|X....");
   Add("Д", ".XXX.|.X.X.|.X.X.|.X.X.|.X.X.|XXXXX|X...X");
   Add("Ж", "X.X.X|X.X.X|.XXX.|..X..|.XXX.|X.X.X|X.X.X");
   Add("И", "X...X|X...X|X..XX|X.X.X|XX..X|X...X|X...X");
   Add("Й", ".X.X.|..X..|X...X|X..XX|X.X.X|XX..X|X...X");
   Add("Л", "..XXX|.X..X|.X..X|.X..X|.X..X|.X..X|X...X");
   Add("П", "XXXXX|X...X|X...X|X...X|X...X|X...X|X...X");
   Add("У", "X...X|X...X|X...X|.XXXX|....X|....X|XXXX.");
   Add("Ф", "..X..|.XXX.|X.X.X|X.X.X|X.X.X|.XXX.|..X..");
   Add("Ц", "X..X.|X..X.|X..X.|X..X.|X..X.|XXXXX|....X");
   Add("Ч", "X...X|X...X|X...X|.XXXX|....X|....X|....X");
   Add("Ш", "X...X|X...X|X.X.X|X.X.X|X.X.X|X.X.X|XXXXX");
   Add("Щ", "X.X.X|X.X.X|X.X.X|X.X.X|X.X.X|XXXXX|....X");
   Add("Ъ", "XX...|.X...|.X...|.XXX.|.X..X|.X..X|.XXX.");
   Add("Ы", "X...X|X...X|X...X|XXX.X|X.X.X|X.X.X|XXX.X");
   Add("Ь", "X....|X....|X....|XXXX.|X...X|X...X|XXXX.");
   Add("Э", "XXXX.|....X|....X|.XXXX|....X|....X|XXXX.");
   Add("Ю", "X..X.|X.X.X|X.X.X|XXX.X|X.X.X|X.X.X|X..X.");
   Add("Я", ".XXXX|X...X|X...X|.XXXX|..X.X|.X..X|X...X");
   Add(".", ".|.|.|.|.|.|X");
   Add(",", ".|.|.|.|.|X|X");
   Add(":", ".|.|X|.|.|X|.");
   Add("·", ".|.|.|X|.|.|.");
   Add("!", "X|X|X|X|X|.|X");
   Add("?", ".XXX.|X...X|....X|...X.|..X..|.....|..X..");
   Add("/", "....X|....X|...X.|..X..|.X...|X....|X....");
   Add("-", "...|...|...|XXX|...|...|...");
   Add("+", ".....|..X..|..X..|XXXXX|..X..|..X..|.....");
   Add("%", "XX..X|XX..X|...X.|..X..|.X...|X..XX|X..XX");
   Add("(", ".X|X.|X.|X.|X.|X.|.X");
   Add(")", "X.|.X|.X|.X|.X|.X|X.");
   Add("×", "...|...|X.X|.X.|X.X|...|...");
   Add("_", "....|....|....|....|....|....|XXXX");
  }
  static string Norm(string s){return (s??"").Replace("…","...").ToUpperInvariant();}
  internal static float Measure(string s,float cell){s=Norm(s);float w=0;foreach(char ch in s){string[] g;w+=(map.TryGetValue(ch,out g)?g[0].Length:3)+1;}return Math.Max(0,w-1)*cell;}
  internal static void Draw(Graphics g,string s,float cell,Color color,RectangleF r,StringAlignment align){
   s=Norm(s);if(s.Length==0||color.A==0)return;cell=Math.Max(1,(float)Math.Round(cell));
   while(cell>1&&Measure(s,cell)>r.Width)cell--;
   float w=Measure(s,cell);float x=align==StringAlignment.Center?r.X+(r.Width-w)/2:align==StringAlignment.Far?r.Right-w:r.X;float y=r.Y+(r.Height-7*cell)/2;
   x=(float)Math.Round(x);y=(float)Math.Round(y);var rects=new List<RectangleF>(s.Length*12);
   foreach(char ch in s){string[] glyph;if(!map.TryGetValue(ch,out glyph)){x+=4*cell;continue;}if(x+glyph[0].Length*cell>r.Right+0.5f)break;
    for(int i=0;i<glyph.Length;i++)for(int j=0;j<glyph[i].Length;j++)if(glyph[i][j]=='X')rects.Add(new RectangleF(x+j*cell,y+i*cell,cell,cell));
    x+=(glyph[0].Length+1)*cell;}
   if(rects.Count==0)return;var mode=g.SmoothingMode;var off=g.PixelOffsetMode;g.SmoothingMode=SmoothingMode.None;g.PixelOffsetMode=PixelOffsetMode.Half;
   using(var b=new SolidBrush(color))g.FillRectangles(b,rects.ToArray());g.SmoothingMode=mode;g.PixelOffsetMode=off;}
 }
 // Same 9x9 pixel icon set as the launcher, plus copy / import / history / logo for this tool.
 static class PxIcons {
  static readonly Dictionary<string,string[]> map=new Dictionary<string,string[]>();
  static void Add(string key,string rows){map[key]=rows.Split('|');}
  static PxIcons(){
   Add("home", "....X....|...XXX...|..XX.XX..|.XX...XX.|XX.....XX|.X.....X.|.X.XXX.X.|.X.X.X.X.|.XXX.XXX.");
   Add("user", "...XXX...|..X...X..|..X...X..|..X...X..|...XXX...|.........|..XXXXX..|.X.....X.|X.......X");
   Add("gear", "....X....|.X.XXX.X.|..X...X..|.X.....X.|XX..X..XX|.X.....X.|..X...X..|.X.XXX.X.|....X....");
   Add("folder", ".........|XXXX.....|X...X....|X....XXXX|X.......X|X.......X|X.......X|XXXXXXXXX|.........");
   Add("send", "........X|.....XXXX|..XXX..X.|XX....X..|.XX..X...|...XX....|....X....|....X....|.........");
   Add("close", "X.......X|.X.....X.|..X...X..|...X.X...|....X....|...X.X...|..X...X..|.X.....X.|X.......X");
   Add("min", ".........|.........|.........|.........|XXXXXXXXX|.........|.........|.........|.........");
   Add("max", "XXXXXXXXX|X.......X|X.......X|X.......X|X.......X|X.......X|X.......X|X.......X|XXXXXXXXX");
   Add("key", "..XXX....|.X...X...|.X...X...|.X...X...|..XXX....|...X.....|...XX....|...X.....|...XX....");
   Add("check", ".........|.........|........X|.......X.|X.....X..|.X...X...|..X.X....|...X.....|.........");
   Add("delete", "...XXX...|XXXXXXXXX|.X.....X.|.X.X.X.X.|.X.X.X.X.|.X.X.X.X.|.X.X.X.X.|.X.....X.|..XXXXX..");
   Add("refresh", "..XXXX...|.X....X.X|X......XX|X.....XXX|X........|X.......X|X......X.|.X....X..|..XXXX...");
   Add("search", ".XXXX....|X....X...|X....X...|X....X...|X....X...|.XXXX....|.....XX..|......XX.|.......XX");
   Add("down", ".........|.........|X.......X|.X.....X.|..X...X..|...X.X...|....X....|.........|.........");
   Add("right", "..X......|...X.....|....X....|.....X...|......X..|.....X...|....X....|...X.....|..X......");
   Add("game", "XXXXXXXXX|X.......X|X.......X|X.......X|X.......X|XXXXXXXXX|....X....|...XXX...|.........");
   Add("paste", "..XXXXX..|XXX...XXX|X.......X|X.XXXXX.X|X.......X|X.XXXXX.X|X.......X|X.XXX...X|XXXXXXXXX");
   Add("doc", "XXXXX....|X...XX...|X...X.X..|X...XXXX.|X......X.|X.XXXX.X.|X......X.|X.XXXX.X.|XXXXXXXX.");
   Add("image", "XXXXXXXXX|X.......X|X.XX....X|X.XX....X|X....X..X|X...XXX.X|X..XXXXXX|XXXXXXXXX|.........");
   Add("add", "....X....|....X....|....X....|....X....|XXXXXXXXX|....X....|....X....|....X....|....X....");
   Add("layers", "....X....|..XX.XX..|XX.....XX|..XX.XX..|X...X...X|.XX...XX.|...XXX...|.........|.........");
   Add("play", "XX.......|XXXX.....|XXXXXX...|XXXXXXXX.|XXXXXXXXX|XXXXXXXX.|XXXXXX...|XXXX.....|XX.......");
   Add("globe", "...XXX...|.XX.X.XX.|.X..X..X.|XXXXXXXXX|X...X...X|XXXXXXXXX|.X..X..X.|.XX.X.XX.|...XXX...");
   Add("copy", "..XXXXXXX|..X.....X|XXXXXXX.X|X.....X.X|X.....X.X|X.....X.X|X.....XXX|X.....X..|XXXXXXX..");
   Add("import", "....X....|....X....|....X....|..X.X.X..|...XXX...|X...X...X|X.......X|X.......X|XXXXXXXXX");
   Add("history", "..XXXXX..|.X.....X.|X...X...X|X...X...X|X...XXX.X|X.......X|X.......X|.X.....X.|..XXXXX..");
   Add("logo", "XXXXXXXXX|X.......X|X.X...X.X|X.XX.XX.X|X.X.X.X.X|X.X...X.X|X.X...X.X|X.......X|XXXXXXXXX");
  }
  internal static bool Has(string key){return key!=null&&map.ContainsKey(key);}
  internal static void Draw(Graphics g,string key,Color color,RectangleF r,float cell){
   string[] rows;if(key==null||!map.TryGetValue(key,out rows)||color.A==0)return;cell=Math.Max(1,(float)Math.Round(cell));
   float x=(float)Math.Round(r.X+(r.Width-9*cell)/2),y=(float)Math.Round(r.Y+(r.Height-9*cell)/2);var rects=new List<RectangleF>(40);
   for(int i=0;i<rows.Length;i++)for(int j=0;j<rows[i].Length;j++)if(rows[i][j]=='X')rects.Add(new RectangleF(x+j*cell,y+i*cell,cell,cell));
   var mode=g.SmoothingMode;var off=g.PixelOffsetMode;g.SmoothingMode=SmoothingMode.None;g.PixelOffsetMode=PixelOffsetMode.Half;
   using(var b=new SolidBrush(color))g.FillRectangles(b,rects.ToArray());g.SmoothingMode=mode;g.PixelOffsetMode=off;}
 }
 // Animation clock that only ticks while something is moving.
 sealed class Tween {
  readonly System.Windows.Forms.Timer timer=new System.Windows.Forms.Timer();readonly System.Diagnostics.Stopwatch clock=System.Diagnostics.Stopwatch.StartNew();double last;readonly Func<float,bool> step;
  internal Tween(Func<float,bool> step){this.step=step;timer.Interval=15;timer.Tick+=(s,e)=>{double now=clock.Elapsed.TotalSeconds;float dt=(float)Math.Min(0.05,now-last);last=now;if(!this.step(dt))timer.Stop();};}
  internal void Start(){if(!timer.Enabled){last=clock.Elapsed.TotalSeconds;timer.Start();}}
  internal void Dispose(){timer.Dispose();}
 }
 // Button: white solid (primary) or black outline; eased hover and press, pixel icon.
 class FlatButton : Button {
  internal bool Primary;internal string Glyph;float hover,press;bool over,down;readonly Tween anim;
  public FlatButton(){SetStyle(ControlStyles.UserPaint|ControlStyles.AllPaintingInWmPaint|ControlStyles.OptimizedDoubleBuffer|ControlStyles.ResizeRedraw,true);FlatStyle=FlatStyle.Flat;FlatAppearance.BorderSize=0;Cursor=Cursors.Hand;BackColor=Pal.Card;ForeColor=Pal.Text;Font=Pal.Semi(9.75f);
   anim=new Tween(dt=>{float th=over&&Enabled?1f:0f,tp=down?1f:0f;hover=Pal.Approach(hover,th,dt,14f);press=Pal.Approach(press,tp,dt,24f);Invalidate();return hover!=th||press!=tp;});}
  protected override void OnMouseEnter(EventArgs e){over=true;anim.Start();base.OnMouseEnter(e);}
  protected override void OnMouseLeave(EventArgs e){over=false;down=false;anim.Start();base.OnMouseLeave(e);}
  protected override void OnMouseDown(MouseEventArgs e){if(e.Button==MouseButtons.Left){down=true;anim.Start();}base.OnMouseDown(e);}
  protected override void OnMouseUp(MouseEventArgs e){down=false;anim.Start();base.OnMouseUp(e);}
  protected override void OnEnabledChanged(EventArgs e){anim.Start();Invalidate();base.OnEnabledChanged(e);}
  protected override void Dispose(bool disposing){if(disposing)anim.Dispose();base.Dispose(disposing);}
  protected override void OnPaint(PaintEventArgs e){var g=e.Graphics;Color back=Parent!=null?Parent.BackColor:Pal.Bg;g.Clear(back);g.SmoothingMode=SmoothingMode.None;
   var r=new Rectangle(0,0,Width-1,Height-1);int inset=(int)Math.Round(1.5f*press);if(inset>0)r.Inflate(-inset,-inset);Color fg;
   if(Primary){Color fill=Enabled?Pal.Mix(Color.White,Color.FromArgb(205,205,205),hover*0.6f+press*0.4f):Pal.Card2;using(var b=new SolidBrush(fill))g.FillRectangle(b,r);fg=Enabled?Color.Black:Pal.Dim;}
   else{using(var b=new SolidBrush(Pal.Mix(Pal.Card,Pal.Card2,hover)))g.FillRectangle(b,r);using(var pen=new Pen(Enabled?Pal.Mix(Pal.Line,Color.FromArgb(170,170,170),hover):Pal.Line))g.DrawRectangle(pen,r);fg=Enabled?Pal.Text:Pal.Dim;}
   if(Focused&&ShowFocusCues){var fr=Rectangle.Inflate(r,-3,-3);using(var pen=new Pen(Primary?Color.Black:Color.White){DashStyle=DashStyle.Dot})g.DrawRectangle(pen,fr);}
   float cell=Height>=28?2:1;var flags=TextFormatFlags.VerticalCenter|TextFormatFlags.NoPadding|TextFormatFlags.EndEllipsis|TextFormatFlags.SingleLine;
   if(PxIcons.Has(Glyph)){var sz=TextRenderer.MeasureText(g,Text,Font,Size.Empty,TextFormatFlags.NoPadding);float iw=9*cell;int total=(int)(iw+10+sz.Width);int x=r.X+Math.Max(10,(r.Width-total)/2);
    PxIcons.Draw(g,Glyph,fg,new RectangleF(x,r.Y,iw,r.Height),cell);TextRenderer.DrawText(g,Text,Font,new Rectangle(x+(int)iw+10,r.Y,Math.Max(10,r.Right-x-(int)iw-14),r.Height),fg,flags|TextFormatFlags.Left);}
   else TextRenderer.DrawText(g,Text,Font,r,fg,flags|TextFormatFlags.HorizontalCenter);}
 }
 // Section title in the pixel font.
 class PixelLabel : Label {
  public PixelLabel(){SetStyle(ControlStyles.UserPaint|ControlStyles.AllPaintingInWmPaint|ControlStyles.OptimizedDoubleBuffer|ControlStyles.ResizeRedraw,true);}
  protected override void OnPaint(PaintEventArgs e){e.Graphics.Clear(Parent!=null?Parent.BackColor:Pal.Bg);Px.Draw(e.Graphics,Text,2,ForeColor,new RectangleF(0,0,Width,Height),StringAlignment.Near);}
 }
 // Tab host without the system tab strip and 3D border; pages are switched from the header.
 class PageHost : TabControl {
  public PageHost(){Appearance=TabAppearance.FlatButtons;ItemSize=new Size(0,1);SizeMode=TabSizeMode.Fixed;}
  protected override void WndProc(ref Message m){if(m.Msg==0x1328&&!DesignMode){m.Result=(IntPtr)1;return;}base.WndProc(ref m);}
 }
 // Page switcher in the header: pixel labels + icons, white marker slides to the active page.
 class NavStrip : Control {
  internal readonly string[] Items,Glyphs;internal int Selected;internal event Action<int> Picked;
  float marker;int hot=-1;float[] glow;readonly Tween anim;const int ItemW=176;
  public NavStrip(string[] items,string[] glyphs){Items=items;Glyphs=glyphs;glow=new float[items.Length];Cursor=Cursors.Hand;
   SetStyle(ControlStyles.UserPaint|ControlStyles.AllPaintingInWmPaint|ControlStyles.OptimizedDoubleBuffer|ControlStyles.ResizeRedraw|ControlStyles.SupportsTransparentBackColor,true);BackColor=Color.Transparent;
   anim=new Tween(dt=>{bool moving=false;marker=Pal.Approach(marker,Selected,dt,16f);if(marker!=Selected)moving=true;
    for(int i=0;i<glow.Length;i++){float t=i==hot?1f:0f;glow[i]=Pal.Approach(glow[i],t,dt,14f);if(glow[i]!=t)moving=true;}Invalidate();return moving;});}
  internal void SetActive(int index){if(index<0||index>=Items.Length)return;Selected=index;anim.Start();}
  int At(int x){int i=x/ItemW;return i>=0&&i<Items.Length?i:-1;}
  protected override void OnMouseMove(MouseEventArgs e){int h=At(e.X);if(h!=hot){hot=h;anim.Start();}base.OnMouseMove(e);}
  protected override void OnMouseLeave(EventArgs e){hot=-1;anim.Start();base.OnMouseLeave(e);}
  protected override void OnMouseClick(MouseEventArgs e){int i=At(e.X);if(i>=0&&e.Button==MouseButtons.Left){SetActive(i);if(Picked!=null)Picked(i);}base.OnMouseClick(e);}
  protected override void Dispose(bool disposing){if(disposing)anim.Dispose();base.Dispose(disposing);}
  protected override void OnPaint(PaintEventArgs e){var g=e.Graphics;
   for(int i=0;i<Items.Length;i++){bool on=i==Selected;Color c=on?Color.White:Pal.Mix(Pal.Dim,Pal.Sub,glow[i]);var r=new RectangleF(i*ItemW,0,ItemW-8,Height-4);
    if(glow[i]>0.01f&&!on)using(var b=new SolidBrush(Color.FromArgb((int)(22*glow[i]),255,255,255)))g.FillRectangle(b,r);
    PxIcons.Draw(g,Glyphs[i],c,new RectangleF(r.X+8,r.Y,18,r.Height),2);Px.Draw(g,Items[i],2,c,new RectangleF(r.X+34,r.Y,r.Width-38,r.Height),StringAlignment.Near);}
   using(var b=new SolidBrush(Color.White))g.FillRectangle(b,marker*ItemW,Height-2,ItemW-8,2);}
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
