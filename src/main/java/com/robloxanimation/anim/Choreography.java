package com.robloxanimation.anim;

import static com.robloxanimation.anim.Ease.*;

/**
 * All timing data for the cinematic, in "timeline seconds" (0 .. 15.76) matching the reference video.
 * Everything here is plain data so it is easy to tune: change a number, rebuild, look again.
 *
 * Stage coordinates: the character stands at the origin, feet on y=0, facing +Z at yaw 0.
 * Cameras are given as eye point + target point + roll + fov, so no yaw/pitch maths is needed.
 */
public final class Choreography {
    public static final float DURATION = 15.76f;

    public record Freeze(float at, float duration) {}
    public enum ImpactType { WHITE, BLACK, YELLOW, INVERT, FLASH }
    public record Impact(float start, float end, ImpactType type) {}
    public enum Fx { DUST, RING, SPARKS, SHARDS, FLASH, S_CRACK, S_KICK, S_WHOOSH, S_LAND }
    public record FxEvent(float t, Fx kind, float x, float y, float z) {}

    /** Brief hold-frames (anime "hit stop"). Must be sorted by time. */
    public static final Freeze[] FREEZES = { new Freeze(2.05f, 0.10f), new Freeze(10.30f, 0.14f) };

    public static final Impact[] IMPACTS = {
            new Impact(2.05f, 2.22f, ImpactType.WHITE),
            new Impact(3.05f, 3.16f, ImpactType.YELLOW),
            new Impact(4.25f, 4.31f, ImpactType.INVERT),
            new Impact(10.30f, 10.46f, ImpactType.BLACK),
    };

    public static final FxEvent[] FX = {
            new FxEvent(0.30f, Fx.S_WHOOSH, 0, 0, 0),
            new FxEvent(2.10f, Fx.SHARDS, 1.1f, 1.0f, 1.6f),
            new FxEvent(2.10f, Fx.S_CRACK, 0, 0, 0),
            new FxEvent(2.10f, Fx.FLASH, 0, 0, 0),
            new FxEvent(2.30f, Fx.DUST, 0.35f, 0.05f, 0.35f),
            new FxEvent(3.05f, Fx.SPARKS, -1.3f, 0.9f, 0.3f),
            new FxEvent(4.25f, Fx.FLASH, 0, 0, 0),
            new FxEvent(4.25f, Fx.S_WHOOSH, 0, 0, 0),
            new FxEvent(7.55f, Fx.S_WHOOSH, 0, 0, 0),
            new FxEvent(10.30f, Fx.RING, 0.05f, 0.03f, 0.45f),
            new FxEvent(10.30f, Fx.SPARKS, 0.0f, 0.4f, 0.45f),
            new FxEvent(10.30f, Fx.S_KICK, 0, 0, 0),
            new FxEvent(10.30f, Fx.FLASH, 0, 0, 0),
            new FxEvent(10.50f, Fx.DUST, 0.0f, 0.05f, 0.3f),
            new FxEvent(11.05f, Fx.DUST, 0.0f, 0.05f, 0.0f),
            new FxEvent(11.05f, Fx.S_LAND, 0, 0, 0),
            new FxEvent(13.50f, Fx.DUST, 0.0f, 0.05f, 0.0f),
            new FxEvent(13.50f, Fx.S_WHOOSH, 0, 0, 0),
    };

    public static final float TOTAL_REAL;
    static {
        float s = DURATION;
        for (Freeze f : FREEZES) s += f.duration();
        TOTAL_REAL = s;
    }

    /** Converts real elapsed seconds into timeline seconds, pausing during freezes. */
    public static double timelineTime(double real) {
        double v = real;
        for (Freeze f : FREEZES) {
            if (v > f.at()) v = Math.max(f.at(), v - f.duration());
        }
        return v;
    }

    private static Pose P() { return new Pose(); }

