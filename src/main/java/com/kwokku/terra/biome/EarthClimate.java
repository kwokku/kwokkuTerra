package com.kwokku.terra.biome;

import com.kwokku.terra.noise.FastNoise;
import org.bukkit.block.Biome;

/**
 * He thong khi hau & dia chat kieu Trai Dat:
 * Dung chung giua EarthBiomeProvider va OverworldGenerator de bien, dao, song,
 * sa mac, thao nguyen, dong bang, rung ram, rung lanh va nui tuyet khop nhau 100%.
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
    }

    public Sample sample(double wx, double wz, int seaLevel, int baseHeight, int mountainBoost, boolean rivers) {
        // Domain warping 2 tang tao duong bo bien & ranh gioi tu nhien nhu Trai Dat
        double wx1 = warpA.fbm2D(wx * 0.00075, wz * 0.00075, 3, 2.03, 0.5) * 140.0;
        double wz1 = warpA.fbm2D((wx + 13000.0) * 0.00075, (wz - 9000.0) * 0.00075, 3, 2.03, 0.5) * 140.0;
        double wx2 = warpB.fbm2D((wx + wx1) * 0.0024, (wz + wz1) * 0.0024, 2, 2.05, 0.5) * 32.0;
        double wz2 = warpB.fbm2D((wx + wx1 - 5000.0) * 0.0024, (wz + wz1 + 7000.0) * 0.0024, 2, 2.05, 0.5) * 32.0;

        double sx = wx + wx1 + wx2;
        double sz = wz + wz1 + wz2;

        // Luc dia rong lon + quan dao tu nhien ngoai khoi
        double cont = continentNoise.fbm2D(sx * 0.00055, sz * 0.00055, 5, 2.04, 0.52);
        double archi = islandNoise.fbm2D(sx * 0.0022, sz * 0.0022, 3, 2.06, 0.5);
        if (cont < -0.14 && archi > 0.34) {
            // Quan dao tu nhien giua bien
            cont += (archi - 0.34) * 1.15;
        }

        // Nhiet do & do am kieu dai khi hau (vung cuc lanh -> on doi -> nhiet doi/sa mac)
        double temp = tempNoise.fbm2D(sx * 0.00048, sz * 0.00048, 3, 2.02, 0.5);
        double humid = humidNoise.fbm2D(sx * 0.00058, sz * 0.00058, 3, 2.04, 0.5);
        double erosion = erosionNoise.fbm2D(sx * 0.0014, sz * 0.0014, 3, 2.07, 0.5);
        double ridges = ridgeNoise.ridged2D(sx * 0.0019, sz * 0.0019, 4);
        double detail = detailNoise.fbm2D(wx * 0.0068, wz * 0.0068, 3, 2.1, 0.45);

        double height;
        boolean isOcean = cont < -0.12;
        boolean isBeach = cont >= -0.12 && cont < -0.045;

        if (isOcean) {
            double deepT = FastNoise.smoothstep(-0.58, -0.12, cont);
            height = (seaLevel - 28.0) + deepT * 26.0 + detail * 2.5;
        } else if (isBeach) {
            double beachT = FastNoise.smoothstep(-0.12, -0.045, cont);
            height = (seaLevel - 1.5) + beachT * 4.0 + detail * 0.9;
        } else {
            double inland = FastNoise.smoothstep(-0.045, 0.52, cont);
            // Dong bang / thao nguyen phang rong, chi len nui cao o vung kien tao (erosion thap)
            double mountainMask = FastNoise.smoothstep(0.05, 0.48, cont) * FastNoise.smoothstep(-0.08, 0.45, -erosion);
            double duneWave = (temp > 0.22 && humid < -0.08)
                    ? Math.sin(sx * 0.032 + detail * 2.2) * 3.2 + detail * 2.0
                    : 0.0;

            double peaks = Math.pow(Math.max(0.0, ridges), 1.45) * mountainBoost * mountainMask;
            height = baseHeight + inland * 15.0 + peaks + detail * 5.0 + duneWave;
        }

        // Song uon luon tu nhien co thung lung thoai dan
        double riverFactor = 0.0;
        if (rivers && !isOcean && height > seaLevel - 2.0) {
            double rVal = Math.abs(riverNoise.fbm2D(sx * 0.00115, sz * 0.00115, 3, 2.03, 0.5));
            double valleyWidth = 0.068;
            double channelWidth = 0.034;
            if (rVal < valleyWidth) {
                double valleyT = 1.0 - FastNoise.smoothstep(channelWidth, valleyWidth, rVal);
                height = FastNoise.lerp(height, Math.min(height, seaLevel + 3.5), valleyT * 0.72);
            }
            if (rVal < channelWidth) {
                riverFactor = 1.0 - FastNoise.smoothstep(0.0, channelWidth, rVal);
                double bed = seaLevel - 5.5 - detail * 1.2;
                height = FastNoise.lerp(height, bed, riverFactor);
            }
        }

        Biome biome = pickBiome(cont, temp, humid, height, seaLevel, riverFactor);
        return new Sample(height, cont, temp, humid, riverFactor, detail, biome);
    }

    private Biome pickBiome(double cont, double temp, double humid, double height, int seaLevel, double riverFactor) {
        if (riverFactor > 0.35) {
            return temp < -0.22 ? Biome.FROZEN_RIVER : Biome.RIVER;
        }
        if (cont < -0.32) {
            return temp < -0.26 ? Biome.FROZEN_OCEAN : (temp > 0.24 ? Biome.WARM_OCEAN : Biome.DEEP_OCEAN);
        }
        if (cont < -0.12) {
            return temp < -0.26 ? Biome.FROZEN_OCEAN : Biome.OCEAN;
        }
        if (cont < -0.045) {
            return temp < -0.22 ? Biome.SNOWY_BEACH : Biome.BEACH;
        }
        // Nui cao
        if (height >= 132) {
            return temp < 0.08 ? Biome.JAGGED_PEAKS : Biome.STONY_PEAKS;
        }
        if (height >= 114) {
            return temp < -0.05 ? Biome.SNOWY_SLOPES : Biome.MEADOW;
        }

        // Vung lanh (Rung lanh / Dai nguyen tuyet)
        if (temp < -0.22) {
            return humid > -0.05 ? Biome.SNOWY_TAIGA : Biome.SNOWY_PLAINS;
        }
        if (temp < -0.04) {
            return humid > 0.0 ? Biome.TAIGA : Biome.PLAINS;
        }

        // Vung nong (Sa mac / Thao nguyen / Rung nhiet doi)
        if (temp > 0.20) {
            if (humid < -0.14) {
                return cont > 0.32 ? Biome.BADLANDS : Biome.DESERT;
            }
            if (humid < 0.14) {
                return Biome.SAVANNA;
            }
            return Biome.JUNGLE;
        }

        // Vung on doi (Dong bang / Rung la rong / Rung bach duong / Dam lay)
        if (humid < -0.12) {
            return Biome.SUNFLOWER_PLAINS;
        }
        if (humid < 0.06) {
            return Biome.PLAINS;
        }
        if (humid < 0.22) {
            return temp > 0.08 ? Biome.BIRCH_FOREST : Biome.FOREST;
        }
        if (height <= seaLevel + 5 && humid > 0.28) {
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
