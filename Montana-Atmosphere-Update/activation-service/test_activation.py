import json,unittest,tempfile,time,uuid,threading,concurrent.futures,urllib.request,urllib.error,base64,sqlite3
from pathlib import Path
from cryptography.hazmat.primitives.asymmetric import rsa,padding
from cryptography.hazmat.primitives import serialization,hashes
import activation_server as server
class ActivationTests(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.key=rsa.generate_private_key(public_exponent=65537,key_size=2048);cls.pub=cls.key.public_key().public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo);cls.clock=1700000000
 def setUp(self):
  self.temp=tempfile.TemporaryDirectory();self.db=Path(self.temp.name)/'bindings.sqlite';self.a=server.Authority(self.key,self.db,self.pub,lambda:self.clock)
 def tearDown(self):self.temp.cleanup()
 def ticket(self,end=None,nonce=None,tier='STANDARD',header='MONTANA4'):
  return server.sign(self.key,'%s|%s|%s|%s'%(header,end if end is not None else self.clock+600,nonce or uuid.uuid4().hex,tier))
 def status(self,expected,callback):
  with self.assertRaises(server.ActivationError) as e:callback()
  self.assertEqual(e.exception.status,expected)
 def test_first_use_and_idempotent_retry(self):
  key=self.ticket();receipt=self.a.activate(key,'a'*64);self.assertEqual(self.a.activate(key,'a'*64),receipt)
  parts=receipt.split('.');payload=base64.urlsafe_b64decode(parts[0]+'='*(-len(parts[0])%4));sig=base64.urlsafe_b64decode(parts[1]+'='*(-len(parts[1])%4));self.key.public_key().verify(sig,payload,padding.PKCS1v15(),hashes.SHA256());f=payload.decode().split('|');self.assertEqual((f[0],f[3],f[4]),('MONTANA5','STANDARD','a'*64));self.status(409,lambda:self.a.activate(key,'b'*64))
 def test_persistence_after_restart(self):
  key=self.ticket();receipt=self.a.activate(key,'a'*64);other=server.Authority(self.key,self.db,self.pub,lambda:self.clock);self.assertEqual(other.activate(key,'a'*64),receipt);self.status(409,lambda:other.activate(key,'b'*64))
 def test_concurrent_first_use_only_one_installation_wins(self):
  key=self.ticket();gate=threading.Barrier(16)
  def activate(i):
   hwid=('%064x'%(i+1));gate.wait()
   try:return hwid,self.a.activate(key,hwid)
   except server.ActivationError as e:return hwid,e.status
  with concurrent.futures.ThreadPoolExecutor(max_workers=16) as pool:answers=list(pool.map(activate,range(16)))
  winners=[(h,v) for h,v in answers if isinstance(v,str)];self.assertEqual(len(winners),1);self.assertTrue(all(v==409 for h,v in answers if h!=winners[0][0]));self.assertEqual(self.a.activate(key,winners[0][0]),winners[0][1])
 def test_expired_never_creates_binding(self):
  for end in [1,self.clock-1,self.clock]:self.status(410,lambda:self.a.activate(self.ticket(end=end),'a'*64))
  with sqlite3.connect(self.db) as c:self.assertEqual(c.execute('SELECT count(*) FROM installations').fetchone()[0],0)
 def test_redeemed_receipt_remains_active_after_ticket_deadline(self):
  key=self.ticket(end=self.clock+1);receipt=self.a.activate(key,'a'*64);self.a.clock=lambda:self.clock+1;self.assertEqual(self.a.activate(key,'a'*64),receipt)
 def test_installation_id_validation(self):
  key=self.ticket()
  for bad in [None,'','a'*63,'a'*65,'A'*64,'g'*64,'MHW1-'+'a'*64]:self.status(400,lambda:self.a.activate(key,bad))
 def test_signature_and_schema_rejection(self):
  key=self.ticket();payload,sig=key.split('.');self.status(403,lambda:self.a.activate(payload+'.'+('A' if sig[0]!='A' else 'B')+sig[1:],'a'*64))
  for ticket in [self.ticket(header='MONTANA3'),self.ticket(tier='OWNER'),self.ticket(nonce='x'*32),self.ticket(end=253402214401)]:
   with self.assertRaises(server.ActivationError):self.a.activate(ticket,'a'*64)
  for key in ['',None,'x'*4097,'a.b.c']:
   with self.assertRaises(server.ActivationError):self.a.activate(key,'a'*64)
 def test_ticket_nonce_conflict_and_media(self):
  nonce=uuid.uuid4().hex;ticket=self.ticket(nonce=nonce,tier='MEDIA');receipt=self.a.activate(ticket,'a'*64);payload=base64.urlsafe_b64decode(receipt.split('.')[0]+'='*(-len(receipt.split('.')[0])%4)).decode();self.assertIn('|MEDIA|',payload);self.status(409,lambda:self.a.activate(self.ticket(nonce=nonce,end=self.clock+1200),'a'*64))
 def test_owner_key_must_match(self):
  with self.assertRaises(ValueError):server.Authority(self.key,self.db,b'incorrect-public-key')
 def test_owner_private_pem_and_xml_import(self):
  pem=Path(self.temp.name)/'owner.pem';pem.write_bytes(self.key.private_bytes(serialization.Encoding.PEM,serialization.PrivateFormat.PKCS8,serialization.NoEncryption()));self.assertEqual(server.load_private(pem).private_numbers(),self.key.private_numbers());n=self.key.private_numbers();values={'Modulus':n.public_numbers.n,'Exponent':n.public_numbers.e,'P':n.p,'Q':n.q,'DP':n.dmp1,'DQ':n.dmq1,'InverseQ':n.iqmp,'D':n.d};xml=Path(self.temp.name)/'owner.xml';xml.write_text('<RSAKeyValue>'+''.join('<%s>%s</%s>'%(k,base64.b64encode(v.to_bytes((v.bit_length()+7)//8,'big')).decode(),k)for k,v in values.items())+'</RSAKeyValue>');self.assertEqual(server.load_private(xml).private_numbers(),n)
 def test_old_hwid_binding_cannot_be_reused(self):
  nonce=uuid.uuid4().hex;ticket=self.ticket(nonce=nonce)
  with sqlite3.connect(self.db) as c:
   c.execute('CREATE TABLE bindings (nonce TEXT PRIMARY KEY)');c.execute('INSERT INTO bindings VALUES (?)',(nonce,))
  self.status(409,lambda:self.a.activate(ticket,'a'*64))
 def test_reinstall_requires_new_key(self):
  key=self.ticket();old=self.a.activate(key,'a'*64);self.status(409,lambda:self.a.activate(key,'b'*64))
  fresh=self.a.activate(self.ticket(),'b'*64);self.assertNotEqual(old,fresh)
 def test_http_contract(self):
  http=server.LimitedServer(('127.0.0.1',0),self.a);thread=threading.Thread(target=http.serve_forever,daemon=True);thread.start();url='http://127.0.0.1:%s/v1/activate'%http.server_address[1];ticket=self.ticket()
  def post(data):return urllib.request.urlopen(urllib.request.Request(url,data=json.dumps(data).encode(),headers={'Content-Type':'application/json'}),timeout=5)
  try:
   with post({'key':ticket,'installation_id':'a'*64}) as response:result=json.load(response);self.assertIn('license',result)
   with self.assertRaises(urllib.error.HTTPError) as e:post({'key':ticket,'installation_id':'b'*64})
   self.assertEqual(e.exception.code,409)
   with self.assertRaises(urllib.error.HTTPError) as e:post({'key':ticket})
   self.assertEqual(e.exception.code,400)
  finally:http.shutdown();http.server_close();thread.join(5)


if __name__=='__main__':unittest.main(verbosity=2)
