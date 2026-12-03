package com.kwokku.terra.biome;

import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.block.Biome;

public final class EarthClimate {

    public static final double OCEAN_CONTINENTALNESS = -0.12;
    public static final double BEACH_CONTINENTALNESS = -0.095;
    public static final double HIGHLAND_CONTINENTALNESS = 0.02;

    private static volatile long cachedInstanceSeed = Long.MIN_VALUE;
    private static volatile EarthClimate cachedInstance;

    private final long seed;
    private final FastNoise warpA;
    private final FastNoise warpB;
    private final FastNoise continentNoise;
    private final FastNoise islandNoise;
    private final FastNoise tempNoise;
    private final FastNoise humidNoise;
    private final FastNoise erosionNoise;
    private final FastNoise mountainChainNoise;
    private final FastNoise ridgeNoise;
    private final FastNoise jaggedNoise;
    private final FastNoise plateauNoise;
    private final FastNoise riverNoise;
    private final FastNoise detailNoise;
    private final FastNoise classic100Noise;

    public EarthClimate(long seed) {
        this.seed = seed;
        this.warpA = new FastNoise(seed + 101L);
        this.warpB = new FastNoise(seed + 307L);
        this.continentNoise = new FastNoise(seed + 613L);
        this.islandNoise = new FastNoise(seed + 1223L);
        this.tempNoise = new FastNoise(seed + 2441L);
        this.humidNoise = new FastNoise(seed + 4877L);
        this.erosionNoise = new FastNoise(seed + 7919L);
        this.mountainChainNoise = new FastNoise(seed + 9973L);
        this.ridgeNoise = new FastNoise(seed + 11311L);
        this.jaggedNoise = new FastNoise(seed + 13591L);
        this.plateauNoise = new FastNoise(seed + 14821L);
        this.riverNoise = new FastNoise(seed + 15401L);
        this.detailNoise = new FastNoise(seed + 21011L);
        this.classic100Noise = new FastNoise(seed + 31415L);
    }

    public static EarthClimate getForSeed(long seed) {
        EarthClimate inst = cachedInstance;
        if (inst != null && cachedInstanceSeed == seed) {
            return inst;
        }
        synchronized (EarthClimate.class) {
            if (cachedInstance == null || cachedInstanceSeed != seed) {
                cachedInstance = new EarthClimate(seed);
                cachedInstanceSeed = seed;
            }
            return cachedInstance;
        }
    }

    public Sample sample(double wx, double wz, int seaLevel, int baseHeight, int mountainBoost,
                         int deepOceanDepth, boolean rivers, boolean mergeClassic100) {
        return sample(wx, wz, seaLevel, baseHeight, mountainBoost, deepOceanDepth, rivers, mergeClassic100, true, 0.26);
    }

