package com.solarsystemar;

/**
 * Pure Java immutable/mutable 3D vector math utility.
 */
public class Vec3 {
    public double x;
    public double y;
    public double z;

    public Vec3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vec3 add(Vec3 o) {
        return new Vec3(x + o.x, y + o.y, z + o.z);
    }

    public Vec3 sub(Vec3 o) {
        return new Vec3(x - o.x, y - o.y, z - o.z);
    }

    public Vec3 scale(double s) {
        return new Vec3(x * s, y * s, z * s);
    }

    public double dot(Vec3 o) {
        return x * o.x + y * o.y + z * o.z;
    }

    public Vec3 cross(Vec3 o) {
        return new Vec3(
            y * o.z - z * o.y,
            z * o.x - x * o.z,
            x * o.y - y * o.x
        );
    }

    public double length() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    public Vec3 normalize() {
        double len = length();
        if (len < 1e-9) return new Vec3(0, 0, 0);
        return new Vec3(x / len, y / len, z / len);
    }

    public Vec3 rotateX(double rad) {
        double c = Math.cos(rad);
        double s = Math.sin(rad);
        return new Vec3(x, y * c - z * s, y * s + z * c);
    }

    public Vec3 rotateY(double rad) {
        double c = Math.cos(rad);
        double s = Math.sin(rad);
        return new Vec3(x * c + z * s, y, -x * s + z * c);
    }

    public Vec3 rotateZ(double rad) {
        double c = Math.cos(rad);
        double s = Math.sin(rad);
        return new Vec3(x * c - y * s, x * s + y * c, z);
    }

    public static Vec3 lerp(Vec3 a, Vec3 b, double t) {
        return new Vec3(
            a.x + (b.x - a.x) * t,
            a.y + (b.y - a.y) * t,
            a.z + (b.z - a.z) * t
        );
    }
}
