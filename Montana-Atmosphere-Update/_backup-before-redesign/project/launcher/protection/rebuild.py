#!/usr/bin/env python3
"""Owner-side selective policy VM builder. Python 3 + JDK 21 or newer, no dependencies/network.
Not a JVM fork, generic class obfuscator, or trusted execution system.
The Java AES key is embedded in the mod and is NOT a secret from its recipient.
"""
from pathlib import Path
import argparse,base64,hashlib,json,os,re,secrets,shutil,struct,subprocess,tempfile,zipfile
ROOT=Path(__file__).resolve().parent.parent
HERE=Path(__file__).resolve().parent

def run(args):
 r=subprocess.run([str(a) for a in args],capture_output=True,text=True,encoding='utf-8',errors='replace')
 if r.returncode:raise RuntimeError(r.stdout+'\n'+r.stderr)
 return r.stdout.strip()

def main():
 parser=argparse.ArgumentParser(description=__doc__)
 parser.add_argument('--java',default='java')
 parser.add_argument('--input',type=Path,default=ROOT/'payload/Montana-Visuals-Standard-0.9.9-beta+1.21.4.jar')
 args=parser.parse_args(); java=args.java
 jar=args.input.resolve(); original_hash=hashlib.sha256(jar.read_bytes()).hexdigest()
 build=secrets.token_hex(12);name='M'+secrets.token_hex(5)
 resource='META-INF/montana/'+build+'.pbox'
 key=base64.b64encode(secrets.token_bytes(32)).decode()
 names=['INPUT','CONST','OR','AND','LT','GT','LE','GE','RETURN']
 opcodes=dict(zip(names,secrets.SystemRandom().sample(range(1,256),len(names))))
 regs=list(range(16));secrets.SystemRandom().shuffle(regs)
 def encode(instructions):
  b=bytearray(struct.pack('>H',len(instructions)))
  for op,d,a,c,lit in instructions:b.extend(struct.pack('>BBBBq',opcodes[op],regs[d],regs[a],regs[c],lit))
  return b
 def ins(op,d=0,a=0,b=0,v=0):return (op,d,a,b,v)
 validate=[ins('INPUT',i,v=i) for i in range(5)]+[
  ins('OR',5,0,1),ins('AND',6,5,2),ins('CONST',7,v=0),ins('GT',8,3,7),ins('AND',6,6,8),
  ins('CONST',9,v=253402214400),ins('LE',8,3,9),ins('AND',6,6,8),ins('GE',8,4,7),
  ins('AND',6,6,8),ins('LT',8,4,3),ins('AND',6,6,8),ins('RETURN',a=6)]
 allowed=[ins('INPUT',i,v=i) for i in range(3)]+[
  ins('CONST',3,v=0),ins('GE',4,2,3),ins('LT',5,2,1),ins('AND',4,4,5),ins('AND',4,4,0),ins('RETURN',a=4)]
 raw=struct.pack('>IB',0x4d564231,2)+encode(validate)+encode(allowed)
 original=(HERE/'License.original.java.txt').read_text(encoding='utf-8')
 public=re.search(r'PUBLIC_KEY="([^"]+)"',original).group(1)
 # Source is the strict paid HWID verifier, not an older portable template.
 previous=re.search(r'final class (M[0-9a-f]+)',(ROOT.parent/'visuals/src/main/java/dev/montana/Mf0bd75af0e.java').read_text()).group(1)
 if 'MONTANA2' not in original or 'DeviceIdentity.read(gameDir)' in original:raise RuntimeError('Local verifier missing')
 license=original.replace(previous+'.p',name+'.p')
 # Reject any input owner/changed public-key mismatch before replacing a class.
 with zipfile.ZipFile(jar) as z:
  if base64.b64decode(public) is None or public.encode() not in z.read('dev/montana/License.class'):raise RuntimeError('Production RSA public key mismatch')
  if not re.search(rb'requireLicense\s*=\s*true',z.read('montana-build.properties')):raise RuntimeError('Only a Standard requireLicense=true build is supported')
  if any(re.match(r'META-INF/[^/]+\.(SF|RSA|DSA|EC)$',n,re.I) for n in z.namelist()):raise RuntimeError('Signed JAR requires its owner signing pipeline; refusing to invalidate it')
 logs=[]
 with tempfile.TemporaryDirectory(prefix='montana-policy-build-') as temp:
  tmp=Path(temp);tools=tmp/'tools';tools.mkdir()
  javac=[java,'--module','jdk.compiler/com.sun.tools.javac.Main','--release','21','-encoding','UTF-8']
  run(javac+['-d',tools,HERE/'BuildTools.java'])
  plain=tmp/'plain';plain.write_bytes(raw);blob=tmp/'program.pbox'
  run([java,'-cp',tools,'BuildTools','seal',plain,blob,key,build])
  digest=hashlib.sha256(blob.read_bytes()).hexdigest()
  template=(HERE/'PolicyBox.java.in').read_text()
  # Fields must be ordered before open(): the decoder initializes the literals once.
  template=template.replace('private static final int[][][] CODE = open();\n    private static final long[][] LITERALS = literals;\n    private static long[][] literals;','private static long[][] literals;\n    private static final int[][][] CODE = open();\n    private static final long[][] LITERALS = literals;')
  replace={'NAME':name,'RESOURCE':resource,'KEY':key,'DIGEST':digest,'BUILD':build,**{k:str(v) for k,v in opcodes.items()}}
  vm=template
  for k,v in replace.items():vm=vm.replace('__'+k+'__',v)
  if '__' in vm:raise RuntimeError('Unexpanded VM template')
  generated=HERE/'generated';generated.mkdir(exist_ok=True)
  for oldfile in generated.glob('*'):oldfile.unlink()
  (generated/'License.java').write_text(license,encoding='utf-8')
  (generated/(name+'.java')).write_text(vm,encoding='utf-8')
  classes=tmp/'classes';classes.mkdir()
  run(javac+['-d',classes,generated/'License.java',generated/(name+'.java'),ROOT.parent/'visuals/src/main/java/dev/montana/util/LicenseClock.java',ROOT.parent/'visuals/src/main/java/dev/montana/util/DeviceIdentity.java'])
  production_classes=[f for f in classes.rglob('*.class')]
  assert len(production_classes)==4
  for f in production_classes:assert struct.unpack('>H',f.read_bytes()[6:8])[0]==65
  dest=classes/resource;dest.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(blob,dest)
  # No production private key is used. Valid-signature vectors use a separate ephemeral test identity.
  fixtures=tmp/'fixtures';run([java,'-cp',tools,'BuildTools','fixtures',fixtures])
  testpub=(fixtures/'test-public.txt').read_text()
  harness=(HERE/'GuardSelfTest.java.in').read_text().replace('__NAME__',name)
  testsrc=tmp/'GuardSelfTest.java';testsrc.write_text(harness)
  run(javac+['-cp',classes,'-d',classes,testsrc])
  logs.append(run([java,'-cp',classes,'dev.montana.GuardSelfTest',fixtures,'production']))
  testclasses=tmp/'testclasses';shutil.copytree(classes,testclasses)
  testlicense=tmp/'testsource/License.java';testlicense.parent.mkdir();testlicense.write_text(license.replace(public,testpub))
  # Test-only collector stub, compiled only in isolated testclasses, never distributed.
  run(javac+['-cp',testclasses,'-d',testclasses,testlicense])
  logs.append(run([java,'-cp',testclasses,'dev.montana.GuardSelfTest',fixtures,'test-key']))
  variants={
   'missing':None,
   'truncated':blob.read_bytes()[:20],
   'oversized':b'x'*65537,
   'bit-flip':blob.read_bytes()[:-1]+bytes([blob.read_bytes()[-1]^1]),
  }
  for label,content in variants.items():
   if content is None:(testclasses/resource).unlink()
   else:(testclasses/resource).write_bytes(content)
   result=run([java,'-cp',testclasses,'dev.montana.GuardSelfTest',fixtures,'deny-resource'])
   logs.append(label+': '+result)
  # A structurally resealed invalid opcode is also rejected by the bounded interpreter.
  malformed=bytearray(raw);malformed[7]=next(i for i in range(256) if i not in opcodes.values())
  plain.write_bytes(malformed);badblob=tmp/'malformed.pbox'
  run([java,'-cp',tools,'BuildTools','seal',plain,badblob,key,build])
  badvm=tmp/(name+'.java');badvm.write_text(vm.replace(digest,hashlib.sha256(badblob.read_bytes()).hexdigest()))
  run(javac+['-cp',testclasses,'-d',testclasses,badvm]);shutil.copyfile(badblob,testclasses/resource)
  # Only validation entry is malformed; generic deny-resource tests also check allowed.
  deny_src=tmp/'PolicyMalformedTest.java';deny_src.write_text('package dev.montana; public class PolicyMalformedTest {public static void main(String[] a){if('+name+'.p(0,1,0,1,2000000001L,2000000000L))throw new AssertionError("bad opcode accepted");System.out.println("PASS unknown opcode denied");}}')
  run(javac+['-cp',testclasses,'-d',testclasses,deny_src]);logs.append(run([java,'-cp',testclasses,'dev.montana.PolicyMalformedTest']))
  # Ensure external properties cannot turn off licensing; protected class has a constant paid policy.
  assert 'REQUIRE_LICENSE=true' in license and 'loadBuildPolicy' not in license
  marker={'format':1,'kind':'selective-policy-vm','build_id':build,'vm_class':'dev/montana/'+name+'.class','resource':resource,'java_release':21,'original_rsa_public_key_sha256':hashlib.sha256(base64.b64decode(public)).hexdigest(),'policy_sha256':digest,'not_a_custom_jvm':True}
  out=tmp/'protected.jar';prior=None
  with zipfile.ZipFile(jar) as z,zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED,compresslevel=6) as w:
   if 'META-INF/montana-protection.json' in z.namelist():prior=json.loads(z.read('META-INF/montana-protection.json'))
   exclude={'dev/montana/License.class','dev/montana/util/DeviceIdentity.class','dev/montana/util/LicenseClock.class','META-INF/montana-protection.json'}
   if prior:exclude.update([prior['vm_class'],prior['resource']])
   preserved=0
   for info in z.infolist():
    if info.filename not in exclude:w.writestr(info,z.read(info.filename));preserved+=1
   for f in production_classes:w.writestr(f.relative_to(classes).as_posix(),f.read_bytes())
   w.writestr(resource,blob.read_bytes());w.writestr('META-INF/montana-protection.json',json.dumps(marker,indent=2))
  with zipfile.ZipFile(jar) as old,zipfile.ZipFile(out) as new:
   assert new.testzip() is None
   for n in old.namelist():
    if n not in exclude:assert old.read(n)==new.read(n),n
   assert new.read('fabric.mod.json')==old.read('fabric.mod.json')
   assert all('GuardSelfTest' not in n and 'BuildTools' not in n for n in new.namelist())
   assert public.encode() in new.read('dev/montana/License.class')
  # Preserve public API descriptors, not bytecode implementation. No private key material in the mod.
  output_hash=hashlib.sha256(out.read_bytes()).hexdigest()
  staged=jar.with_suffix('.jar.tmp');shutil.copyfile(out,staged);os.replace(staged,jar)
  shutil.copyfile(blob,generated/'program.pbox')
  (HERE/'payload.sha256').write_text(output_hash+'  '+jar.name+'\n')
  report={'build':marker,'java_compilation':'passed --release 21','execution_runtime':run([java,'-version']) or 'See java-version.txt','input_sha256':original_hash,'output_sha256':output_hash,'preserved_original_entries':preserved,'tests':logs,'limitations':['Not a JVM fork or Argentoz implementation','AES key is recoverable from shipped code; not a trust anchor','Local code/clock can be patched by a sufficiently capable analyst','Full Fabric/Mixin game integration not executed','Windows launcher C# compilation not executed','No game startup/FPS benchmark or comparative crack-resistance claim'],'private_production_signing_key_used':False}
  (HERE/'test-report.json').write_text(json.dumps(report,indent=2,ensure_ascii=False))
  jv=subprocess.run([java,'-version'],capture_output=True,text=True);(HERE/'java-version.txt').write_text(jv.stdout+jv.stderr)
  (HERE/'test-output.txt').write_text('\n'.join(logs)+'\n')
  print('\n'.join(logs));print('Replaced paid Standard JAR:',jar.name);print('SHA256:',output_hash)
  print('Original non-license classes/resources preserved:',preserved)
if __name__=='__main__':main()
