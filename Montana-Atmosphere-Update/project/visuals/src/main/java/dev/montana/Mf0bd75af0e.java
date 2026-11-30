package dev.montana;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Selective policy VM, NOT a modified JVM. No debugging/injection/process hooks.
 * The embedded AES key is recoverable by a local analyst: encryption obscures the
 * stored policy, it does not establish a trusted execution boundary. */
final class Mf0bd75af0e {
    private static final String RESOURCE = "/META-INF/montana/efdae69879e2929c3c752bf8.pbox";
    private static final String KEY = "xWh6qbb+wKa+JbnPNVea+fB3ZRFEVXJqtgDBYGvsXzU=";
    private static final String DIGEST = "f866a3378dcffac55b5396787bb59d0910df2bfdeb47d504aa5ec00b834ffb1b";
    private static final String BUILD = "efdae69879e2929c3c752bf8";
    private static long[][] literals;
    private static final int[][][] CODE = open();
    private static final long[][] LITERALS = literals;
    private static final int REGISTERS = 16;

    private static int[][][] open() {
        try (InputStream in = Mf0bd75af0e.class.getResourceAsStream(RESOURCE)) {
            if (in == null) return null;
            byte[] envelope = in.readNBytes(65537);
            if (envelope.length < 36 || envelope.length > 65536) return null;
            if (!MessageDigest.isEqual(MessageDigest.getInstance("SHA-256").digest(envelope), HexFormat.of().parseHex(DIGEST))) return null;
            ByteBuffer b = ByteBuffer.wrap(envelope);
            if (b.getInt() != 0x4d565031) return null;
            byte[] nonce = new byte[12]; b.get(nonce);
            byte[] encrypted = new byte[b.remaining()]; b.get(encrypted);
            byte[] key = Base64.getDecoder().decode(KEY);
            byte[] clear = null;
            try {
                Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
                c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
                c.updateAAD(("Montana.PolicyBox.v1:" + BUILD).getBytes(StandardCharsets.UTF_8));
                clear = c.doFinal(encrypted);
                try (DataInputStream data = new DataInputStream(new ByteArrayInputStream(clear))) {
                    if (data.readInt() != 0x4d564231 || data.readUnsignedByte() != 2) return null;
                    int[][][] result = new int[2][][];
                    long[][] values = new long[2][];
                    for (int f = 0; f < result.length; f++) {
                        int count = data.readUnsignedShort();
                        if (count < 1 || count > 128) return null;
                        result[f] = new int[count][4]; values[f] = new long[count];
                        for (int i = 0; i < count; i++) {
                            for (int j = 0; j < 4; j++) result[f][i][j] = data.readUnsignedByte();
                            values[f][i] = data.readLong();
                            if (result[f][i][1] >= 16 || result[f][i][2] >= 16 || result[f][i][3] >= 16) return null;
                        }
                    }
                    if (data.available() != 0) return null;
                    literals = values;
                    return result;
                }
            } finally {
                Arrays.fill(key, (byte)0);
                if (clear != null) Arrays.fill(clear, (byte)0);
            }
        } catch (Exception rejected) {
            return null; // Missing, malformed or changed policy never grants access.
        }
    }

    static boolean p(int entry, long... args) {
        if (CODE == null || LITERALS == null || entry < 0 || entry >= CODE.length) return false;
        long[] r = new long[REGISTERS];
        int[][] code = CODE[entry]; long[] immediates = LITERALS[entry];
        for (int ip = 0; ip < code.length; ip++) {
            int[] ins = code[ip]; int dst = ins[1], a = ins[2], b = ins[3];
            long v = immediates[ip];
            switch (ins[0]) {
                case 209: if (v < 0 || v >= args.length) return false; r[dst] = args[(int)v]; break;
                case 49: r[dst] = v; break;
                case 228: r[dst] = (r[a] != 0 || r[b] != 0) ? 1 : 0; break;
                case 131: r[dst] = (r[a] != 0 && r[b] != 0) ? 1 : 0; break;
                case 216: r[dst] = r[a] < r[b] ? 1 : 0; break;
                case 238: r[dst] = r[a] > r[b] ? 1 : 0; break;
                case 231: r[dst] = r[a] <= r[b] ? 1 : 0; break;
                case 132: r[dst] = r[a] >= r[b] ? 1 : 0; break;
                case 174: return r[a] == 1 && ip == code.length - 1;
                default: return false;
            }
        }
        return false;
    }
}
