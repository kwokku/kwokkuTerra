package com.kwokku.terra.biome;

import com.kwokku.terra.noise.FastNoise;
import org.bukkit.block.Biome;

public final class EarthClimate {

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

    public Sample sample(double wx, double wz, int seaLevel, int baseHeight, int mountainBoost,
                         int deepOceanDepth, boolean rivers, boolean mergeClassic100) {
        return sample(wx, wz, seaLevel, baseHeight, mountainBoost, deepOceanDepth, rivers, mergeClassic100, true, 0.26);
    }

    public Sample sample(double wx, double wz, int seaLevel, int baseHeight, int mountainBoost,
                         int deepOceanDepth, boolean rivers, boolean mergeClassic100,
                         boolean exoticEnabled, double exoticRarity) {
        // Vast tectonic domain warp (much wider scale for truly grand mountains, valleys & biomes)
        double wx1 = warpA.fbm2D(wx * 0.00038, wz * 0.00038, 3, 2.03, 0.5) * 240.0;
        double wz1 = warpA.fbm2D((wx + 13000.0) * 0.00038, (wz - 9000.0) * 0.00038, 3, 2.03, 0.5) * 240.0;
        double wx2 = warpB.fbm2D((wx + wx1) * 0.00135, (wz + wz1) * 0.00135, 2, 2.04, 0.5) * 44.0;
        double wz2 = warpB.fbm2D((wx + wx1 - 6000.0) * 0.00135, (wz + wz1 + 8000.0) * 0.00135, 2, 2.04, 0.5) * 44.0;

        double sx = wx + wx1 + wx2;
        double sz = wz + wz1 + wz2;

        // Broad continental plates & wide biome climate zones
        double cont = continentNoise.fbm2D(sx * 0.00034, sz * 0.00034, 4, 2.04, 0.52);
        double archi = islandNoise.fbm2D(sx * 0.0015, sz * 0.0015, 3, 2.06, 0.5);
        if (cont < -0.15 && archi > 0.36) {
            cont += (archi - 0.36) * 1.15;
        }

        double temp = tempNoise.fbm2D(sx * 0.00032, sz * 0.00032, 3, 2.02, 0.5);
        double humid = humidNoise.fbm2D(sx * 0.00036, sz * 0.00036, 3, 2.04, 0.5);
        double erosion = erosionNoise.fbm2D(sx * 0.00065, sz * 0.00065, 3, 2.05, 0.5);

        // Massive sweeping mountain chains + broad alpine ridges + razor crests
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
        boolean isOcean = cont < -0.12;
        boolean isBeach = cont >= -0.12 && cont < -0.102;
        CustomBiome exoticBiome = null;

        if (isOcean) {
            double deepT = FastNoise.smoothstep(-0.56, -0.12, cont);
            double trench = Math.max(0.0, detailNoise.ridged2D(sx * 0.0022, sz * 0.0022, 2) - 0.36) * 9.0 * (1.0 - deepT);
            height = (seaLevel - deepOceanDepth) + deepT * (deepOceanDepth - 3.0) - trench + detail * 1.8;
        } else if (isBeach) {
            double beachT = FastNoise.smoothstep(-0.12, -0.102, cont);
            height = (seaLevel - 0.8) + beachT * 2.6 + detail * 0.45;
        } else {
            double inland = FastNoise.smoothstep(-0.102, 0.40, cont);
            double flatFactor = FastNoise.smoothstep(0.06, 0.36, erosion);
            double rangeMask = FastNoise.smoothstep(-0.04, 0.30, cont)
                    * FastNoise.smoothstep(-0.24, 0.32, -erosion);

            double rawPeak = Math.max(0.0, chain * 0.68 + ridges * 0.52 - 0.10);
            double shapedPeak = Math.pow(Math.min(1.50, rawPeak), 1.30);
            double alpineLift = shapedPeak * mountainBoost * rangeMask;

            double jaggedMask = FastNoise.smoothstep(48.0, 115.0, alpineLift);
            double jaggedLift = Math.pow(Math.max(0.0, jagged), 1.55) * 38.0 * jaggedMask;

            double plateauMask = FastNoise.smoothstep(0.04, 0.32, cont)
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

            height = baseHeight + inland * 9.5 + alpineLift + jaggedLift + plateauHeight + rolling + duneWave;

            // Smoothly blended Exotic Overworld Biomes (NO vertical shear walls at borders!)
            if (exoticEnabled && cont >= -0.04) {
                double blend = BiomeSampler.exoticBlend(seed, wx, wz, exoticRarity)
                        * FastNoise.smoothstep(-0.04, 0.06, cont);
                if (blend > 0.01) {
                    CustomBiome candidate = BiomeSampler.sampleOverworld(seed, (int) Math.floor(wx), (int) Math.floor(wz));
                    double targetH = shapeExoticTerrain(candidate, height, seaLevel, ridges, jagged, detail, sx, sz);
                    height = FastNoise.lerp(height, targetH, blend);
                    if (blend > 0.45) {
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

        Biome biome = (exoticBiome != null && height < 160)
                ? exoticBiome.getVanillaBiome()
                : pickBiome(cont, temp, humid, height, seaLevel, riverFactor);
        return new Sample(height, cont, temp, humid, riverFactor, detail, biome, exoticBiome);
    }

    private double shapeExoticTerrain(CustomBiome cb, double baseH, int seaLevel,
                                      double ridges, double jagged, double detail, double sx, double sz) {
        return switch (cb) {
            case AETHER_SPIRES -> {
                double spire = Math.pow(Math.max(0.0, jagged), 2.0) * 56.0;
                yield Math.max(baseH, seaLevel + 6.0 + spire + detail * 4.0);
            }
            case SAKURA_HIGHLANDS -> {
                double raw = Math.max(baseH, seaLevel + 14.0 + ridges * 32.0);
                double rel = raw - seaLevel;
                double step = 9.0;
                double idx = Math.floor(rel / step);
                double smooth = FastNoise.smoothstep(0.22, 0.78, (rel / step) - idx);
                yield seaLevel + (idx + smooth) * step;
            }
            case SALTFLAT_MIRAGE -> {
                double pan = seaLevel + 2.4 + detail * 0.6;
                double brine = detailNoise.fbm2D(sx * 0.010, sz * 0.010, 2, 2.0, 0.5);
                yield (brine < -0.22) ? (seaLevel - 2.0) : FastNoise.lerp(pan, baseH, 0.14);
            }
            case CRIMSON_CANYONLANDS -> {
                double raw = Math.max(baseH + 8.0, seaLevel + 18.0 + ridges * 46.0);
                double rel = raw - seaLevel;
                double step = 10.0;
                double idx = Math.floor(rel / step);
                double smooth = FastNoise.smoothstep(0.18, 0.82, (rel / step) - idx);
                yield seaLevel + (idx + smooth) * step;
            }
            case EMERALD_KARST -> {
                double dome = Math.pow(Math.max(0.0, ridges), 1.25) * 44.0;
                yield seaLevel + 4.0 + dome + detail * 2.5;
            }
            case WHISPERING_MIRE -> FastNoise.lerp(seaLevel + 0.8 + detail * 3.0, baseH, 0.22);
            case OBSIDIAN_RIFT -> {
                double riftVal = Math.abs(detailNoise.fbm2D(sx * 0.006, sz * 0.006, 2, 2.0, 0.5));
                yield (riftVal < 0.07) ? (seaLevel - 7.0) : (baseH + Math.max(0.0, jagged) * 20.0);
            }
            case ASHEN_CALDERA -> baseH + Math.pow(Math.max(0.0, ridges), 1.5) * 28.0;
            case FROSTSPIRE_GLACIER -> Math.max(baseH, seaLevel + 8.0 + Math.pow(Math.max(0.0, ridges), 1.4) * 42.0);
            default -> baseH;
        };
    }

    private Biome pickBiome(double cont, double temp, double humid, double height, int seaLevel, double riverFactor) {
        if (riverFactor > 0.35) {
            return temp < -0.24 ? Biome.FROZEN_RIVER : Biome.RIVER;
        }
        if (cont < -0.32) {
            return temp < -0.28 ? Biome.FROZEN_OCEAN : (temp > 0.22 ? Biome.WARM_OCEAN : Biome.DEEP_OCEAN);
        }
        if (cont < -0.12) {
            return temp < -0.28 ? Biome.FROZEN_OCEAN : (temp > 0.14 ? Biome.WARM_OCEAN : Biome.OCEAN);
        }
        if (cont < -0.102) {
            return temp < -0.24 ? Biome.SNOWY_BEACH : Biome.BEACH;
        }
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

        if (temp < -0.24) {
            return humid > 0.02 ? Biome.SNOWY_TAIGA : Biome.SNOWY_PLAINS;
        }
        if (temp < -0.06) {
            return humid > 0.04 ? Biome.TAIGA : Biome.PLAINS;
        }
        if (temp > 0.20) {
            if (humid < -0.10) {
                return cont > 0.36 ? Biome.BADLANDS : Biome.DESERT;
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
