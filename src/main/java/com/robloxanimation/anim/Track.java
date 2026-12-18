package com.robloxanimation.anim;

import java.util.ArrayList;
import java.util.List;

/** Generic keyframe track of float arrays. */
public final class Track {
    private final float[] times;
    private final float[][] vals;
    private final Ease[] eases;

    private Track(float[] t, float[][] v, Ease[] e) { times = t; vals = v; eases = e; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private final List<Float> t = new ArrayList<>();
        private final List<float[]> v = new ArrayList<>();
        private final List<Ease> e = new ArrayList<>();

        public Builder key(float time, Ease ease, float... values) {
            t.add(time); v.add(values.clone()); e.add(ease); return this;
        }
        public Builder key(float time, Ease ease, Pose p) { return key(time, ease, p.v); }

        public Track build() {
            int n = t.size();
            float[] ts = new float[n];
            for (int i = 0; i < n; i++) ts[i] = t.get(i);
            return new Track(ts, v.toArray(new float[0][]), e.toArray(new Ease[0]));
        }
    }

    public void eval(double time, float[] out) {
        int n = times.length;
        if (time <= times[0]) { System.arraycopy(vals[0], 0, out, 0, out.length); return; }
        if (time >= times[n - 1]) { System.arraycopy(vals[n - 1], 0, out, 0, out.length); return; }
        int i = 0;
        while (i + 1 < n && times[i + 1] <= time) i++;
        float[] a = vals[i], b = vals[i + 1];
        Ease ease = eases[i + 1];
        if (ease == Ease.CUT) { System.arraycopy(a, 0, out, 0, out.length); return; }
        float f = (float) ((time - times[i]) / (times[i + 1] - times[i]));
        if (ease == Ease.SMOOTH) f = f * f * f * (f * (f * 6 - 15) + 10);
        for (int k = 0; k < out.length; k++) out[k] = a[k] + (b[k] - a[k]) * f;
    }
}
