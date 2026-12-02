package com.kwokku.terra.biome;

import com.kwokku.terra.noise.FastNoise;
import org.bukkit.block.Biome;

public final class EarthClimate {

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
        // Large-scale domain warp for sweeping tectonic mountain chains & organic valleys
        double wx1 = warpA.fbm2D(wx * 0.00062, wz * 0.00062, 3, 2.03, 0.5) * 165.0;
        double wz1 = warpA.fbm2D((wx + 13000.0) * 0.00062, (wz - 9000.0) * 0.00062, 3, 2.03, 0.5) * 165.0;
        double wx2 = warpB.fbm2D((wx + wx1) * 0.0021, (wz + wz1) * 0.0021, 2, 2.04, 0.5) * 32.0;
        double wz2 = warpB.fbm2D((wx + wx1 - 6000.0) * 0.0021, (wz + wz1 + 8000.0) * 0.0021, 2, 2.04, 0.5) * 32.0;

        double sx = wx + wx1 + wx2;
        double sz = wz + wz1 + wz2;

        double cont = continentNoise.fbm2D(sx * 0.00052, sz * 0.00052, 4, 2.04, 0.52);
        double archi = islandNoise.fbm2D(sx * 0.0022, sz * 0.0022, 3, 2.06, 0.5);
        if (cont < -0.15 && archi > 0.36) {
            cont += (archi - 0.36) * 1.15;
        }

        double temp = tempNoise.fbm2D(sx * 0.00048, sz * 0.00048, 3, 2.02, 0.5);
        double humid = humidNoise.fbm2D(sx * 0.00056, sz * 0.00056, 3, 2.04, 0.5);
        double erosion = erosionNoise.fbm2D(sx * 0.00105, sz * 0.00105, 3, 2.05, 0.5);

        // Sweeping mountain chains + sharp secondary ridges + jagged alpine spikes (Terralith style)
        double chain = mountainChainNoise.ridged2D(sx * 0.00085, sz * 0.00085, 4);
        double ridges = ridgeNoise.ridged2D(sx * 0.00195, sz * 0.00195, 4);
        double jagged = jaggedNoise.ridged2D(wx * 0.0046, wz * 0.0046, 3);
        double plateauVal = plateauNoise.fbm2D(sx * 0.00135, sz * 0.00135, 3, 2.02, 0.48);
        double detail = detailNoise.fbm2D(wx * 0.0052, wz * 0.0052, 3, 2.08, 0.45);
        double classicWave = mergeClassic100 ? classic100Noise.fbm2D(sx * 0.0015, sz * 0.0015, 3, 2.05, 0.5) : 0.0;

        if (mergeClassic100) {
            humid += classicWave * 0.14;
            temp += classic100Noise.fbm2D((sx + 5000.0) * 0.0014, (sz - 5000.0) * 0.0014, 2, 2.02, 0.5) * 0.10;
        }

        double height;
        boolean isOcean = cont < -0.12;
        boolean isBeach = cont >= -0.12 && cont < -0.095;