    // ------------------------------------------------------------------ character
    public static final Track POSE = Track.builder()
            // 0-1 s: close-up, peek over the shoulder, then wide smile with arms raised
            .key(0.00f, LINEAR, P().root(0, 0, 0, 0, 0, 0).head(12, -30, 0).rArm(-10, 0, 95).lArm(0, 0, -95))
            .key(0.45f, SMOOTH, P().root(0, 0, 0, 0, -6, 0).head(-6, 0, 0).rArm(0, 0, 125).lArm(0, 0, -125))
            .key(0.99f, SMOOTH, P().root(0, 0, 0, 0, -8, 0).head(-8, 0, 3).rArm(0, 0, 130).lArm(0, 0, -130))
            // 1-1.75: crouched twist, looking up at the falling ball
            .key(1.00f, CUT, P().root(0, -0.35f, 0, 40, 35, 0).head(-35, 0, 0).rArm(-50, 0, 70).lArm(30, 0, -90).rLeg(-55, 0, 10).lLeg(25, 0, -15))
            .key(1.75f, SMOOTH, P().root(-0.2f, -0.5f, 0, 70, 45, 0).head(-30, 0, 0).rArm(-110, 0, 20).lArm(-100, 0, -10).rLeg(-70, 0, 8).lLeg(-30, 0, -8))
            // 2.25-3: foot traps the ball
            .key(2.25f, CUT, P().root(0, -0.2f, 0, 30, 30, 0).head(25, 0, 0).rArm(-30, 0, 40).lArm(0, 0, -50).rLeg(-80, 0, 5).lLeg(10, 0, -10))
            .key(2.70f, SMOOTH, P().root(0, -0.25f, 0, 25, 33, 0).head(28, 0, 0).rArm(-35, 0, 45).lArm(5, 0, -55).rLeg(-72, 0, 5).lLeg(12, 0, -10))
            // 3-4.25: airborne, loose pose beside the pistol
            .key(3.00f, CUT, P().root(0, 0.5f, 0, -20, 10, 12).head(0, 0, -10).rArm(-30, 0, 110).lArm(20, 0, -70).rLeg(-40, 0, 6).lLeg(35, 0, -10))
            .key(3.60f, SMOOTH, P().root(0.2f, 0.7f, 0, -60, 25, 25).head(10, 0, -12).rArm(-60, 0, 90).lArm(40, 0, -100).rLeg(-20, 0, 12).lLeg(50, 0, -20))
            // 4.25-5: arms folded over the head (three quick cuts)
            .key(4.25f, CUT, P().root(0, 0, 0, 0, 18, 0).head(32, 0, 0).rArm(-165, 0, 30).lArm(-165, 0, -30))
            .key(4.50f, CUT, P().root(0, 0, 0, 0, 8, 0).head(10, 0, 0).rArm(-150, 0, -25).lArm(-150, 0, 25))
            .key(4.75f, CUT, P().root(0, 0, 0, 0, 8, 0).head(10, 0, 0).rArm(-160, 0, -20).lArm(-160, 0, 20))
            // 5-7.5: seated, legs crossed, held pose with slight breathing
            .key(5.00f, CUT, P().root(0, -0.68f, 0, 0, 0, 0).head(5, 0, 0).rArm(-35, 0, 25).lArm(-35, 0, -25).rLeg(-85, -35, 20).lLeg(-85, 35, -20))
            .key(6.25f, SMOOTH, P().root(0, -0.68f, 0, 0, 2, 0).head(-2, 0, 0).rArm(-38, 0, 25).lArm(-38, 0, -25).rLeg(-85, -35, 20).lLeg(-85, 35, -20))
            .key(7.40f, SMOOTH, P().root(0, -0.68f, 0, 0, 0, 0).head(5, 0, 0).rArm(-35, 0, 25).lArm(-35, 0, -25).rLeg(-85, -35, 20).lLeg(-85, 35, -20))
            // 7.5-8.25: standing, limb passes the lens
            .key(7.50f, CUT, P().root(0, 0, 0, 20, 10, 0).head(0, 0, 0).rArm(-20, 0, 80).lArm(10, 0, -60))
            // 8.25-9.25: wind-up, kicking leg back, arms spread
            .key(8.25f, CUT, P().root(0, 0, 0, -30, 12, 0).head(0, 20, 0).rArm(-20, 0, 90).lArm(10, 0, -80).rLeg(35, 0, 4).lLeg(-10, 0, -4))
            .key(9.25f, SMOOTH, P().root(0, 0, 0, -30, 15, 0).head(0, 10, 15).rArm(-10, 0, 100).lArm(10, 0, -100).rLeg(50, 0, 4).lLeg(-10, 0, -4))
            .key(10.10f, SMOOTH, P().root(0, 0, 0, -35, 20, 0).head(5, 0, 0).rArm(-20, 0, 95).lArm(15, 0, -90).rLeg(70, 0, 4).lLeg(-12, 0, -4))
            // 10.3: strike
            .key(10.30f, SMOOTH, P().root(0, 0.05f, 0, -35, -15, 0).head(-10, 0, 0).rArm(20, 0, 80).lArm(-40, 0, -100).rLeg(-100, 0, 4).lLeg(-5, 0, -4))
            .key(10.50f, SMOOTH, P().root(0, 0.3f, 0, -200, 5, 0).head(0, 0, 0).rArm(-60, 0, 100).lArm(-60, 0, -100).rLeg(-70, 0, 4).lLeg(20, 0, -4))
            .key(11.05f, SMOOTH, P().root(0, -0.4f, 0, -330, 40, 0).head(10, 0, 0).rArm(-80, 0, 20).lArm(-80, 0, -20).rLeg(-60, 0, 4).lLeg(10, 0, -4))
            // 11.75-13.5: looking up with a smile, then a limb sweeps past the camera
            .key(11.75f, CUT, P().root(0, 0, 0, -360, -10, 0).head(-20, 0, 0).rArm(0, 0, 120).lArm(0, 0, -120))
            .key(13.40f, SMOOTH, P().root(0, 0, 0, -360, -10, 0).head(-20, 0, 4).rArm(0, 0, 135).lArm(-30, 0, -110))
            // 13.5-end: forward-leaning lunge seen from the side, held to the end
            .key(13.50f, CUT, P().root(0, -0.35f, 0, 90, 25, 0).head(-10, 0, 0).rArm(-70, 0, 10).lArm(20, 0, -10).rLeg(-60, 0, 0).lLeg(35, 0, 0))
            .key(15.76f, LINEAR, P().root(0, -0.35f, 0, 90, 26, 0).head(-10, 0, 0).rArm(-70, 0, 10).lArm(20, 0, -10).rLeg(-60, 0, 0).lLeg(35, 0, 0))
            .build();

