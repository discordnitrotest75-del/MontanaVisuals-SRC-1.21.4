#!/usr/bin/env python3
"""One-time ticket redemption for a random Montana installation ID (not HWID).
The signed MONTANA5 receipt has no runtime expiry. Run behind HTTPS.
"""
import argparse,base64,hashlib,json,os,re,sqlite3,threading,time
from pathlib import Path
from http.server import BaseHTTPRequestHandler,ThreadingHTTPServer
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.asymmetric import rsa,padding

EXPECTED_PUBLIC='MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA3tEpsR4PI4U6NhyNeUQngeBkenZJ9URTZY9F1fQnTH7sfGH2vU7BvlY95wCbwyi+///qygsfcp2OHVuDrx/EKq8ie2IHM4CaV23TTzNii3DQtfEUDeArxIv+meAkzZtY6iJ46OGlIoP3qjPZKoqw0gnDHOfTw3/kjVMJ9pRKvCd2UQTMB2FuIPpGdY6+J18wMrhnXJw7Rbx2ojq3QtNoLHv/KiD4OfAJgqQ3J45qWyMgHGgmDCWkQf+OPmi11QC17LJnxeJYYcM9/f2DBdPGXN+w++WiDfs4rZM+joaSMwj0q+E8PfSmWOAl1e7ptPDQH+TmL+3mSEyGpLatsalI/QIDAQAB'
class ActivationError(Exception):
    def __init__(self,status,message):self.status=status;self.message=message;super().__init__(message)
def b64(data):return base64.urlsafe_b64encode(data).decode('ascii').rstrip('=')
def sign(key,text):
    payload=text.encode('ascii');return b64(payload)+'.'+b64(key.sign(payload,padding.PKCS1v15(),hashes.SHA256()))
def load_private(path):
    data=Path(path).read_bytes()
    if len(data)>32768:raise ValueError('Private key file too large')
    if data.lstrip().startswith(b'<'):
        if b'<!DOCTYPE' in data.upper():raise ValueError('DOCTYPE not permitted')
        import xml.etree.ElementTree as ET
        root=ET.fromstring(data)
        if root.tag!='RSAKeyValue':raise ValueError('Expected owner RSAKeyValue XML')
        def number(name):return int.from_bytes(base64.b64decode(root.findtext(name) or '',validate=True),'big')
        return rsa.RSAPrivateNumbers(number('P'),number('Q'),number('D'),number('DP'),number('DQ'),number('InverseQ'),rsa.RSAPublicNumbers(number('Exponent'),number('Modulus'))).private_key()
    key=serialization.load_pem_private_key(data,password=None)
    if not isinstance(key,rsa.RSAPrivateKey):raise ValueError('RSA private key required')
    return key
class Authority:
    def __init__(self,key,db,expected_public=None,clock=time.time):
        if key.key_size<2048:raise ValueError('RSA 2048+ required')
        public=key.public_key().public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo)
        if expected_public is None:expected_public=base64.b64decode(EXPECTED_PUBLIC)
        if public!=expected_public:raise ValueError('Wrong owner private key: public identity must match Montana')
        self.key,self.public,self.db,self.clock=key,key.public_key(),str(db),clock
        Path(self.db).parent.mkdir(parents=True,exist_ok=True,mode=0o700)
        with sqlite3.connect(self.db,timeout=10) as c:
            c.execute('PRAGMA journal_mode=WAL');c.execute('PRAGMA synchronous=FULL')
            c.execute('CREATE TABLE IF NOT EXISTS installations (nonce TEXT PRIMARY KEY, ticket_hash TEXT NOT NULL, installation_id TEXT NOT NULL, license TEXT NOT NULL, redeem_before INTEGER NOT NULL, created INTEGER NOT NULL)')
        if os.name!='nt':os.chmod(self.db,0o600)
    def claims(self,ticket):
        if not isinstance(ticket,str) or len(ticket)>4096:raise ActivationError(400,'Invalid activation key')
        parts=ticket.split('.')
        if len(parts)!=2 or any(not re.fullmatch(r'[A-Za-z0-9_-]+',x) for x in parts):raise ActivationError(400,'Invalid activation key')
        try:
            payload=base64.urlsafe_b64decode(parts[0]+'='*(-len(parts[0])%4));signature=base64.urlsafe_b64decode(parts[1]+'='*(-len(parts[1])%4))
            self.public.verify(signature,payload,padding.PKCS1v15(),hashes.SHA256());f=payload.decode('ascii').split('|')
        except Exception:raise ActivationError(403,'Invalid signature') from None
        if len(f)!=4 or f[0]!='MONTANA4' or not re.fullmatch(r'[1-9][0-9]{0,11}',f[1]) or not re.fullmatch(r'[0-9a-f]{32}',f[2]) or f[3] not in ('STANDARD','MEDIA'):raise ActivationError(400,'Invalid signed activation payload')
        end=int(f[1])
        if end>253402214400:raise ActivationError(400,'Invalid redemption deadline')
        return end,f[2],f[3]
    def activate(self,ticket,installation_id):
        if not isinstance(installation_id,str) or not re.fullmatch(r'[0-9a-f]{64}',installation_id):raise ActivationError(400,'Invalid installation identifier')
        end,nonce,tier=self.claims(ticket);ticket_hash=hashlib.sha256(ticket.encode('ascii')).hexdigest()
        c=sqlite3.connect(self.db,timeout=10,isolation_level=None)
        try:
            c.execute('PRAGMA synchronous=FULL');c.execute('BEGIN IMMEDIATE')
            # Do not silently re-enable tickets already consumed by the old HWID service.
            old=c.execute("SELECT 1 FROM sqlite_master WHERE type='table' AND name='bindings'").fetchone()
            if old and c.execute('SELECT 1 FROM bindings WHERE nonce=?',(nonce,)).fetchone():raise ActivationError(409,'Legacy key already used; request a replacement')
            row=c.execute('SELECT ticket_hash,installation_id,license FROM installations WHERE nonce=?',(nonce,)).fetchone()
            if row:
                if row[0]!=ticket_hash or row[1]!=installation_id:raise ActivationError(409,'Key already redeemed for another installation')
                license=row[2]
            else:
                if end<=int(self.clock()):raise ActivationError(410,'Activation key expired before redemption')
                license=sign(self.key,'MONTANA5|253402214400|%s|%s|%s'%(nonce,tier,installation_id))
                c.execute('INSERT INTO installations VALUES (?,?,?,?,?,?)',(nonce,ticket_hash,installation_id,license,end,int(self.clock())))
            c.execute('COMMIT');return license
        except Exception:
            if c.in_transaction:c.execute('ROLLBACK')
            raise
        finally:c.close()