    public Sample sample(double wx, double wz, int seaLevel, int baseHeight, int mountainBoost,
                         int deepOceanDepth, boolean rivers, boolean mergeClassic100,
                         boolean exoticEnabled, double exoticRarity) {
        // Vast tectonic domain warp for sweeping mountain chains, wide valleys & cohesive biomes
        double wx1 = warpA.fbm2D(wx * 0.00038, wz * 0.00038, 3, 2.03, 0.5) * 240.0;
        double wz1 = warpA.fbm2D((wx + 13000.0) * 0.00038, (wz - 9000.0) * 0.00038, 3, 2.03, 0.5) * 240.0;
        double wx2 = warpB.fbm2D((wx + wx1) * 0.00135, (wz + wz1) * 0.00135, 2, 2.04, 0.5) * 44.0;
        double wz2 = warpB.fbm2D((wx + wx1 - 6000.0) * 0.00135, (wz + wz1 + 8000.0) * 0.00135, 2, 2.04, 0.5) * 44.0;

        double sx = wx + wx1 + wx2;
        double sz = wz + wz1 + wz2;

        // Broad continental plates & wide climate zones
        double cont = continentNoise.fbm2D(sx * 0.00034, sz * 0.00034, 4, 2.04, 0.52);
        double archi = islandNoise.fbm2D(sx * 0.0015, sz * 0.0015, 3, 2.06, 0.5);
        if (cont < -0.15 && archi > 0.36) {
            cont += (archi - 0.36) * 1.15;
        }

        double temp = tempNoise.fbm2D(sx * 0.00032, sz * 0.00032, 3, 2.02, 0.5);
        double humid = humidNoise.fbm2D(sx * 0.00036, sz * 0.00036, 3, 2.04, 0.5);
        double erosion = erosionNoise.fbm2D(sx * 0.00065, sz * 0.00065, 3, 2.05, 0.5);

        // Sweeping mountain chains + alpine ridges + jagged peaks
        double chain = mountainChainNoise.ridged2D(sx * 0.00050, sz * 0.00050, 4);
        double ridges = ridgeNoise.ridged2D(sx * 0.00120, sz * 0.00120, 4);
        double jagged = jaggedNoise.ridged2D(wx * 0.0031, wz * 0.0031, 3);
        double plateauVal = plateauNoise.fbm2D(sx * 0.00080, sz * 0.00080, 3, 2.02, 0.48);
        double detail = detailNoise.fbm2D(wx * 0.0042, wz * 0.0042, 3, 2.08, 0.45);
        double classicWave = mergeClassic100 ? classic100Noise.fbm2D(sx * 0.00095, sz * 0.00095, 3, 2.05, 0.5) : 0.0;

        if (mergeClassic100) {
            humid += classicWave * 0.13;
            temp += classic100Noise.fbm2D((sx + 5000.0) * 0.00090, (sz - 5000.0) * 0.00090, 2, 2.02, 0.5) * 0.09;
        }

        double height;
        boolean isOcean = cont < OCEAN_CONTINENTALNESS;
        boolean isBeach = cont >= OCEAN_CONTINENTALNESS && cont < BEACH_CONTINENTALNESS;
        CustomBiome exoticBiome = null;

        if (isOcean) {
            double deepT = FastNoise.smoothstep(-0.56, OCEAN_CONTINENTALNESS, cont);
            double trench = Math.max(0.0, detailNoise.ridged2D(sx * 0.0022, sz * 0.0022, 2) - 0.36) * 9.0 * (1.0 - deepT);
            height = (seaLevel - deepOceanDepth) + deepT * (deepOceanDepth - 3.0) - trench + detail * 1.8;
            // Strictly keep ocean floor below sea level so no isolated 1-block rock spikes appear in deep water
            height = Math.min(height, seaLevel - 1.5);
        } else if (isBeach) {
            double beachT = FastNoise.smoothstep(OCEAN_CONTINENTALNESS, BEACH_CONTINENTALNESS, cont);
            height = (seaLevel - 0.8) + beachT * 2.8 + detail * 0.45;
        } else {
            double inland = FastNoise.smoothstep(BEACH_CONTINENTALNESS, 0.40, cont);
            double flatFactor = FastNoise.smoothstep(0.06, 0.36, erosion);
            // Lock mountain ranges to true continental land (cont >= HIGHLAND_CONTINENTALNESS)
            double rangeMask = FastNoise.smoothstep(HIGHLAND_CONTINENTALNESS, 0.32, cont)
                    * FastNoise.smoothstep(-0.24, 0.32, -erosion);

            double rawPeak = Math.max(0.0, chain * 0.68 + ridges * 0.52 - 0.10);
            double shapedPeak = Math.pow(Math.min(1.50, rawPeak), 1.30);
            double alpineLift = shapedPeak * mountainBoost * rangeMask;

            double jaggedMask = FastNoise.smoothstep(48.0, 115.0, alpineLift);
            double jaggedLift = Math.pow(Math.max(0.0, jagged), 1.55) * 38.0 * jaggedMask;

            double plateauMask = FastNoise.smoothstep(HIGHLAND_CONTINENTALNESS, 0.32, cont)
                    * (1.0 - flatFactor * 0.72)
                    * FastNoise.smoothstep(0.18, 0.42, plateauVal);
            double plateauHeight = 0.0;
            if (plateauMask > 0.01) {
                double rawP = plateauMask * 38.0;
                double step = 12.0;
                double idx = Math.floor(rawP / step);
                double frac = (rawP / step) - idx;
                double smoothStep = FastNoise.smoothstep(0.18, 0.82, frac);
                plateauHeight = (idx + smoothStep) * step;
            }

            double duneWave = (temp > 0.22 && humid < -0.08 && rangeMask < 0.25)
                    ? Math.sin(sx * 0.020 + detail * 1.8) * 2.2 + detail * 1.4
                    : 0.0;

            double rolling = detail * (1.2 + (1.0 - flatFactor) * 3.4 + jaggedMask * 2.8)
                    + (mergeClassic100 ? classicWave * 3.0 * (1.0 - flatFactor * 0.6) : 0.0);

            height = Math.max(seaLevel + 1.2, baseHeight + inland * 10.5 + alpineLift + jaggedLift + plateauHeight + rolling + duneWave);

            // STRICT CONTINENTALNESS LOCK FOR EXOTIC LAND BIOMES:
            // Only allow exotic land biomes (Crimson Canyonlands, Sakura Highlands, Aether Spires, etc.)
            // well inside true continental land (cont >= HIGHLAND_CONTINENTALNESS) so they NEVER spawn in oceans!
            if (exoticEnabled && cont >= HIGHLAND_CONTINENTALNESS) {
                double landWeight = FastNoise.smoothstep(HIGHLAND_CONTINENTALNESS, HIGHLAND_CONTINENTALNESS + 0.08, cont);
                double blend = BiomeSampler.exoticBlend(seed, wx, wz, exoticRarity) * landWeight;
                if (blend > 0.01) {
                    CustomBiome candidate = BiomeSampler.sampleOverworld(seed, (int) Math.floor(wx), (int) Math.floor(wz));
                    double targetH = shapeExoticTerrain(candidate, height, seaLevel, ridges, jagged, detail, sx, sz);
                    height = FastNoise.lerp(height, targetH, blend);
                    if (blend > 0.48) {
                        exoticBiome = candidate;
                    }
                }
            }
        }

        // Wide Rivers & Deep Mountain Gorges
        double riverFactor = 0.0;
        if (rivers && !isOcean && height > seaLevel - 2.0) {
            double rVal = Math.abs(riverNoise.fbm2D(sx * 0.00072, sz * 0.00072, 3, 2.03, 0.5));
            boolean inMountains = height > seaLevel + 34.0;
            double valleyWidth = inMountains ? 0.075 : 0.060;
            double channelWidth = 0.024;
            if (rVal < valleyWidth) {
                double valleyT = 1.0 - FastNoise.smoothstep(channelWidth, valleyWidth, rVal);
                double gorgeCurve = inMountains ? Math.pow(valleyT, 1.85) : valleyT * 0.78;
                height = FastNoise.lerp(height, Math.min(height, seaLevel + 2.0), gorgeCurve);
            }
            if (rVal < channelWidth) {
                riverFactor = 1.0 - FastNoise.smoothstep(0.0, channelWidth, rVal);
                double bed = seaLevel - 5.5 - detail * 1.0;
                height = FastNoise.lerp(height, bed, riverFactor);
                exoticBiome = null;
            }
        }

        // Guarantee elevation floor for elevated exotic/mountain/badlands biomes before final biome assignment
        if (exoticBiome != null && riverFactor <= 0.15) {
            double minExoticFloor = getMinimumElevationForExotic(exoticBiome, seaLevel, cont);
            if (minExoticFloor > 0.0 && height < minExoticFloor) {
                height = minExoticFloor;
            }
        }

        // FINAL CONSISTENCY LOCK:
        // If height is at or below sea level, NEVER assign a mountain, canyon, badlands, or dry land exotic biome!
        if (isOcean || height < seaLevel - 0.5) {
            exoticBiome = null;
            if (riverFactor > 0.25 && !isOcean) {
                Biome riverBiome = temp < -0.24 ? Biome.FROZEN_RIVER : Biome.RIVER;
                return new Sample(height, cont, temp, humid, riverFactor, detail, riverBiome, null);
            }
            Biome oceanBiome = pickOceanBiome(cont, temp);
            return new Sample(height, cont, temp, humid, riverFactor, detail, oceanBiome, null);
        }

        if (isBeach || (height <= seaLevel + 1.0 && cont < 0.0)) {
            exoticBiome = null;
            Biome beachBiome = temp < -0.24 ? Biome.SNOWY_BEACH : Biome.BEACH;
            return new Sample(height, cont, temp, humid, riverFactor, detail, beachBiome, null);
        }

        Biome biome = (exoticBiome != null && height < 160)
                ? exoticBiome.getVanillaBiome()
                : pickLandBiome(cont, temp, humid, height, seaLevel, riverFactor);

        // Enforce minimum elevation floor for vanilla Mountain / Badlands biomes as well
        double minLandFloor = getMinimumElevationForBiome(biome, exoticBiome, seaLevel, cont);
        if (minLandFloor > 0.0 && height < minLandFloor) {
            height = minLandFloor;
        }

        return new Sample(height, cont, temp, humid, riverFactor, detail, biome, exoticBiome);
    }