    // ------------------------------------------------------------------ camera
    // values: eyeX,eyeY,eyeZ, targetX,targetY,targetZ, roll(deg), fov(deg)
    public static final Track CAMERA = Track.builder()
            .key(0.00f, LINEAR, 0.5f, 0.7f, 1.1f, 0, 1.4f, 0, 0, 80)
            .key(0.30f, SMOOTH, 0.1f, 1.2f, 1.5f, 0, 1.6f, 0, 0, 70)
            .key(0.99f, SMOOTH, 0.0f, 1.55f, 1.9f, 0, 1.65f, 0, 0, 60)
            .key(1.00f, CUT, 3.2f, 0.9f, 3.6f, 0, 1.0f, -0.2f, -18, 65)
            .key(1.75f, SMOOTH, 2.4f, 0.7f, 2.6f, 0, 1.1f, 0, -22, 70)
            .key(2.24f, SMOOTH, 1.6f, 0.5f, 2.0f, 0, 1.0f, 0.5f, -25, 80)
            .key(2.25f, CUT, 1.4f, 0.25f, 1.6f, 0, 0.35f, 0, 10, 70)
            .key(2.99f, SMOOTH, 1.0f, 0.2f, 1.2f, 0, 0.4f, 0, 10, 60)
            .key(3.00f, CUT, 2.5f, 1.0f, 3.2f, 0, 1.0f, 0, 12, 65)
            .key(4.24f, SMOOTH, 2.0f, 1.1f, 2.8f, 0, 1.0f, 0, 18, 65)
            .key(4.25f, CUT, 0.3f, 1.1f, 1.0f, 0, 1.5f, 0, 0, 85)
            .key(4.50f, CUT, 0.0f, 1.4f, 2.2f, 0, 1.4f, 0, 0, 55)
            .key(4.75f, CUT, 0.2f, 1.2f, 0.6f, 0.6f, 1.5f, 0, 0, 90)
            .key(5.00f, CUT, 0.0f, 0.55f, 6.5f, 0, 0.85f, 0, 0, 45)
            .key(7.49f, LINEAR, 0.0f, 0.55f, 5.6f, 0, 0.85f, 0, 0, 45)
            .key(7.50f, CUT, 2.0f, 0.6f, 2.6f, 0.8f, 1.0f, 0.8f, 22, 85)
            .key(8.25f, CUT, -3.2f, 1.0f, 3.0f, 0, 0.9f, 0, 15, 60)
            .key(9.24f, SMOOTH, -2.4f, 1.1f, 2.4f, 0, 0.9f, 0, 15, 60)
            .key(9.25f, CUT, -0.6f, 1.6f, 1.4f, 0, 1.65f, 0, 12, 55)
            .key(9.74f, SMOOTH, -0.5f, 1.55f, 1.2f, 0, 1.65f, 0, 14, 52)
            .key(9.75f, CUT, -0.9f, 0.35f, 1.1f, 0, 0.3f, 0, -10, 60)
            .key(10.45f, SMOOTH, -0.7f, 0.3f, 0.9f, 0, 0.3f, 0.3f, -10, 55)
            .key(10.50f, CUT, -2.5f, 0.8f, 2.2f, 0.2f, 0.9f, 0, -14, 65)
            .key(11.50f, SMOOTH, -2.0f, 0.8f, 2.0f, -2.0f, 3.0f, -2.5f, -14, 65)
            .key(11.74f, SMOOTH, -1.8f, 0.8f, 1.9f, -2.5f, 3.5f, -3.0f, -10, 65)
            .key(11.75f, CUT, 0.2f, 0.6f, 1.5f, 0, 1.7f, 0, 0, 70)
            .key(12.74f, SMOOTH, 0.1f, 0.9f, 1.0f, 0, 1.7f, 0, 0, 75)
            .key(13.49f, SMOOTH, 0.0f, 1.0f, 0.5f, 0.5f, 1.5f, 0, 0, 95)
            .key(13.50f, CUT, 0.0f, 0.55f, 6.5f, 0, 0.8f, 0, 0, 45)
            .key(15.76f, LINEAR, 0.0f, 0.55f, 5.7f, 0, 0.8f, 0, 0, 45)
            .build();

