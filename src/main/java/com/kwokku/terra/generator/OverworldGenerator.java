package com.kwokku.terra.generator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.EarthBiomeProvider;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.biome.EarthClimate;
import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.populator.OverworldPopulator;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

public class OverworldGenerator extends ChunkGenerator {

    private final KwokkuTerraPlugin plugin;
    private EarthClimate climate;
    private FastNoise caveWarpNoise;
    private FastNoise caveSpaghettiA;
    private FastNoise caveSpaghettiB;
    private FastNoise caveCavernNoise;
    private FastNoise cavePillarNoise;
    private FastNoise cliffOverhangNoise;
    private FastNoise strataNoise;
    private long cachedSeed = Long.MIN_VALUE;

    public OverworldGenerator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    private synchronized void ensureInit(long seed) {
        if (this.cachedSeed != seed || this.climate == null) {
            this.climate = EarthClimate.getForSeed(seed);
            this.caveWarpNoise = new FastNoise(seed + 19301L);
            this.caveSpaghettiA = new FastNoise(seed + 44017L);
            this.caveSpaghettiB = new FastNoise(seed + 88177L);
            this.caveCavernNoise = new FastNoise(seed + 131071L);
            this.cavePillarNoise = new FastNoise(seed + 177773L);
            this.cliffOverhangNoise = new FastNoise(seed + 245111L);
            this.strataNoise = new FastNoise(seed + 289013L);
            this.cachedSeed = seed;
        }
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) {
        return new EarthBiomeProvider(plugin);
    }

    @Override
    public int getBaseHeight(WorldInfo worldInfo, Random random, int x, int z, HeightMap heightMap) {
        ensureInit(worldInfo.getSeed());
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        EarthClimate.Sample s = climate.sample(
                x, z,
                seaLevel,
                plugin.getPluginConfig().getBaseHeight(),
                plugin.getPluginConfig().getMountainBoost(),
                plugin.getPluginConfig().getDeepOceanDepth(),
                plugin.getPluginConfig().isRiversEnabled(),
                plugin.getPluginConfig().isClassicBiomesMerged(),
                plugin.getPluginConfig().isExoticBiomesEnabled(),
                plugin.getPluginConfig().getExoticBiomeRarity()
        );
        int surfaceY = computeSurfaceY(s, worldInfo.getMinHeight(), worldInfo.getMaxHeight(), seaLevel);
        if (heightMap == HeightMap.WORLD_SURFACE || heightMap == HeightMap.WORLD_SURFACE_WG) {
            return Math.max(surfaceY, seaLevel);
        }
        return surfaceY;
    }

    @Override
    public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
        ensureInit(worldInfo.getSeed());

        int minY = worldInfo.getMinHeight();
        int maxY = worldInfo.getMaxHeight();
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        int baseHeight = plugin.getPluginConfig().getBaseHeight();
        int mountainBoost = plugin.getPluginConfig().getMountainBoost();
        int deepOceanDepth = plugin.getPluginConfig().getDeepOceanDepth();
        boolean rivers = plugin.getPluginConfig().isRiversEnabled();
        boolean mergeClassic100 = plugin.getPluginConfig().isClassicBiomesMerged();
        boolean naturalCaves = plugin.getPluginConfig().isNaturalCavesEnabled();
        boolean overhangs = plugin.getPluginConfig().isMountainOverhangsEnabled();
        boolean exoticEnabled = plugin.getPluginConfig().isExoticBiomesEnabled();
        double exoticRarity = plugin.getPluginConfig().getExoticBiomeRarity();

        EarthClimate.Sample[][] grid = new EarthClimate.Sample[16][16];
        int[][] heights = new int[16][16];

