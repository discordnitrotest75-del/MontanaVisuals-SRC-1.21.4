import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import java.io.*;

// Owner-side build/test helper. Never included in the production mod.
public final class BuildTools {
    public static void main(String[] a) throws Exception {
        if (a[0].equals("seal")) {
            byte[] plain = Files.readAllBytes(Path.of(a[1]));
            byte[] key = Base64.getDecoder().decode(a[3]); byte[] nonce = new byte[12];
            new SecureRandom().nextBytes(nonce);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            c.updateAAD(("Montana.PolicyBox.v1:" + a[4]).getBytes(StandardCharsets.UTF_8));
            try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(Path.of(a[2])))) {
                out.writeInt(0x4d565031); out.write(nonce); out.write(c.doFinal(plain));
            }
            Arrays.fill(key, (byte)0); Arrays.fill(plain, (byte)0); return;
        }
        if (!a[0].equals("fixtures")) throw new IllegalArgumentException("mode");
        Path dir = Path.of(a[1]); Files.createDirectories(dir);
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA"); gen.initialize(2048);
        KeyPair pair = gen.generateKeyPair(); // Fresh test-only key, private part never written to disk.
        Files.writeString(dir.resolve("test-public.txt"), Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()));
        long now = System.currentTimeMillis()/1000;
        String id = "0123456789abcdef0123456789abcdef";
        Properties p = new Properties(); p.setProperty("now", Long.toString(now));
        String[][] cases = {
            {"legacy", "MONTANA1|"+253402214400L+"|"+id},
            {"legacy2","MONTANA2|"+253402214400L+"|"+id+"|STANDARD"},
            {"standard", "MONTANA5|"+253402214400L+"|"+id+"|STANDARD|"+"a".repeat(64)},
            {"media", "MONTANA5|"+253402214400L+"|"+id+"|MEDIA|"+"a".repeat(64)},
            {"expired", "MONTANA5|1|"+id+"|STANDARD|"+"a".repeat(64)},
            {"boundary", "MONTANA5|"+now+"|"+id+"|STANDARD|"+"a".repeat(64)},
            {"bad-tier", "MONTANA5|"+253402214400L+"|"+id+"|OWNER|"+"a".repeat(64)},
            {"bad-header", "MONTANA9|"+253402214400L+"|"+id+"|STANDARD|"+"a".repeat(64)},
            {"bad-id", "MONTANA5|"+253402214400L+"|ABC|STANDARD|"+"a".repeat(64)},
            {"bad-number", "MONTANA5|abc|"+id+"|STANDARD|"+"a".repeat(64)},
            {"overflow", "MONTANA5|9223372036854775808|"+id+"|STANDARD|"+"a".repeat(64)},
            {"far-future", "MONTANA5|253402214401|"+id+"|STANDARD|"+"a".repeat(64)},
            {"missing-field", "MONTANA5|"+253402214400L+"|"+id},
            {"extra-field", "MONTANA5|"+253402214400L+"|"+id+"|STANDARD|"+"a".repeat(64)+"|x"}
        };
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        for (String[] entry : cases) {
            byte[] data = entry[1].getBytes(StandardCharsets.UTF_8);
            Signature sign = Signature.getInstance("SHA256withRSA"); sign.initSign(pair.getPrivate()); sign.update(data);
            p.setProperty(entry[0], enc.encodeToString(data)+"."+enc.encodeToString(sign.sign()));
        }
        for(int i=0;i<64;i++){char[] hash="a".repeat(64).toCharArray();hash[i]='b';byte[] data=("MONTANA5|"+253402214400L+"|"+id+"|STANDARD|"+new String(hash)).getBytes(StandardCharsets.UTF_8);Signature signer=Signature.getInstance("SHA256withRSA");signer.initSign(pair.getPrivate());signer.update(data);p.setProperty("device-position-"+i,enc.encodeToString(data)+"."+enc.encodeToString(signer.sign()));}
        String valid = p.getProperty("standard"); int dot = valid.indexOf('.');
        byte[] sig = Base64.getUrlDecoder().decode(valid.substring(dot+1)); sig[0] ^= 1;
        p.setProperty("bad-signature", valid.substring(0,dot+1)+enc.encodeToString(sig));
        try (OutputStream out = Files.newOutputStream(dir.resolve("vectors.properties"))) { p.store(out, "Ephemeral test vectors; not production licenses"); }
    }
}
