package dev.montana.fx;

import dev.montana.render.R2D;
import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** World -> screen projection using the matrices of the last rendered world frame. */
public final class Proj {
    private static final Matrix4f VIEW = new Matrix4f(), PROJ = new Matrix4f(), VP = new Matrix4f();
    private static double cx, cy, cz;
    private static boolean valid;
    private static final Vector4f V = new Vector4f();

    private Proj() {}

    public static void update(Matrix4f view, Matrix4f proj, double camX, double camY, double camZ) {
        VIEW.set(view); PROJ.set(proj); PROJ.mul(VIEW, VP);
        cx = camX; cy = camY; cz = camZ; valid = true;
    }

    /** Returns {x, y, depth} in R2D units or null when the point is behind the camera. */
    public static float[] toScreen(double x, double y, double z) {
        if (!valid) return null;
        V.set((float) (x - cx), (float) (y - cy), (float) (z - cz), 1f);
        VP.transform(V);
        if (V.w <= 0.05f) return null;
        float nx = V.x / V.w, ny = V.y / V.w;
        var win = MinecraftClient.getInstance().getWindow();
        float px = (nx * 0.5f + 0.5f) * win.getFramebufferWidth(), py = (1 - (ny * 0.5f + 0.5f)) * win.getFramebufferHeight();
        float u = R2D.unit();
        return new float[]{px / u, py / u, V.w};
    }
}