    public static double getMinimumElevationForExotic(CustomBiome exotic, int seaLevel, double cont) {
        if (exotic == null) return -1.0;
        double inlandT = FastNoise.smoothstep(HIGHLAND_CONTINENTALNESS, 0.24, cont);
        return switch (exotic) {
            case CRIMSON_CANYONLANDS, AETHER_SPIRES -> seaLevel + 16.0 + inlandT * 14.0; // +16 to +30 above sea level
            case SAKURA_HIGHLANDS, FROSTSPIRE_GLACIER, ASHEN_CALDERA, EMERALD_KARST -> seaLevel + 12.0 + inlandT * 14.0; // +12 to +26 above sea level
            case LUMINOUS_CRYSTALWOOD -> seaLevel + 8.0 + inlandT * 8.0;
            case SALTFLAT_MIRAGE, WHISPERING_MIRE, OBSIDIAN_RIFT -> seaLevel + 2.0;
            default -> -1.0;
        };
    }

    public static double getMinimumElevationForBiome(Biome biome, CustomBiome exotic, int seaLevel, double cont) {
        double exoticFloor = getMinimumElevationForExotic(exotic, seaLevel, cont);
        if (exoticFloor > 0.0) return exoticFloor;
        if (biome == null) return -1.0;

        String key = CompatUtils.biomeKey(biome);
        double inlandT = FastNoise.smoothstep(HIGHLAND_CONTINENTALNESS, 0.26, cont);
        if (key.contains("JAGGED_PEAKS") || key.contains("FROZEN_PEAKS") || key.contains("STONY_PEAKS")) {
            return seaLevel + 26.0 + inlandT * 14.0; // +26 to +40 above sea level
        }
        if (key.contains("BADLANDS") || key.contains("SNOWY_SLOPES") || key.contains("GROVE") || key.contains("MEADOW")) {
            return seaLevel + 12.0 + inlandT * 14.0; // +12 to +26 above sea level
        }
        return -1.0;
    }

