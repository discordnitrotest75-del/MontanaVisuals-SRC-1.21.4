package dev.montana.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.montana.Montana;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.concurrent.atomic.AtomicReference;

/**
 * «Снегопад» (default menu wallpaper) as a real looping video. JPEG frames are packed in assets/montana/wallpaper/snowfall.mvw
 * (int magic "MVW1", count, fps, width, height, int[count] lengths, frame data). A daemon thread decodes only the frame
 * that is needed right now; the render thread uploads it into one GL texture. Until the first frame is ready the caller
 * keeps showing its fallback, so there is never a black flash. The file is a seamless 10 s loop (tools/make_mvw.py).
 */
public final class VideoWallpaper {
    private static final String RES = "/assets/montana/wallpaper/snowfall.mvw";
    private static final int MAGIC = 0x4D565731;
    private static volatile byte[][] frames;
    private static volatile int fps = 30, vw = 16, vh = 9;
    private static volatile boolean started, failed;
    private static volatile int want = -1;
    private static volatile long lastUse;
    private static final AtomicReference<Decoded> READY = new AtomicReference<>();
    private static int glId = -1, shown = -1;

    private record Decoded(int index, ByteBuffer pixels, int w, int h) {}

    private VideoWallpaper() {}

    /** GL texture id with the frame at {@code seconds}, or -1 while unavailable. lite = every second frame (half the decode work). */
    public static int texture(float seconds, boolean lite) {
        if (failed) return -1;
        if (!started) start();
        byte[][] fr = frames;
        if (fr == null || fr.length == 0) return -1;
        lastUse = System.currentTimeMillis();
        int f = (int) ((long) (seconds * fps) % fr.length);
        want = lite ? f & ~1 : f;
        Decoded d = READY.getAndSet(null);
        if (d != null) {
            try { upload(d); } finally { STBImage.stbi_image_free(d.pixels()); }
        }
        return shown >= 0 ? glId : -1;
    }

    public static float aspect() { return vh > 0 ? (float) vw / vh : 16f / 9f; }

    private static synchronized void start() {
        if (started) return;
        started = true;
        lastUse = System.currentTimeMillis();
        Thread t = new Thread(VideoWallpaper::run, "Montana wallpaper video");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        t.start();
    }

    private static void run() {
        try (InputStream raw = VideoWallpaper.class.getResourceAsStream(RES)) {
            if (raw == null) { failed = true; return; }
            DataInputStream in = new DataInputStream(new BufferedInputStream(raw, 1 << 16));
            if (in.readInt() != MAGIC) { failed = true; return; }
            int count = in.readInt();
            fps = Math.max(1, in.readInt());
            vw = in.readInt();
            vh = in.readInt();
            int[] len = new int[count];
            for (int i = 0; i < count; i++) len[i] = in.readInt();
            byte[][] fr = new byte[count][];
            for (int i = 0; i < count; i++) { fr[i] = new byte[len[i]]; in.readFully(fr[i]); }
            frames = fr;
        } catch (Throwable e) {
            failed = true;
            Montana.LOG.warn("Video wallpaper unavailable, using the still image", e);
            return;
        }
        int decoded = -1;
        while (!failed) {
            int w = want;
            boolean idle = System.currentTimeMillis() - lastUse > 1500;
            if (!idle && w >= 0 && w != decoded && READY.get() == null) {
                Decoded d = decode(w, frames[w]);
                if (d == null) { failed = true; Montana.LOG.warn("Video wallpaper frame decode failed: {}", STBImage.stbi_failure_reason()); return; }
                decoded = w;
                READY.set(d);
            } else {
                try { Thread.sleep(idle ? 120 : 3); } catch (InterruptedException e) { return; }
            }
        }
    }

    private static Decoded decode(int index, byte[] jpg) {
        ByteBuffer src = MemoryUtil.memAlloc(jpg.length);
        try (MemoryStack st = MemoryStack.stackPush()) {
            src.put(jpg).flip();
            IntBuffer w = st.mallocInt(1), h = st.mallocInt(1), ch = st.mallocInt(1);
            ByteBuffer px = STBImage.stbi_load_from_memory(src, w, h, ch, 4);
            return px == null ? null : new Decoded(index, px, w.get(0), h.get(0));
        } finally {
            MemoryUtil.memFree(src);
        }
    }

    private static void upload(Decoded d) {
        RenderSystem.assertOnRenderThread();
        boolean fresh = glId < 0;
        if (fresh) glId = TextureUtil.generateTextureId();
        GlStateManager._activeTexture(GL13.GL_TEXTURE0);
        GlStateManager._bindTexture(glId);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        if (fresh) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, d.w(), d.h(), 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, d.pixels());
        } else {
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, d.w(), d.h(), GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, d.pixels());
        }
        shown = d.index();
    }
}
