package com.kwokku.terra.biome;

import com.kwokku.terra.noise.FastNoise;

public final class BiomeSampler {

    private static volatile long cachedSeed = Long.MIN_VALUE;
    private static FastNoise warpNoise;
    private static FastNoise tempNoise;
    private static FastNoise humidNoise;
    private static FastNoise weirdNoise;
    private static FastNoise exoticRegionNoise;

    private BiomeSampler() {
    }

    private static void ensureInit(long seed) {
        if (cachedSeed != seed || warpNoise == null) {
            synchronized (BiomeSampler.class) {
                if (cachedSeed != seed || warpNoise == null) {
                    warpNoise = new FastNoise(seed + 4111L);
                    tempNoise = new FastNoise(seed + 8219L);
                    humidNoise = new FastNoise(seed + 16381L);
                    weirdNoise = new FastNoise(seed + 32771L);
                    exoticRegionNoise = new FastNoise(seed + 55109L);
                    cachedSeed = seed;
                }
            }
        }
    }

    /**
     * Smooth 0.0 -> 1.0 exotic blend weight over wide macro regions (~2x wider than v5.6.9)
     * so exotic biomes never create vertical chunk-like shear walls against normal terrain.
     */
    public static double exoticBlend(long seed, double x, double z, double rarity) {
        if (rarity <= 0.0) return 0.0;
        if (rarity >= 0.99) return 1.0;
        ensureInit(seed);
        double wx = warpNoise.fbm2D(x * 0.00068, z * 0.00068, 2, 2.0, 0.5) * 140.0;
        double wz = warpNoise.fbm2D((x + 7400.0) * 0.00068, (z - 3100.0) * 0.00068, 2, 2.0, 0.5) * 140.0;
        double v = exoticRegionNoise.fbm2D((x + wx) * 0.00040, (z + wz) * 0.00040, 3, 2.0, 0.5);
        double edge0 = 0.36 - rarity * 0.72;
        double edge1 = edge0 + 0.14;
        return FastNoise.smoothstep(edge0, edge1, v);
    }

    public static boolean isExoticZone(long seed, double x, double z, double rarity) {
        return exoticBlend(seed, x, z, rarity) > 0.35;
    }

    public static CustomBiome sampleOverworld(long seed, int x, int z) {
        ensureInit(seed);
        double wx = warpNoise.fbm2D(x * 0.0012, z * 0.0012, 2, 2.0, 0.5) * 145.0;
        double wz = warpNoise.fbm2D((x + 7400.0) * 0.0012, (z - 3100.0) * 0.0012, 2, 2.0, 0.5) * 145.0;
        double sx = x + wx;
        double sz = z + wz;

        // Much lower frequency = huge, sweeping exotic regions (hundreds of blocks across)
        double temp = tempNoise.fbm2D(sx * 0.00080, sz * 0.00080, 3, 2.0, 0.5);
        double humid = humidNoise.fbm2D((sx + 19300.0) * 0.00080, (sz - 11700.0) * 0.00080, 3, 2.0, 0.5);
        double weird = weirdNoise.fbm2D((sx - 8200.0) * 0.00095, (sz + 14600.0) * 0.00095, 3, 2.0, 0.5);

        if (weird > 0.24) {
            return (temp > 0.06) ? CustomBiome.ASHEN_CALDERA : CustomBiome.OBSIDIAN_RIFT;
        }
        if (temp < -0.18) {
            return (humid > 0.02) ? CustomBiome.FROSTSPIRE_GLACIER : CustomBiome.AETHER_SPIRES;
        }
        if (temp > 0.16) {
            return (humid < -0.04) ? CustomBiome.SALTFLAT_MIRAGE : CustomBiome.CRIMSON_CANYONLANDS;
        }
        if (humid > 0.14) {
            return (weird < -0.05) ? CustomBiome.WHISPERING_MIRE : CustomBiome.LUMINOUS_CRYSTALWOOD;
        }
        if (weird > 0.02) {
            return CustomBiome.SAKURA_HIGHLANDS;
        }
        return CustomBiome.EMERALD_KARST;
    }

    public static CustomBiome sampleNether(long seed, int x, int z) {
        ensureInit(seed);
        double wx = warpNoise.fbm2D(x * 0.0028, z * 0.0028, 2, 2.0, 0.5) * 75.0;
        double wz = warpNoise.fbm2D((x + 4100.0) * 0.0028, (z + 9200.0) * 0.0028, 2, 2.0, 0.5) * 75.0;
        double sx = x + wx;
        double sz = z + wz;

        double a = tempNoise.fbm2D(sx * 0.0012, sz * 0.0012, 3, 2.0, 0.5);
        double b = humidNoise.fbm2D(sx * 0.0012, sz * 0.0012, 3, 2.0, 0.5);

        if (a > 0.05) {
            return b > 0.0 ? CustomBiome.CINDER_FORGE : CustomBiome.SANGUINE_CANOPY;
        }
        return b < -0.05 ? CustomBiome.SOULGLASS_EXPANSE : CustomBiome.OBSIDIAN_SPIRE_SEA;
    }

    public static CustomBiome sampleEnd(long seed, int x, int z) {
        ensureInit(seed);
        double a = tempNoise.fbm2D(x * 0.0016, z * 0.0016, 3, 2.0, 0.5);
        double b = humidNoise.fbm2D((x + 6700.0) * 0.0016, (z - 6700.0) * 0.0016, 3, 2.0, 0.5);

        if (a > 0.10) {
            return CustomBiome.VOID_GLASS_SPIRES;
        }
        if (a < -0.10) {
            return CustomBiome.ASTRAL_RUINS_SHELF;
        }
        return b > 0.0 ? CustomBiome.STARLIGHT_ARCHIPELAGO : CustomBiome.CHORUS_NEBULA;
    }

    public static CustomBiome sample(CustomBiome.DimensionType dim, long seed, int x, int z) {
        return switch (dim) {
            case NETHER -> sampleNether(seed, x, z);
            case END -> sampleEnd(seed, x, z);
            default -> sampleOverworld(seed, x, z);
        };
    }

    /**
     * Land-locked Overworld exotic sampler that respects continentalness & sea level via EarthClimate.
     * Returns null in oceans, beaches, rivers, or low submerged areas so land biomes never appear in water.
     */
    public static CustomBiome sampleOverworldSafe(long seed, int x, int z,
                                                  int seaLevel, int baseHeight, int mountainBoost,
                                                  int deepOceanDepth, boolean rivers, boolean mergeClassic100,
                                                  boolean exoticEnabled, double exoticRarity) {
        if (!exoticEnabled) return null;
        EarthClimate.Sample s = EarthClimate.getForSeed(seed).sample(
                x, z, seaLevel, baseHeight, mountainBoost, deepOceanDepth,
                rivers, mergeClassic100, true, exoticRarity
        );
        if (s.continentalness() < EarthClimate.HIGHLAND_CONTINENTALNESS || s.height() <= seaLevel + 1.0 || s.riverFactor() > 0.15) {
            return null;
        }
        return s.exoticBiome();
    }

}