    public static boolean isElevatedLandBiome(Biome biome, CustomBiome exotic) {
        if (exotic != null) {
            return switch (exotic) {
                case CRIMSON_CANYONLANDS, AETHER_SPIRES, SAKURA_HIGHLANDS,
                     FROSTSPIRE_GLACIER, ASHEN_CALDERA, EMERALD_KARST -> true;
                default -> false;
            };
        }
        if (biome == null) return false;
        String key = CompatUtils.biomeKey(biome);
        return key.contains("PEAKS") || key.contains("SLOPES") || key.contains("BADLANDS")
                || key.contains("GROVE") || key.contains("MEADOW");
    }

    private double shapeExoticTerrain(CustomBiome cb, double baseH, int seaLevel,
                                      double ridges, double jagged, double detail, double sx, double sz) {
        return switch (cb) {
            case AETHER_SPIRES -> {
                double spire = Math.pow(Math.max(0.0, jagged), 2.0) * 56.0;
                yield Math.max(baseH, seaLevel + 16.0 + spire + detail * 4.0);
            }
            case SAKURA_HIGHLANDS -> {
                double raw = Math.max(baseH, seaLevel + 16.0 + ridges * 32.0);
                double rel = raw - seaLevel;
                double step = 9.0;
                double idx = Math.floor(rel / step);
                double smooth = FastNoise.smoothstep(0.22, 0.78, (rel / step) - idx);
                yield seaLevel + (idx + smooth) * step;
            }
            case SALTFLAT_MIRAGE -> {
                double pan = seaLevel + 3.0 + detail * 0.6;
                double brine = detailNoise.fbm2D(sx * 0.010, sz * 0.010, 2, 2.0, 0.5);
                yield (brine < -0.25) ? (seaLevel + 0.5) : FastNoise.lerp(pan, baseH, 0.14);
            }
            case CRIMSON_CANYONLANDS -> {
                double raw = Math.max(baseH + 12.0, seaLevel + 22.0 + ridges * 46.0);
                double rel = raw - seaLevel;
                double step = 10.0;
                double idx = Math.floor(rel / step);
                double smooth = FastNoise.smoothstep(0.18, 0.82, (rel / step) - idx);
                yield seaLevel + (idx + smooth) * step;
            }
            case EMERALD_KARST -> {
                double dome = Math.pow(Math.max(0.0, ridges), 1.25) * 44.0;
                yield Math.max(baseH, seaLevel + 14.0 + dome + detail * 2.5);
            }
            case WHISPERING_MIRE -> FastNoise.lerp(seaLevel + 2.0 + detail * 2.5, baseH, 0.25);
            case OBSIDIAN_RIFT -> {
                double riftVal = Math.abs(detailNoise.fbm2D(sx * 0.006, sz * 0.006, 2, 2.0, 0.5));
                yield (riftVal < 0.06) ? (seaLevel + 2.0) : (Math.max(baseH, seaLevel + 10.0) + Math.max(0.0, jagged) * 20.0);
            }
            case ASHEN_CALDERA -> Math.max(baseH, seaLevel + 14.0) + Math.pow(Math.max(0.0, ridges), 1.5) * 28.0;
            case FROSTSPIRE_GLACIER -> Math.max(baseH, seaLevel + 14.0 + Math.pow(Math.max(0.0, ridges), 1.4) * 42.0);
            default -> Math.max(baseH, seaLevel + 6.0);
        };
    }

