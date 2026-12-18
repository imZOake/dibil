package com.robloxanimation.render;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormat;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Procedural football: a truncated icosahedron (12 dark pentagons + 20 light hexagons) built in code,
 * so no model or texture files are needed. "crack" pushes the panels apart like shattering glass.
 */
public final class BallRenderer {
    private static final class Face {
        final Vector3f[] pts;
        final Vector3f centre = new Vector3f();
        final boolean pentagon;
        Face(Vector3f[] pts, boolean pentagon) {
            this.pts = pts;
            this.pentagon = pentagon;
            for (Vector3f p : pts) centre.add(p);
            centre.div(pts.length);
        }
    }

    private static final List<Face> FACES = new ArrayList<>();
    private static final Vector3f LIGHT = new Vector3f(0.4f, 0.8f, 0.45f).normalize();

    static { build(); }

    private static void build() {
        float t = (float) ((1 + Math.sqrt(5)) / 2);
        float[][] raw = {
                {-1, t, 0}, {1, t, 0}, {-1, -t, 0}, {1, -t, 0},
                {0, -1, t}, {0, 1, t}, {0, -1, -t}, {0, 1, -t},
                {t, 0, -1}, {t, 0, 1}, {-t, 0, -1}, {-t, 0, 1}};
        Vector3f[] v = new Vector3f[12];
        for (int i = 0; i < 12; i++) v[i] = new Vector3f(raw[i][0], raw[i][1], raw[i][2]).normalize();

        float minD = Float.MAX_VALUE;
        for (int i = 0; i < 12; i++) for (int j = i + 1; j < 12; j++) minD = Math.min(minD, v[i].distance(v[j]));
        boolean[][] adj = new boolean[12][12];
        for (int i = 0; i < 12; i++) for (int j = 0; j < 12; j++)
            if (i != j && v[i].distance(v[j]) < minD * 1.01f) adj[i][j] = true;

        // pentagons: one per icosahedron vertex
        for (int i = 0; i < 12; i++) {
            List<Integer> nb = new ArrayList<>();
            for (int j = 0; j < 12; j++) if (adj[i][j]) nb.add(j);
            Vector3f axis = v[i];
            Vector3f ref = new Vector3f(v[nb.get(0)]).sub(new Vector3f(axis).mul(v[nb.get(0)].dot(axis))).normalize();
            final int vi = i;
            nb.sort((a, b) -> Float.compare(angle(axis, ref, v[a]), angle(axis, ref, v[b])));
            Vector3f[] pts = new Vector3f[5];
            for (int k = 0; k < 5; k++) {
                Vector3f nbp = v[nb.get(k)];
                pts[k] = new Vector3f(nbp).sub(v[vi]).div(3f).add(v[vi]).normalize();
            }
            FACES.add(new Face(pts, true));
        }
        // hexagons: one per icosahedron triangle
        for (int a = 0; a < 12; a++) for (int b = a + 1; b < 12; b++) for (int c = b + 1; c < 12; c++) {
            if (adj[a][b] && adj[b][c] && adj[a][c]) {
                int[] tri = {a, b, c};
                Vector3f[] pts = new Vector3f[6];
                for (int k = 0; k < 3; k++) {
                    Vector3f p = v[tri[k]], q = v[tri[(k + 1) % 3]];
                    pts[k * 2] = new Vector3f(q).sub(p).div(3f).add(p).normalize();
                    pts[k * 2 + 1] = new Vector3f(q).sub(p).mul(2f / 3f).add(p).normalize();
                }
                FACES.add(new Face(pts, false));
            }
        }
    }

    private static float angle(Vector3f axis, Vector3f ref, Vector3f w) {
        Vector3f proj = new Vector3f(w).sub(new Vector3f(axis).mul(w.dot(axis)));
        Vector3f cross = new Vector3f(ref).cross(proj);
        return (float) Math.atan2(cross.dot(axis), ref.dot(proj));
    }

    /**
     * @param silhouette if >= 0, draws the whole ball in this flat grey level (0 = black) for impact frames
     */
    public static void draw(Matrix4f view, float x, float y, float z, float radius,
                            float spinXDeg, float spinYDeg, float crack, float silhouette) {
        Matrix4f m = new Matrix4f(view).translate(x, y, z)
                .rotateY((float) Math.toRadians(spinYDeg)).rotateX((float) Math.toRadians(spinXDeg));
        Matrix3f rot = new Matrix3f().rotateY((float) Math.toRadians(spinYDeg)).rotateX((float) Math.toRadians(spinXDeg));
        float alpha = 1f - 0.25f * crack;

        BufferBuilder b = Draw.begin(VertexFormat.DrawMode.TRIANGLES);
        Vector3f tmp = new Vector3f();
        for (Face f : FACES) {
            Vector3f n = new Vector3f(f.centre).normalize();
            float push = crack * 0.45f;
            float ox = n.x * push, oy = n.y * push, oz = n.z * push;
            float light = 0.5f + 0.5f * Math.max(0f, rot.transform(new Vector3f(n)).dot(LIGHT));
            float base = f.pentagon ? 0.08f : 0.96f;
            float cr = base * light, cg = base * light, cb = base * light * (f.pentagon ? 1f : 1.02f);
            if (silhouette >= 0) { cr = cg = cb = silhouette; }

            // seam layer (dark, slightly inside) and panel layer (shrunk, on the surface)
            emit(b, m, f, n, radius * 0.985f, 1.0f, ox, oy, oz, silhouette >= 0 ? silhouette : 0.06f,
                    silhouette >= 0 ? silhouette : 0.06f, silhouette >= 0 ? silhouette : 0.07f, alpha, radius, tmp);
            float shrink = (f.pentagon ? 0.90f : 0.94f) - crack * 0.05f;
            emit(b, m, f, n, radius, shrink, ox, oy, oz, cr, cg, cb, alpha, radius, tmp);
        }
        Draw.finish(b);
    }

    private static void emit(BufferBuilder b, Matrix4f m, Face f, Vector3f n, float rad, float shrink,
                             float ox, float oy, float oz, float r, float g, float bl, float a,
                             float radius, Vector3f tmp) {
        float hx = n.x * rad + ox * radius, hy = n.y * rad + oy * radius, hz = n.z * rad + oz * radius;
        int cnt = f.pts.length;
        for (int i = 0; i < cnt; i++) {
            Vector3f p0 = f.pts[i], p1 = f.pts[(i + 1) % cnt];
            Draw.v(b, m, hx, hy, hz, r, g, bl, a);
            vertex(b, m, f, p0, rad, shrink, ox, oy, oz, radius, r, g, bl, a);
            vertex(b, m, f, p1, rad, shrink, ox, oy, oz, radius, r, g, bl, a);
        }
    }

    private static void vertex(BufferBuilder b, Matrix4f m, Face f, Vector3f p, float rad, float shrink,
                               float ox, float oy, float oz, float radius, float r, float g, float bl, float a) {
        float px = f.centre.x + (p.x - f.centre.x) * shrink;
        float py = f.centre.y + (p.y - f.centre.y) * shrink;
        float pz = f.centre.z + (p.z - f.centre.z) * shrink;
        // keep shrunk points on the sphere surface
        float len = (float) Math.sqrt(px * px + py * py + pz * pz);
        px = px / len * rad + ox * radius;
        py = py / len * rad + oy * radius;
        pz = pz / len * rad + oz * radius;
        Draw.v(b, m, px, py, pz, r, g, bl, a);
    }
}
