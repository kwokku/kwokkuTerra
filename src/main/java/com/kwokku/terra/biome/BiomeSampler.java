package com.kwokku.terra.biome;

import com.kwokku.terra.noise.FastNoise;

public final class BiomeSampler {

    private BiomeSampler() {}

    public static CustomBiome sampleOverworld(long seed, int x, int z) {
        int s = (int) (seed ^ (seed >>> 32));
        double wx = x + FastNoise.fbm2D(s + 111, x * 0.0022, z * 0.0022, 2, 2.0, 0.5) * 95.0;
        double wz = z + FastNoise.fbm2D(s + 222, x * 0.0022 + 7.4, z * 0.0022 - 3.1, 2, 2.0, 0.5) * 95.0;

        double temp = FastNoise.fbm2D(s + 333, wx * 0.00145, wz * 0.00145, 3, 2.0, 0.5);
        double humid = FastNoise.fbm2D(s + 444, wx * 0.00145 + 19.3, wz * 0.00145 - 11.7, 3, 2.0, 0.5);
        double weird = FastNoise.fbm2D(s + 555, wx * 0.0018 - 8.2, wz * 0.0018 + 14.6, 2, 2.0, 0.5);

        if (weird > 0.44 && Math.abs(temp) < 0.35) {
            return CustomBiome.OBSIDIAN_RIFT;
        }
        if (temp < -0.34) {
            return CustomBiome.FROSTSPIRE_GLACIER;
        }
        if (temp > 0.30) {
            if (weird > 0.14) {
                return CustomBiome.ASHEN_CALDERA;
            }
            if (humid < -0.18) {
                return CustomBiome.SALTFLAT_MIRAGE;
            }
            return CustomBiome.CRIMSON_CANYONLANDS;
        }
        if (temp < -0.05) {
            if (humid > 0.10) {
                return CustomBiome.LUMINOUS_CRYSTALWOOD;
            }
            return CustomBiome.SAKURA_HIGHLANDS;
        }
        if (humid < -0.14) {
            return CustomBiome.AETHER_SPIRES;
        }
        if (humid > 0.24) {
            return CustomBiome.WHISPERING_MIRE;
        }
        return weird > 0.0 ? CustomBiome.EMERALD_KARST : CustomBiome.AETHER_SPIRES;
    }

    public static CustomBiome sampleNether(long seed, int x, int z) {
        int s = (int) (seed ^ (seed >>> 32)) + 9001;
        double wx = x + FastNoise.noise2D(s + 17, x * 0.004, z * 0.004) * 55.0;
        double wz = z + FastNoise.noise2D(s + 31, x * 0.004 + 4.1, z * 0.004) * 55.0;
        double a = FastNoise.fbm2D(s + 101, wx * 0.0022, wz * 0.0022, 2, 2.0, 0.5);
        double b = FastNoise.fbm2D(s + 202, wx * 0.0022 + 9.2, wz * 0.0022, 2, 2.0, 0.5);

        if (a < -0.08 && b < 0.0) return CustomBiome.OBSIDIAN_SPIRE_SEA;
        if (a >= -0.08 && b >= 0.0) return CustomBiome.SANGUINE_CANOPY;
        if (a < 0.05 && b >= 0.0) return CustomBiome.SOULGLASS_EXPANSE;
        return CustomBiome.CINDER_FORGE;
    }

    public static CustomBiome sampleEnd(long seed, int x, int z) {
        int s = (int) (seed ^ (seed >>> 32)) + 19007;
        double a = FastNoise.fbm2D(s + 51, x * 0.0025, z * 0.0025, 2, 2.0, 0.5);
        double b = FastNoise.fbm2D(s + 89, x * 0.0025 + 6.7, z * 0.0025, 2, 2.0, 0.5);

        if (a > 0.12 && b > 0.05) return CustomBiome.ASTRAL_RUINS_SHELF;
        if (a < -0.15) return CustomBiome.VOID_GLASS_SPIRES;
        if (b < -0.05) return CustomBiome.CHORUS_NEBULA;
        return CustomBiome.STARLIGHT_ARCHIPELAGO;
    }

    public static CustomBiome sample(CustomBiome.DimensionType dim, long seed, int x, int z) {
        return switch (dim) {
            case OVERWORLD -> sampleOverworld(seed, x, z);
            case NETHER -> sampleNether(seed, x, z);
            case END -> sampleEnd(seed, x, z);
        };
    }
}
