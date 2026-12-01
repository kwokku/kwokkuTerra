package com.kwokku.terra.noise;

/**
 * Lightweight, thread-safe, zero-dependency 2D & 3D procedural noise engine.
 * Supports smooth gradient noise, fBm, Ridged Multifractal, Cellular (Voronoi),
 * and Domain Warping for organic overhangs, pillars, caverns, and exotic geology.
 */
public final class FastNoise {

    private static final int PRIME_X = 501125321;
    private static final int PRIME_Y = 1136930381;
    private static final int PRIME_Z = 1720413743;

    private FastNoise() {}

    public static int hash2(int seed, int x, int z) {
        int h = seed ^ (x * PRIME_X) ^ (z * PRIME_Z);
        h = (h ^ (h >>> 15)) * 0x27d4eb2d;
        return h ^ (h >>> 15);
    }

    public static int hash3(int seed, int x, int y, int z) {
        int h = seed ^ (x * PRIME_X) ^ (y * PRIME_Y) ^ (z * PRIME_Z);
        h = (h ^ (h >>> 15)) * 0x27d4eb2d;
        return h ^ (h >>> 15);
    }

    public static double hashDouble(int seed, int x, int z) {
        return (hash2(seed, x, z) & 0x7fffffff) / (double) 0x7fffffff;
    }

    private static int fastFloor(double f) {
        return f >= 0 ? (int) f : (int) f - 1;
    }