    private Biome pickOceanBiome(double cont, double temp) {
        if (cont < -0.32) {
            return temp < -0.28 ? Biome.FROZEN_OCEAN : (temp > 0.22 ? Biome.WARM_OCEAN : Biome.DEEP_OCEAN);
        }
        return temp < -0.28 ? Biome.FROZEN_OCEAN : (temp > 0.14 ? Biome.WARM_OCEAN : Biome.OCEAN);
    }

    private Biome pickLandBiome(double cont, double temp, double humid, double height, int seaLevel, double riverFactor) {
        if (riverFactor > 0.35) {
            return temp < -0.24 ? Biome.FROZEN_RIVER : Biome.RIVER;
        }
        if (cont < OCEAN_CONTINENTALNESS || height < seaLevel) {
            return pickOceanBiome(cont, temp);
        }
        if (cont < BEACH_CONTINENTALNESS) {
            return temp < -0.24 ? Biome.SNOWY_BEACH : Biome.BEACH;
        }

        // Mountain & Highland biomes strictly require solid continentalness >= HIGHLAND_CONTINENTALNESS
        if (cont >= HIGHLAND_CONTINENTALNESS) {
            if (height >= 170) {
                return temp < 0.08 ? Biome.FROZEN_PEAKS : Biome.JAGGED_PEAKS;
            }
            if (height >= 134) {
                return temp < 0.04 ? Biome.JAGGED_PEAKS : Biome.STONY_PEAKS;
            }
            if (height >= 104) {
                if (temp < -0.04) {
                    return humid > 0.08 ? Biome.GROVE : Biome.SNOWY_SLOPES;
                }
                return Biome.MEADOW;
            }
        }

        if (temp < -0.24) {
            return humid > 0.02 ? Biome.SNOWY_TAIGA : Biome.SNOWY_PLAINS;
        }
        if (temp < -0.06) {
            return humid > 0.04 ? Biome.TAIGA : Biome.PLAINS;
        }
        if (temp > 0.20) {
            if (humid < -0.10) {
                return (cont >= 0.24 && height >= seaLevel + 10.0) ? Biome.BADLANDS : Biome.DESERT;
            }
            if (humid < 0.16) {
                return Biome.SAVANNA;
            }
            return Biome.JUNGLE;
        }

        if (humid < 0.05) {
            return (humid < -0.08) ? Biome.SUNFLOWER_PLAINS : Biome.PLAINS;
        }
        if (humid < 0.22) {
            return temp > 0.06 ? Biome.BIRCH_FOREST : Biome.FOREST;
        }
        if (height <= seaLevel + 4 && humid > 0.30) {
            return Biome.SWAMP;
        }
        return Biome.DARK_FOREST;
    }

    public record Sample(
            double height,
            double continentalness,
            double temperature,
            double humidity,
            double riverFactor,
            double detail,
            Biome biome,
            CustomBiome exoticBiome
    ) {
    }
}