        if (isOcean) {
            double deepT = FastNoise.smoothstep(-0.56, -0.12, cont);
            double trench = Math.max(0.0, detailNoise.ridged2D(sx * 0.003, sz * 0.003, 2) - 0.36) * 9.0 * (1.0 - deepT);
            height = (seaLevel - deepOceanDepth) + deepT * (deepOceanDepth - 3.0) - trench + detail * 1.8;
        } else if (isBeach) {
            double beachT = FastNoise.smoothstep(-0.12, -0.095, cont);
            height = (seaLevel - 0.8) + beachT * 2.6 + detail * 0.45;
        } else {
            double inland = FastNoise.smoothstep(-0.095, 0.42, cont);

            // Contrast factor: wide flat plains/valleys when erosion is high, towering ranges when erosion is low
            double flatFactor = FastNoise.smoothstep(0.08, 0.38, erosion);
            double rangeMask = FastNoise.smoothstep(-0.02, 0.32, cont)
                    * FastNoise.smoothstep(-0.22, 0.34, -erosion);

            // Combine continental spine (chain) and sharp ridges for dramatic alpine massifs
            double rawPeak = Math.max(0.0, chain * 0.65 + ridges * 0.55 - 0.12);
            double shapedPeak = Math.pow(Math.min(1.45, rawPeak), 1.32);
            double alpineLift = shapedPeak * mountainBoost * rangeMask;

            // High-altitude jaggedness kicks in only on towering peaks to carve razor crests
            double jaggedMask = FastNoise.smoothstep(45.0, 105.0, alpineLift);
            double jaggedLift = Math.pow(Math.max(0.0, jagged), 1.6) * 34.0 * jaggedMask;

            // Terraced plateaus (stepped mesa/highland ledges) in mid-erosion zones
            double plateauMask = FastNoise.smoothstep(0.04, 0.34, cont)
                    * (1.0 - flatFactor * 0.7)
                    * FastNoise.smoothstep(0.18, 0.42, plateauVal);
            double plateauHeight = 0.0;
            if (plateauMask > 0.01) {
                double rawP = plateauMask * 36.0;
                // Smooth terracing step every ~12 blocks for realistic geological ledges
                double step = 12.0;
                double idx = Math.floor(rawP / step);
                double frac = (rawP / step) - idx;
                double smoothStep = FastNoise.smoothstep(0.15, 0.85, frac);
                plateauHeight = (idx + smoothStep) * step;
            }

            double duneWave = (temp > 0.22 && humid < -0.08 && rangeMask < 0.25)
                    ? Math.sin(sx * 0.024 + detail * 1.8) * 2.2 + detail * 1.4
                    : 0.0;

            double rolling = detail * (1.2 + (1.0 - flatFactor) * 3.6 + jaggedMask * 3.0)
                    + (mergeClassic100 ? classicWave * 3.2 * (1.0 - flatFactor * 0.6) : 0.0);

            height = baseHeight + inland * 9.0 + alpineLift + jaggedLift + plateauHeight + rolling + duneWave;
        }

        // Rivers & Deep Mountain Gorges
        double riverFactor = 0.0;
        if (rivers && !isOcean && height > seaLevel - 2.0) {
            double rVal = Math.abs(riverNoise.fbm2D(sx * 0.00105, sz * 0.00105, 3, 2.03, 0.5));
            boolean inMountains = height > seaLevel + 32.0;
            double valleyWidth = inMountains ? 0.085 : 0.068;
            double channelWidth = 0.030;
            if (rVal < valleyWidth) {
                double valleyT = 1.0 - FastNoise.smoothstep(channelWidth, valleyWidth, rVal);
                // Steep gorge walls in mountains, gentle floodplains in lowlands
                double gorgeCurve = inMountains ? Math.pow(valleyT, 1.85) : valleyT * 0.78;
                height = FastNoise.lerp(height, Math.min(height, seaLevel + 2.0), gorgeCurve);
            }
            if (rVal < channelWidth) {
                riverFactor = 1.0 - FastNoise.smoothstep(0.0, channelWidth, rVal);
                double bed = seaLevel - 5.5 - detail * 1.0;
                height = FastNoise.lerp(height, bed, riverFactor);
            }
        }

        Biome biome = pickBiome(cont, temp, humid, height, seaLevel, riverFactor);
        return new Sample(height, cont, temp, humid, riverFactor, detail, biome);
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
        if (cont < -0.095) {
            return temp < -0.24 ? Biome.SNOWY_BEACH : Biome.BEACH;
        }
        // Majestic Alpine Mountain Biome Tiers
        if (height >= 165) {
            return temp < 0.08 ? Biome.FROZEN_PEAKS : Biome.JAGGED_PEAKS;
        }
        if (height >= 132) {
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
            Biome biome
    ) {
    }
}