class LimitedServer(ThreadingHTTPServer):
    daemon_threads=True;request_queue_size=64
    def __init__(self,address,authority):
        super().__init__(address,Handler);self.authority=authority;self.slots=threading.BoundedSemaphore(32);self.rate={};self.rate_lock=threading.Lock()
    def process_request(self,request,address):
        if not self.slots.acquire(False):self.shutdown_request(request);return
        try:super().process_request(request,address)
        except Exception:self.slots.release();raise
    def process_request_thread(self,request,address):
        try:super().process_request_thread(request,address)
        finally:self.slots.release()
    def permitted(self,ip):
        window=int(time.monotonic()//60)
        with self.rate_lock:
            if len(self.rate)>4096:self.rate={k:v for k,v in self.rate.items() if v[0]==window}
            prev,count=self.rate.get(ip,(window,0));count=count+1 if prev==window else 1;self.rate[ip]=(window,count);return count<=300
class Handler(BaseHTTPRequestHandler):
    server_version='MontanaActivation/1';sys_version=''
    def setup(self):super().setup();self.connection.settimeout(10)
    def log_message(self,*args):pass # Never log keys, hashes, request bodies or raw hardware identifiers.
    def reply(self,status,data):
        body=json.dumps(data,separators=(',',':')).encode();self.send_response(status);self.send_header('Content-Type','application/json');self.send_header('Cache-Control','no-store');self.send_header('Content-Length',str(len(body)));self.send_header('Connection','close');self.end_headers();self.wfile.write(body);self.close_connection=True
    def do_GET(self):self.reply(200,{'ok':True}) if self.path=='/healthz' else self.reply(404,{'error':'Not found'})
    def do_POST(self):
        try:
            if self.path!='/v1/activate':raise ActivationError(404,'Not found')
            if not self.server.permitted(self.client_address[0]):raise ActivationError(429,'Retry later')
            if self.headers.get_content_type()!='application/json':raise ActivationError(415,'JSON required')
            try:length=int(self.headers.get('Content-Length','-1'))
            except ValueError:raise ActivationError(400,'Invalid length')
            if length<1 or length>8192:raise ActivationError(413,'Invalid request size')
            raw=self.rfile.read(length)
            if len(raw)!=length:raise ActivationError(400,'Incomplete body')
            try:data=json.loads(raw)
            except Exception:raise ActivationError(400,'Invalid JSON') from None
            if not isinstance(data,dict) or set(data)!={'key','installation_id'}:raise ActivationError(400,'Invalid fields')
            self.reply(200,{'license':self.server.authority.activate(data['key'],data['installation_id'])})
        except ActivationError as e:self.reply(e.status,{'error':e.message})
        except Exception:self.reply(500,{'error':'Activation unavailable'})
def main():
    p=argparse.ArgumentParser();p.add_argument('--key',required=True);p.add_argument('--db',required=True);p.add_argument('--listen',default='127.0.0.1');p.add_argument('--port',type=int,default=8787);a=p.parse_args();os.umask(0o077)
    authority=Authority(load_private(a.key),a.db);server=LimitedServer((a.listen,a.port),authority)
    try:server.serve_forever()
    except KeyboardInterrupt:pass
    finally:server.server_close()
if __name__=='__main__':main()