    // ------------------------------------------------------------------ ball
    // values: x,y,z, spinX, spinY, radius, crack(0..1), visible(0/1)
    public static final Track BALL = Track.builder()
            .key(0.00f, LINEAR, 0, -50, 0, 0, 0, 0.38f, 0, 0)
            .key(1.00f, CUT, 0.5f, 14, 0.5f, 0, 0, 0.38f, 0, 1)
            .key(1.75f, LINEAR, 0.8f, 5.0f, 1.2f, 200, 60, 0.38f, 0, 1)
            .key(2.00f, LINEAR, 1.1f, 1.3f, 1.5f, 300, 100, 0.38f, 0, 1)
            .key(2.15f, LINEAR, 1.1f, 1.1f, 1.6f, 320, 110, 0.38f, 0, 1)
            .key(2.24f, SMOOTH, 1.1f, 1.05f, 1.6f, 320, 110, 0.38f, 1, 1)
            .key(2.25f, CUT, 0.35f, 0.38f, 0.35f, 0, 0, 0.38f, 0, 1)
            .key(2.60f, SMOOTH, 0.38f, 0.55f, 0.36f, 40, 30, 0.38f, 0, 1)
            .key(2.99f, SMOOTH, 0.35f, 0.38f, 0.36f, 80, 60, 0.38f, 0, 1)
            .key(3.00f, CUT, 1.1f, 1.1f, 0.3f, 0, 0, 0.38f, 0, 1)
            .key(4.24f, SMOOTH, 0.7f, 1.4f, 0.2f, 400, 300, 0.38f, 0, 1)
            .key(4.25f, CUT, 0, -50, 0, 0, 0, 0.38f, 0, 0)
            .key(7.50f, CUT, 2.5f, 5.0f, 2.5f, 0, 0, 0.38f, 0, 1)
            .key(8.24f, LINEAR, 0.9f, 1.3f, 1.0f, 250, 120, 0.38f, 0, 1)
            .key(8.25f, CUT, -1.4f, 0.38f, 0.7f, 0, 0, 0.38f, 0, 1)
            .key(10.29f, SMOOTH, 0.05f, 0.38f, 0.5f, -900, 0, 0.38f, 0, 1)
            .key(11.00f, LINEAR, -3.0f, 4.0f, -3.5f, -1500, 200, 0.38f, 0, 1)
            .key(11.50f, LINEAR, -8.0f, 8.0f, -9.0f, -2000, 300, 0.38f, 0, 1)
            .key(11.74f, LINEAR, -10.0f, 9.0f, -11.0f, -2200, 330, 0.38f, 0, 1)
            .key(11.75f, CUT, 0, -50, 0, 0, 0, 0.38f, 0, 0)
            .build();
}
