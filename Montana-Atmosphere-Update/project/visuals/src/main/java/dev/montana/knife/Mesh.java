package dev.montana.knife;

/** Простая сетка из четырёхугольников с цветом в вершинах (без зависимостей от Minecraft). */
public final class Mesh {
    public float[] pos = new float[12 * 256];
    public int[] col = new int[4 * 256];
    public float[] nor = new float[3 * 256];
    public int n;

    private void grow() {
        if ((n + 1) * 12 > pos.length) {
            pos = java.util.Arrays.copyOf(pos, pos.length * 2);
            col = java.util.Arrays.copyOf(col, col.length * 2);
            nor = java.util.Arrays.copyOf(nor, nor.length * 2);
        }
    }

    /** Четырёхугольник; нормаль направляется «от» опорной точки ref. */
    public void quad(float[] a, float[] b, float[] c, float[] d, int ca, int cb, int cc, int cd, float[] ref) {
        grow();
        int i = n * 12;
        float[][] v = {a, b, c, d};
        float cx = 0, cy = 0, cz = 0;
        for (int k = 0; k < 4; k++) {
            pos[i + k * 3] = v[k][0];
            pos[i + k * 3 + 1] = v[k][1];
            pos[i + k * 3 + 2] = v[k][2];
            cx += v[k][0] / 4f;
            cy += v[k][1] / 4f;
            cz += v[k][2] / 4f;
        }
        col[n * 4] = ca;
        col[n * 4 + 1] = cb;
        col[n * 4 + 2] = cc;
        col[n * 4 + 3] = cd;
        // нормаль = (c-a) x (d-b)
        float ux = c[0] - a[0], uy = c[1] - a[1], uz = c[2] - a[2];
        float wx = d[0] - b[0], wy = d[1] - b[1], wz = d[2] - b[2];
        float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-9f) {
            nx = 0;
            ny = 0;
            nz = 1;
        } else {
            nx /= len;
            ny /= len;
            nz /= len;
        }
        if (ref != null && nx * (cx - ref[0]) + ny * (cy - ref[1]) + nz * (cz - ref[2]) < 0) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
        }
        nor[n * 3] = nx;
        nor[n * 3 + 1] = ny;
        nor[n * 3 + 2] = nz;
        n++;
    }

    /** Параллелепипед с вертикальным градиентом (снизу cb, сверху ct). */
    public void box(float cx, float cy, float cz, float hx, float hy, float hz, int cb, int ct) {
        float[][] p = new float[8][];
        for (int i = 0; i < 8; i++) p[i] = new float[]{cx + ((i & 1) == 0 ? -hx : hx), cy + ((i & 2) == 0 ? -hy : hy), cz + ((i & 4) == 0 ? -hz : hz)};
        float[] ref = {cx, cy, cz};
        int[] cl = new int[8];
        for (int i = 0; i < 8; i++) cl[i] = (i & 2) == 0 ? cb : ct;
        int[][] f = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        for (int[] q : f) quad(p[q[0]], p[q[1]], p[q[2]], p[q[3]], cl[q[0]], cl[q[1]], cl[q[2]], cl[q[3]], ref);
    }

    /**
     * Лезвие по линии обуха spine[] и линии кромки edge[] (одинаковое число точек).
     * Сечение — «клин»: обух толщиной 2*t, кромка нулевой толщины.
     */
    public void blade(float[][] spine, float[][] edge, float t, int[] sc, int[] ec) {
        for (int i = 0; i < spine.length - 1; i++) {
            float[] s0p = {spine[i][0],spine[i][1],t}, s0m = {spine[i][0],spine[i][1],-t};
            float[] s1p = {spine[i+1][0],spine[i+1][1],t}, s1m = {spine[i+1][0],spine[i+1][1],-t};
            float[] e0={edge[i][0],edge[i][1],0},e1={edge[i+1][0],edge[i+1][1],0};
            // A raised ridge and a narrow bevel create a defined cutting edge on both faces.
            float x0=spine[i][0]*.44f+edge[i][0]*.56f, y0=spine[i][1]*.44f+edge[i][1]*.56f;
            float x1=spine[i+1][0]*.44f+edge[i+1][0]*.56f, y1=spine[i+1][1]*.44f+edge[i+1][1]*.56f;
            float[] p0={x0,y0,t*.72f},p1={x1,y1,t*.72f},n0={x0,y0,-t*.72f},n1={x1,y1,-t*.72f};
            float[] front={x0,y0,-1},back={x0,y0,1};
            quad(s0p,p0,p1,s1p,sc[i],ec[i],ec[i+1],sc[i+1],front);
            quad(p0,e0,e1,p1,ec[i],sc[i],sc[i+1],ec[i+1],front);
            quad(s0m,s1m,n1,n0,sc[i],sc[i+1],ec[i+1],ec[i],back);
            quad(n0,n1,e1,e0,ec[i],ec[i+1],sc[i+1],sc[i],back);
            quad(s0p,s0m,s1m,s1p,sc[i],sc[i],sc[i+1],sc[i+1],new float[]{edge[i][0],edge[i][1],0});
        }
    }
}
