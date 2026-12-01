package com.kwokku.terra.biome;

import com.kwokku.terra.noise.FastNoise;
import org.bukkit.block.Biome;

/**
 * He thong khi hau & dia hinh gop 1.0.0 + 5.0.0 (ban 5.2.1):
 * - Tron vung mem mai giua bien sau, ran san ho lung linh, thung lung song,
 *   dat lien nhieu cay va vung nui cao.
 * - Vung dong bang co do doc thap giup Lang & cong trinh vanilla nam phang phiu, khong bi chim chon song.
 */
public final class EarthClimate {

    private final FastNoise warpA;
    private final FastNoise warpB;
    private final FastNoise continentNoise;
    private final FastNoise islandNoise;
    private final FastNoise tempNoise;
    private final FastNoise humidNoise;
    private final FastNoise erosionNoise;
    private final FastNoise ridgeNoise;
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
        this.ridgeNoise = new FastNoise(seed + 11311L);
        this.riverNoise = new FastNoise(seed + 15401L);
        this.detailNoise = new FastNoise(seed + 21011L);
        this.classic100Noise = new FastNoise(seed + 31415L);
    }

    public Sample sample(double wx, double wz, int seaLevel, int baseHeight, int mountainBoost,
                         int deepOceanDepth, boolean rivers, boolean mergeClassic100) {
        double wx1 = warpA.fbm2D(wx * 0.00072, wz * 0.00072, 3, 2.03, 0.5) * 130.0;
        double wz1 = warpA.fbm2D((wx + 13000.0) * 0.00072, (wz - 9000.0) * 0.00072, 3, 2.03, 0.5) * 130.0;
        double wx2 = warpB.fbm2D((wx + wx1) * 0.0022, (wz + wz1) * 0.0022, 2, 2.04, 0.5) * 26.0;
        double wz2 = warpB.fbm2D((wx + wx1 - 6000.0) * 0.0022, (wz + wz1 + 8000.0) * 0.0022, 2, 2.04, 0.5) * 26.0;

        double sx = wx + wx1 + wx2;
        double sz = wz + wz1 + wz2;

        double cont = continentNoise.fbm2D(sx * 0.00058, sz * 0.00058, 4, 2.04, 0.52);
        double archi = islandNoise.fbm2D(sx * 0.0023, sz * 0.0023, 3, 2.06, 0.5);
        if (cont < -0.15 && archi > 0.36) {
            cont += (archi - 0.36) * 1.15;
        }

        double temp = tempNoise.fbm2D(sx * 0.0005, sz * 0.0005, 3, 2.02, 0.5);
        double humid = humidNoise.fbm2D(sx * 0.0006, sz * 0.0006, 3, 2.04, 0.5);
        double erosion = erosionNoise.fbm2D(sx * 0.0013, sz * 0.0013, 3, 2.07, 0.5);
        double ridges = ridgeNoise.ridged2D(sx * 0.0019, sz * 0.0019, 4);
        double detail = detailNoise.fbm2D(wx * 0.0052, wz * 0.0052, 3, 2.08, 0.45);
        double classicWave = mergeClassic100 ? classic100Noise.fbm2D(sx * 0.0016, sz * 0.0016, 3, 2.05, 0.5) : 0.0;

        if (mergeClassic100) {
            humid += classicWave * 0.16;
            temp += classic100Noise.fbm2D((sx + 5000.0) * 0.0014, (sz - 5000.0) * 0.0014, 2, 2.02, 0.5) * 0.12;
        }

        double height;
        boolean isOcean = cont < -0.12;
        boolean isBeach = cont >= -0.12 && cont < -0.045;

        if (isOcean) {
            double deepT = FastNoise.smoothstep(-0.56, -0.12, cont);
            double trench = Math.max(0.0, detailNoise.ridged2D(sx * 0.003, sz * 0.003, 2) - 0.36) * 9.0 * (1.0 - deepT);
            height = (seaLevel - deepOceanDepth) + deepT * (deepOceanDepth - 3.0) - trench + detail * 1.8;
        } else if (isBeach) {
            double beachT = FastNoise.smoothstep(-0.12, -0.045, cont);
            height = (seaLevel - 1.2) + beachT * 3.2 + detail * 0.55;
        } else {
            double inland = FastNoise.smoothstep(-0.045, 0.52, cont);
            double mountainMask = FastNoise.smoothstep(0.14, 0.52, cont) * FastNoise.smoothstep(-0.05, 0.48, -erosion);
            double duneWave = (temp > 0.22 && humid < -0.08)
                    ? Math.sin(sx * 0.024 + detail * 1.8) * 2.2 + detail * 1.4
                    : 0.0;

            double peaks = Math.pow(Math.max(0.0, ridges), 1.45) * mountainBoost * mountainMask;
            double flatRolling = detail * (1.8 + mountainMask * 3.2) + (mergeClassic100 ? classicWave * 4.5 : 0.0);
            height = baseHeight + inland * 10.5 + peaks + flatRolling + duneWave;
        }

        double riverFactor = 0.0;
        if (rivers && !isOcean && height > seaLevel - 2.0) {
            double rVal = Math.abs(riverNoise.fbm2D(sx * 0.0011, sz * 0.0011, 3, 2.03, 0.5));
            double valleyWidth = 0.072;
            double channelWidth = 0.032;
            if (rVal < valleyWidth) {
                double valleyT = 1.0 - FastNoise.smoothstep(channelWidth, valleyWidth, rVal);
                height = FastNoise.lerp(height, Math.min(height, seaLevel + 2.5), valleyT * 0.75);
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
        if (cont < -0.045) {
            return temp < -0.24 ? Biome.SNOWY_BEACH : Biome.BEACH;
        }
        if (height >= 126) {
            return temp < 0.05 ? Biome.JAGGED_PEAKS : Biome.STONY_PEAKS;
        }
        if (height >= 108) {
            return temp < -0.08 ? Biome.SNOWY_SLOPES : Biome.MEADOW;
        }

        if (temp < -0.24) {
            return humid > 0.02 ? Biome.SNOWY_TAIGA : Biome.SNOWY_PLAINS;
        }
        if (temp < -0.06) {
            return humid > 0.04 ? Biome.TAIGA : Biome.PLAINS;
        }
        if (temp > 0.20) {
            if (humid < -0.10) {
                return cont > 0.38 ? Biome.BADLANDS : Biome.DESERT;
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