        for (int lx = 0; lx < 16; lx++) {
            int wx = (chunkX << 4) + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = (chunkZ << 4) + lz;
                EarthClimate.Sample s = climate.sample(wx, wz, seaLevel, baseHeight, mountainBoost, deepOceanDepth, rivers, mergeClassic100, exoticEnabled, exoticRarity);
                grid[lx][lz] = s;
                heights[lx][lz] = computeSurfaceY(s, minY, maxY, seaLevel);
            }
        }

        for (int lx = 0; lx < 16; lx++) {
            int wx = (chunkX << 4) + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = (chunkZ << 4) + lz;
                EarthClimate.Sample s = grid[lx][lz];
                int surfaceY = heights[lx][lz];

                int hL = lx > 0 ? heights[lx - 1][lz] : surfaceY;
                int hR = lx < 15 ? heights[lx + 1][lz] : surfaceY;
                int hD = lz > 0 ? heights[lx][lz - 1] : surfaceY;
                int hU = lz < 15 ? heights[lx][lz + 1] : surfaceY;
                int slope = Math.max(Math.abs(hL - hR), Math.abs(hD - hU));

                chunkData.setBlock(lx, minY, lz, Material.BEDROCK);
                for (int y = minY + 1; y <= minY + 4; y++) {
                    chunkData.setBlock(lx, y, lz, random.nextInt(y - minY + 1) == 0 ? Material.BEDROCK : Material.DEEPSLATE);
                }

                // Thick 12-block roof under oceans & rivers; mountain flanks can open natural cave entrances
                boolean underwater = (surfaceY <= seaLevel + 1) || (s.riverFactor() > 0.15);
                boolean mountainEntrance = !underwater && surfaceY >= 92 && slope >= 3
                        && caveWarpNoise.noise2D(wx * 0.015, wz * 0.015) > 0.24;
                int caveCeilingLimit = underwater ? (surfaceY - 12)
                        : (mountainEntrance ? (surfaceY - 1) : (surfaceY - 6));

                double strataShift = strataNoise.noise2D(wx * 0.018, wz * 0.018) * 6.0;
                boolean steepMountain = !underwater && surfaceY >= 90 && slope >= 3;

                for (int y = minY + 5; y <= surfaceY - 4; y++) {
                    if (naturalCaves && y <= caveCeilingLimit && y > minY + 6) {
                        if (shouldCarveTerraCave(wx, y, wz, minY, caveCeilingLimit)) {
                            chunkData.setBlock(lx, y, lz, y <= minY + 9 ? Material.LAVA : Material.CAVE_AIR);
                            continue;
                        }
                    }

                    // 3D sloped-cheese cliff carving on steep mountain walls for realistic overhangs & rocky alcoves
                    if (overhangs && steepMountain && y >= surfaceY - 34 && y > seaLevel + 8) {
                        double ov = cliffOverhangNoise.noise3D(wx * 0.028, y * 0.038, wz * 0.028);
                        if (ov > 0.37) {
                            chunkData.setBlock(lx, y, lz, Material.CAVE_AIR);
                            continue;
                        }
                    }

                    if (y < 0 || (y < 7 && random.nextInt(7) < (7 - y))) {
                        chunkData.setBlock(lx, y, lz, Material.DEEPSLATE);
                    } else if (steepMountain && y > seaLevel + 14) {
                        chunkData.setBlock(lx, y, lz, pickMountainStrataBlock(y, strataShift, surfaceY));
                    } else {
                        chunkData.setBlock(lx, y, lz, Material.STONE);
                    }
                }

                Biome b = s.biome();
                String bKey = CompatUtils.biomeKey(b);
                Material subBlock = Material.DIRT;
                Material topBlock = Material.GRASS_BLOCK;

                CustomBiome exotic = s.exoticBiome();
                if (exotic != null && surfaceY >= seaLevel) {
                    if (exotic == CustomBiome.CRIMSON_CANYONLANDS) {
                        int band = Math.floorMod(surfaceY + (int) Math.round(strataShift), 7);
                        topBlock = switch (band) {
                            case 0 -> Material.RED_TERRACOTTA;
                            case 1 -> Material.ORANGE_TERRACOTTA;
                            case 2 -> Material.YELLOW_TERRACOTTA;
                            case 3 -> Material.WHITE_TERRACOTTA;
                            case 4 -> Material.RED_SAND;
                            default -> Material.TERRACOTTA;
                        };
                        subBlock = Material.RED_SANDSTONE;
                    } else if (exotic == CustomBiome.ASHEN_CALDERA) {
                        topBlock = (random.nextInt(14) == 0 && slope <= 2) ? Material.MAGMA_BLOCK : exotic.getTopBlock();
                        subBlock = (slope >= 3) ? exotic.getAccentBlock() : exotic.getSubBlock();
                    } else if (exotic == CustomBiome.OBSIDIAN_RIFT) {
                        topBlock = (random.nextInt(9) == 0) ? Material.CRYING_OBSIDIAN : (random.nextInt(5) == 0 ? exotic.getAccentBlock() : exotic.getTopBlock());
                        subBlock = exotic.getSubBlock();
                    } else if (exotic == CustomBiome.SALTFLAT_MIRAGE) {
                        topBlock = (random.nextInt(5) == 0) ? Material.SMOOTH_QUARTZ : Material.CALCITE;
                        subBlock = Material.SANDSTONE;
                    } else if (exotic == CustomBiome.AETHER_SPIRES || exotic == CustomBiome.EMERALD_KARST) {
                        topBlock = (slope >= 3) ? exotic.getAccentBlock() : exotic.getTopBlock();
                        subBlock = exotic.getSubBlock();
                    } else {
                        topBlock = (slope >= 4) ? exotic.getAccentBlock() : exotic.getTopBlock();
                        subBlock = exotic.getSubBlock();
                    }
                } else if (s.riverFactor() > 0.25 && surfaceY <= seaLevel) {
                    topBlock = switch (random.nextInt(4)) {
                        case 0 -> Material.CLAY;
                        case 1 -> Material.SAND;
                        default -> Material.GRAVEL;
                    };
                    subBlock = Material.CLAY;
                } else if (surfaceY < seaLevel && exotic == CustomBiome.SALTFLAT_MIRAGE) {
                    topBlock = Material.PRISMARINE;
                    subBlock = Material.CALCITE;
                } else if (surfaceY < seaLevel) {
                    if (bKey.contains("WARM_OCEAN") && random.nextInt(6) == 0) {
                        topBlock = Material.CALCITE;
                        subBlock = Material.SANDSTONE;
                    } else {
                        topBlock = (surfaceY >= seaLevel - 4) ? Material.SAND : (random.nextInt(5) == 0 ? Material.CLAY : Material.GRAVEL);
                        subBlock = (surfaceY >= seaLevel - 5) ? Material.SANDSTONE : Material.STONE;
                    }
                } else if (bKey.contains("DESERT") || bKey.contains("BEACH")) {
                    topBlock = Material.SAND;
                    subBlock = Material.SANDSTONE;
                } else if (bKey.contains("BADLANDS")) {
                    topBlock = Material.RED_SAND;
                    subBlock = Material.TERRACOTTA;
                } else if (surfaceY >= 158 || bKey.contains("FROZEN_PEAKS")) {
                    if (slope >= 4) {
                        topBlock = pickMountainStrataBlock(surfaceY, strataShift, surfaceY);
                        subBlock = Material.DEEPSLATE;
                    } else if (slope == 3) {
                        topBlock = random.nextBoolean() ? Material.PACKED_ICE : Material.CALCITE;
                        subBlock = Material.PACKED_ICE;
                    } else {
                        topBlock = Material.SNOW_BLOCK;
                        subBlock = random.nextInt(3) == 0 ? Material.BLUE_ICE : Material.PACKED_ICE;
                    }
                } else if (surfaceY >= 130 || bKey.contains("JAGGED_PEAKS") || bKey.contains("STONY_PEAKS")) {
                    if (slope >= 3) {
                        topBlock = pickMountainStrataBlock(surfaceY, strataShift, surfaceY);
                        subBlock = Material.STONE;
                    } else if (bKey.contains("JAGGED_PEAKS")) {
                        topBlock = Material.SNOW_BLOCK;
                        subBlock = Material.PACKED_ICE;
                    } else {
                        topBlock = (random.nextInt(4) == 0) ? Material.CALCITE : Material.ANDESITE;
                        subBlock = Material.STONE;
                    }
                } else if (slope >= 3 && surfaceY > seaLevel + 10) {
                    topBlock = (slope == 3 && random.nextInt(4) == 0)
                            ? Material.GRAVEL
                            : pickMountainStrataBlock(surfaceY, strataShift, surfaceY);
                    subBlock = Material.STONE;
                } else if ((bKey.contains("TAIGA") || bKey.contains("GROVE")) && s.detail() > 0.14) {
                    topBlock = Material.PODZOL;
                } else if (bKey.contains("SWAMP") && surfaceY <= seaLevel + 2 && s.detail() > 0.08) {
                    topBlock = Material.MUD;
                }

                for (int y = Math.max(minY + 5, surfaceY - 3); y < surfaceY; y++) {
                    chunkData.setBlock(lx, y, lz, subBlock);
                }
                chunkData.setBlock(lx, surfaceY, lz, topBlock);

                // 3D rocky crag protrusions above steep mountain cliffs (sloped_cheese jutting ledges)
                int effectiveTopY = surfaceY;
                if (overhangs && steepMountain && surfaceY >= 104 && surfaceY < maxY - 14) {
                    for (int dy = 1; dy <= 8; dy++) {
                        int py = surfaceY + dy;
                        double jut = cliffOverhangNoise.noise3D(wx * 0.032, py * 0.042, wz * 0.032);
                        if (jut < -0.34 - dy * 0.025) {
                            chunkData.setBlock(lx, py, lz, pickMountainStrataBlock(py, strataShift, surfaceY));
                            effectiveTopY = py;
                        }
                    }
                }

                if (surfaceY < seaLevel) {
                    for (int y = surfaceY + 1; y <= seaLevel; y++) {
                        if (y == seaLevel && bKey.contains("FROZEN")) {
                            chunkData.setBlock(lx, y, lz, Material.ICE);
                        } else {
                            chunkData.setBlock(lx, y, lz, Material.WATER);
                        }
                    }
                } else if ((bKey.contains("SNOW") || bKey.contains("GROVE") || bKey.contains("FROZEN_PEAKS") || effectiveTopY >= 142)
                        && slope <= 3 && effectiveTopY > seaLevel + 1 && effectiveTopY + 1 < maxY) {
                    chunkData.setBlock(lx, effectiveTopY + 1, lz, Material.SNOW);
                }
            }
        }
    }


    /**
     * Unified height calculation enforcing strict biome-to-elevation sync:
     * - Mountain / Canyon / Badlands / Highland biomes are always lifted at least 10-30 blocks above sea level.
     * - Ocean biomes stay strictly below sea level.
     */
    public static int computeSurfaceY(EarthClimate.Sample s, int minY, int maxY, int seaLevel) {
        double h = s.height();
        String bKey = CompatUtils.biomeKey(s.biome());

        if (bKey.contains("OCEAN")) {
            h = Math.min(h, seaLevel - 2.0);
        } else if (s.riverFactor() <= 0.15) {
            double minElevation = EarthClimate.getMinimumElevationForBiome(s.biome(), s.exoticBiome(), seaLevel, s.continentalness());
            if (minElevation > 0.0 && h < minElevation) {
                h = minElevation;
            } else if (!bKey.contains("BEACH") && !bKey.contains("RIVER") && !bKey.contains("SWAMP")) {
                // Guarantee regular inland biomes remain dry above sea level
                if (h < seaLevel + 1.0) {
                    h = seaLevel + 1.0;
                }
            }
        }
        return (int) Math.round(Math.max(minY + 12, Math.min(maxY - 20, h)));
    }

    private Material pickMountainStrataBlock(int y, double shift, int peakY) {
        int band = Math.floorMod((int) Math.round(y + shift), 18);
        if (peakY >= 152 && (band == 0 || band == 1 || band == 9)) {
            return Material.DEEPSLATE;
        }
        if (band == 4 || band == 5) {
            return Material.CALCITE;
        }
        if (band == 11 || band == 12) {
            return Material.TUFF;
        }
        if (band % 3 == 0) {
            return Material.ANDESITE;
        }
        return Material.STONE;
    }

    private boolean shouldCarveTerraCave(int wx, int y, int wz, int minY, int ceilingY) {
        double warpX = caveWarpNoise.noise3D(wx * 0.017, y * 0.022, wz * 0.017) * 16.0;
        double warpZ = caveWarpNoise.noise3D((wx + 5000.0) * 0.017, y * 0.022, (wz - 5000.0) * 0.017) * 16.0;
        double sx = wx + warpX;
        double sz = wz + warpZ;

        double s1 = caveSpaghettiA.noise3D(sx * 0.020, y * 0.032, sz * 0.020);
        double s2 = caveSpaghettiB.noise3D(sx * 0.020, y * 0.032, sz * 0.020);
        double depthTaper = FastNoise.smoothstep(minY + 6, minY + 16, y)
                * (1.0 - FastNoise.smoothstep(ceilingY - 10, ceilingY, y));
        double tunnelThreshold = 0.0055 + 0.0085 * depthTaper;
        if ((s1 * s1 + s2 * s2) < tunnelThreshold) {
            return true;
        }

        if (y >= minY + 11 && y <= 34) {
            double cavern = caveCavernNoise.noise3D(sx * 0.0082, y * 0.017, sz * 0.0082);
            double detail = caveSpaghettiA.noise3D(wx * 0.030, y * 0.042, wz * 0.030) * 0.13;
            double threshold = (y < -12) ? 0.25 : 0.29;
            if (cavern + detail > threshold) {
                double pillar = Math.abs(cavePillarNoise.noise2D(wx * 0.042, wz * 0.042));
                if (pillar < 0.130) {
                    return false;
                }
                return true;
            }
        }
        return false;
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return false; }
    @Override public boolean shouldGenerateDecorations() { return true; }
    @Override public boolean shouldGenerateMobs() { return true; }
    @Override public boolean shouldGenerateStructures() { return true; }

    @Override
    public List<BlockPopulator> getDefaultPopulators(org.bukkit.World world) {
        return List.of(new OverworldPopulator(plugin));
    }
}
