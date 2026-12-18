package com.robloxanimation.anim;

/**
 * One full character pose as a flat float array so it can be interpolated generically.
 * Layout: [0..6] root x,y,z,yaw,lean,roll,scale ; then 6 parts x (rotX,rotY,rotZ,offX,offY,offZ).
 * Rotations are degrees. Offsets are in model pixels (1/16 block) added to the default pivot.
 * Arm/leg rotX: negative = swing forward/up, positive = backward. Right arm rotZ positive = outward.
 * Root lean: positive = lean forward. Root roll: tilt sideways.
 */
public final class Pose {
    public static final int HEAD = 7, BODY = 13, RARM = 19, LARM = 25, RLEG = 31, LLEG = 37, SIZE = 43;
    public final float[] v = new float[SIZE];

    public Pose() { v[6] = 1f; }

    public Pose root(float x, float y, float z, float yaw, float lean, float roll) {
        v[0] = x; v[1] = y; v[2] = z; v[3] = yaw; v[4] = lean; v[5] = roll; return this;
    }
    public Pose scale(float s) { v[6] = s; return this; }
    public Pose head(float rx, float ry, float rz) { return set(HEAD, rx, ry, rz); }
    public Pose body(float rx, float ry, float rz) { return set(BODY, rx, ry, rz); }
    public Pose rArm(float rx, float ry, float rz) { return set(RARM, rx, ry, rz); }
    public Pose lArm(float rx, float ry, float rz) { return set(LARM, rx, ry, rz); }
    public Pose rLeg(float rx, float ry, float rz) { return set(RLEG, rx, ry, rz); }
    public Pose lLeg(float rx, float ry, float rz) { return set(LLEG, rx, ry, rz); }
    public Pose off(int part, float ox, float oy, float oz) {
        v[part + 3] = ox; v[part + 4] = oy; v[part + 5] = oz; return this;
    }
    private Pose set(int b, float rx, float ry, float rz) { v[b] = rx; v[b + 1] = ry; v[b + 2] = rz; return this; }
}