    private static double quintic(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static double lerp(double a, double b, double t) {
        return a + t * (b - a);
    }

    private static double grad2(int hash, double x, double z) {
        int h = hash & 7;
        double u = h < 4 ? x : z;
        double v = h < 4 ? z : x;
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }

    private static double grad3(int hash, double x, double y, double z) {
        int h = hash & 15;
        double u = h < 8 ? x : y;
        double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }

    public static double noise2D(int seed, double x, double z) {
        int x0 = fastFloor(x);
        int z0 = fastFloor(z);
        double xd0 = x - x0;
        double zd0 = z - z0;
        double xd1 = xd0 - 1.0;
        double zd1 = zd0 - 1.0;

        double xs = quintic(xd0);
        double zs = quintic(zd0);

        double n00 = grad2(hash2(seed, x0, z0), xd0, zd0);
        double n10 = grad2(hash2(seed, x0 + 1, z0), xd1, zd0);
        double n01 = grad2(hash2(seed, x0, z0 + 1), xd0, zd1);
        double n11 = grad2(hash2(seed, x0 + 1, z0 + 1), xd1, zd1);

        double nx0 = lerp(n00, n10, xs);
        double nx1 = lerp(n01, n11, xs);
        return lerp(nx0, nx1, zs) * 0.72;
    }

    public static double noise3D(int seed, double x, double y, double z) {
        int x0 = fastFloor(x);
        int y0 = fastFloor(y);
        int z0 = fastFloor(z);
        double xd0 = x - x0;
        double yd0 = y - y0;
        double zd0 = z - z0;
        double xd1 = xd0 - 1.0;
        double yd1 = yd0 - 1.0;
        double zd1 = zd0 - 1.0;

        double xs = quintic(xd0);
        double ys = quintic(yd0);
        double zs = quintic(zd0);

        double n000 = grad3(hash3(seed, x0, y0, z0), xd0, yd0, zd0);
        double n100 = grad3(hash3(seed, x0 + 1, y0, z0), xd1, yd0, zd0);
        double n010 = grad3(hash3(seed, x0, y0 + 1, z0), xd0, yd1, zd0);
        double n110 = grad3(hash3(seed, x0 + 1, y0 + 1, z0), xd1, yd1, zd0);
        double n001 = grad3(hash3(seed, x0, y0, z0 + 1), xd0, yd0, zd1);
        double n101 = grad3(hash3(seed, x0 + 1, y0, z0 + 1), xd1, yd0, zd1);
        double n011 = grad3(hash3(seed, x0, y0 + 1, z0 + 1), xd0, yd1, zd1);
        double n111 = grad3(hash3(seed, x0 + 1, y0 + 1, z0 + 1), xd1, yd1, zd1);

        double nx00 = lerp(n000, n100, xs);
        double nx10 = lerp(n010, n110, xs);
        double nx01 = lerp(n001, n101, xs);
        double nx11 = lerp(n011, n111, xs);

        double nxy0 = lerp(nx00, nx10, ys);
        double nxy1 = lerp(nx01, nx11, ys);

        return lerp(nxy0, nxy1, zs) * 0.92;
    }

    public static double fbm2D(int seed, double x, double z, int octaves, double lacunarity, double gain) {
        double sum = 0.0;
        double amp = 1.0;
        double maxAmp = 0.0;
        double freq = 1.0;
        for (int i = 0; i < octaves; i++) {
            sum += noise2D(seed + i * 1013, x * freq, z * freq) * amp;
            maxAmp += amp;
            freq *= lacunarity;
            amp *= gain;
        }
        return sum / maxAmp;
    }

    public static double fbm3D(int seed, double x, double y, double z, int octaves) {
        double sum = 0.0;
        double amp = 1.0;
        double maxAmp = 0.0;
        double freq = 1.0;
        for (int i = 0; i < octaves; i++) {
            sum += noise3D(seed + i * 2027, x * freq, y * freq, z * freq) * amp;
            maxAmp += amp;
            freq *= 2.05;
            amp *= 0.5;
        }
        return sum / maxAmp;
    }

    public static double ridged2D(int seed, double x, double z, int octaves) {
        double sum = 0.0;
        double amp = 1.0;
        double maxAmp = 0.0;
        double freq = 1.0;
        for (int i = 0; i < octaves; i++) {
            double n = 1.0 - Math.abs(noise2D(seed + i * 1619, x * freq, z * freq));
            sum += (n * n) * amp;
            maxAmp += amp;
            freq *= 2.1;
            amp *= 0.5;
        }
        return sum / maxAmp;
    }

    public static double warpedFbm2D(int seed, double x, double z, double warpStrength, int octaves) {
        double wx = fbm2D(seed + 7919, x * 0.85, z * 0.85, 2, 2.0, 0.5) * warpStrength;
        double wz = fbm2D(seed + 15485, x * 0.85 + 5.2, z * 0.85 + 1.3, 2, 2.0, 0.5) * warpStrength;
        return fbm2D(seed, x + wx, z + wz, octaves, 2.05, 0.5);
    }

    public static double voronoiF1(int seed, double x, double z) {
        int xi = fastFloor(x);
        int zi = fastFloor(z);
        double minDist = 999.0;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int cx = xi + dx;
                int cz = zi + dz;
                int h = hash2(seed, cx, cz);
                double px = cx + ((h & 0xFFFF) / 65535.0);
                double pz = cz + (((h >>> 16) & 0xFFFF) / 65535.0);
                double ddx = px - x;
                double ddz = pz - z;
                double dist = ddx * ddx + ddz * ddz;
                if (dist < minDist) {
                    minDist = dist;
                }
            }
        }
        return Math.sqrt(minDist);
    }

    public static double voronoiEdge(int seed, double x, double z) {
        int xi = fastFloor(x);
        int zi = fastFloor(z);
        double f1 = 999.0;
        double f2 = 999.0;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int cx = xi + dx;
                int cz = zi + dz;
                int h = hash2(seed, cx, cz);
                double px = cx + ((h & 0xFFFF) / 65535.0);
                double pz = cz + (((h >>> 16) & 0xFFFF) / 65535.0);
                double ddx = px - x;
                double ddz = pz - z;
                double dist = Math.sqrt(ddx * ddx + ddz * ddz);
                if (dist < f1) {
                    f2 = f1;
                    f1 = dist;
                } else if (dist < f2) {
                    f2 = dist;
                }
            }
        }
        return f2 - f1;
    }

    public static double clamp(double v, double min, double max) {
        return v < min ? min : (v > max ? max : v);
    }

    public static double smoothstep(double edge0, double edge1, double x) {
        double t = clamp((x - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }
}
