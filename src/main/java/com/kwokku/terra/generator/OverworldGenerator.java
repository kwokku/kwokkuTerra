package com.kwokku.terra.generator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.EarthBiomeProvider;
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
    private long cachedSeed = Long.MIN_VALUE;

    public OverworldGenerator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    private synchronized void ensureInit(long seed) {
        if (this.cachedSeed != seed || this.climate == null) {
            this.climate = new EarthClimate(seed);
            this.caveWarpNoise = new FastNoise(seed + 19301L);
            this.caveSpaghettiA = new FastNoise(seed + 44017L);
            this.caveSpaghettiB = new FastNoise(seed + 88177L);
            this.caveCavernNoise = new FastNoise(seed + 131071L);
            this.cavePillarNoise = new FastNoise(seed + 177773L);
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
                plugin.getPluginConfig().isClassicBiomesMerged()
        );
        int surfaceY = (int) Math.round(Math.max(worldInfo.getMinHeight() + 12, Math.min(worldInfo.getMaxHeight() - 18, s.height())));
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

        EarthClimate.Sample[][] grid = new EarthClimate.Sample[16][16];
        int[][] heights = new int[16][16];

        for (int lx = 0; lx < 16; lx++) {
            int wx = (chunkX << 4) + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = (chunkZ << 4) + lz;
                EarthClimate.Sample s = climate.sample(wx, wz, seaLevel, baseHeight, mountainBoost, deepOceanDepth, rivers, mergeClassic100);
                grid[lx][lz] = s;
                heights[lx][lz] = (int) Math.round(Math.max(minY + 12, Math.min(maxY - 18, s.height())));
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

                // Keep a thicker ceiling under oceans/rivers so caves never drain ocean floors awkwardly
                int caveCeilingLimit = (surfaceY < seaLevel) ? (surfaceY - 10) : (surfaceY - 6);

                for (int y = minY + 5; y <= surfaceY - 4; y++) {
                    if (naturalCaves && y <= caveCeilingLimit && y > minY + 6) {
                        if (shouldCarveTerraCave(wx, y, wz, minY, caveCeilingLimit)) {
                            chunkData.setBlock(lx, y, lz, y <= minY + 9 ? Material.LAVA : Material.CAVE_AIR);
                            continue;
                        }
                    }

                    if (y < 0 || (y < 7 && random.nextInt(7) < (7 - y))) {
                        chunkData.setBlock(lx, y, lz, Material.DEEPSLATE);
                    } else if (slope >= 4 && y > surfaceY - 12 && (y + wx) % 9 == 0) {
                        chunkData.setBlock(lx, y, lz, Material.TUFF);
                    } else {
                        chunkData.setBlock(lx, y, lz, Material.STONE);
                    }
                }

                Biome b = s.biome();
                String bKey = CompatUtils.biomeKey(b);
                Material subBlock = Material.DIRT;
                Material topBlock = Material.GRASS_BLOCK;

                if (s.riverFactor() > 0.25 && surfaceY <= seaLevel) {
                    topBlock = switch (random.nextInt(4)) {
                        case 0 -> Material.CLAY;
                        case 1 -> Material.SAND;
                        default -> Material.GRAVEL;
                    };
                    subBlock = Material.CLAY;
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
                } else if (slope >= 4 && surfaceY > seaLevel + 6) {
                    topBlock = (surfaceY > 118) ? Material.CALCITE : Material.STONE;
                    subBlock = Material.STONE;
                } else if (surfaceY >= 130 || bKey.contains("JAGGED_PEAKS")) {
                    topBlock = Material.SNOW_BLOCK;
                    subBlock = Material.PACKED_ICE;
                } else if (bKey.contains("TAIGA") && s.detail() > 0.14) {
                    topBlock = Material.PODZOL;
                } else if (bKey.contains("SWAMP") && surfaceY <= seaLevel + 2 && s.detail() > 0.08) {
                    topBlock = Material.MUD;
                }

                for (int y = Math.max(minY + 5, surfaceY - 3); y < surfaceY; y++) {
                    chunkData.setBlock(lx, y, lz, subBlock);
                }
                chunkData.setBlock(lx, surfaceY, lz, topBlock);

                if (surfaceY < seaLevel) {
                    for (int y = surfaceY + 1; y <= seaLevel; y++) {
                        if (y == seaLevel && bKey.contains("FROZEN")) {
                            chunkData.setBlock(lx, y, lz, Material.ICE);
                        } else {
                            chunkData.setBlock(lx, y, lz, Material.WATER);
                        }
                    }
                } else if ((bKey.contains("SNOW") || surfaceY >= 120) && surfaceY > seaLevel + 1 && surfaceY + 1 < maxY) {
                    chunkData.setBlock(lx, surfaceY + 1, lz, Material.SNOW);
                }
            }
        }
    }

    /**
     * Terra-inspired multi-layered cave carving:
     * 1. Domain-warped winding spaghetti tunnels across upper & deep stone layers
     * 2. Broad cathedral cheese caverns at mid-to-deep elevations with natural support pillars
     */
    private boolean shouldCarveTerraCave(int wx, int y, int wz, int minY, int ceilingY) {
        double warpX = caveWarpNoise.noise3D(wx * 0.018, y * 0.024, wz * 0.018) * 14.0;
        double warpZ = caveWarpNoise.noise3D((wx + 5000.0) * 0.018, y * 0.024, (wz - 5000.0) * 0.018) * 14.0;
        double sx = wx + warpX;
        double sz = wz + warpZ;

        // 1. Winding spaghetti tunnels (stronger mid-depth, tapered near surface & bedrock)
        double s1 = caveSpaghettiA.noise3D(sx * 0.022, y * 0.036, sz * 0.022);
        double s2 = caveSpaghettiB.noise3D(sx * 0.022, y * 0.036, sz * 0.022);
        double depthTaper = FastNoise.smoothstep(minY + 6, minY + 18, y)
                * (1.0 - FastNoise.smoothstep(ceilingY - 12, ceilingY, y));
        double tunnelThreshold = 0.0045 + 0.0065 * depthTaper;
        if ((s1 * s1 + s2 * s2) < tunnelThreshold) {
            return true;
        }

        // 2. Large natural caverns (y from -48 to +28) with stone/deepslate support pillars
        if (y >= minY + 12 && y <= 28) {
            double cavern = caveCavernNoise.noise3D(sx * 0.011, y * 0.022, sz * 0.011);
            double detail = caveSpaghettiA.noise3D(wx * 0.032, y * 0.045, wz * 0.032) * 0.14;
            if (cavern + detail > 0.34) {
                // Leave natural rock columns in huge halls like Terra caves
                double pillar = Math.abs(cavePillarNoise.noise2D(wx * 0.045, wz * 0.045));
                if (pillar < 0.065) {
                    return false;
                }
                return true;
            }
        }
        return false;
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return true; }
    @Override public boolean shouldGenerateDecorations() { return true; }
    @Override public boolean shouldGenerateMobs() { return true; }
    @Override public boolean shouldGenerateStructures() { return true; }

    @Override
    public List<BlockPopulator> getDefaultPopulators(org.bukkit.World world) {
        return List.of(new OverworldPopulator(plugin));
    }
}
