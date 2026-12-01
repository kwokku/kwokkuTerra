package com.kwokku.terra.generator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.populator.OverworldPopulator;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.Collections;
import java.util.List;
import java.util.Random;

public class OverworldGenerator extends ChunkGenerator {

    private final KwokkuTerraPlugin plugin;
    private final BiomeProvider biomeProvider;

    public OverworldGenerator(KwokkuTerraPlugin plugin, BiomeProvider biomeProvider) {
        this.plugin = plugin;
        this.biomeProvider = biomeProvider;
    }

    @Override
    public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunk) {
        long seed = worldInfo.getSeed();
        int s = (int) (seed ^ (seed >>> 32));
        int minY = worldInfo.getMinHeight();
        int maxY = worldInfo.getMaxHeight();
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        double scale = plugin.getPluginConfig().getTerrainScale();
        boolean doIslands = plugin.getPluginConfig().isFloatingIslands();

        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int[][] surfaceHeights = new int[16][16];

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;

                CustomBiome centerBiome = BiomeSampler.sampleOverworld(seed, wx, wz);

                double blendedHeight = computeBlendedHeight(seed, s, wx, wz, seaLevel, scale);
                int topY = (int) FastNoise.clamp(Math.round(blendedHeight), minY + 12, maxY - 24);
                surfaceHeights[lx][lz] = topY;

                double cliffFactor = FastNoise.ridged2D(s + 991, wx * 0.008, wz * 0.008, 2);
                boolean allowOverhang = (centerBiome == CustomBiome.AETHER_SPIRES
                        || centerBiome == CustomBiome.CRIMSON_CANYONLANDS
                        || centerBiome == CustomBiome.SAKURA_HIGHLANDS
                        || centerBiome == CustomBiome.EMERALD_KARST) && cliffFactor > 0.55;

                int upperScanY = allowOverhang ? Math.min(maxY - 20, topY + 26) : topY;

                for (int y = minY + 1; y <= upperScanY; y++) {
                    boolean solid = (y <= topY);

                    if (allowOverhang && y > seaLevel + 4) {
                        double density3D = FastNoise.fbm3D(s + 2203, wx * 0.022, y * 0.032, wz * 0.022, 2);
                        double heightBias = (topY - y) / 18.0;
                        solid = (density3D + heightBias) > 0.05;
                    }

                    if (solid) {
                        if (y > surfaceHeights[lx][lz]) {
                            surfaceHeights[lx][lz] = y;
                        }
                        Material baseRock = pickStrataMaterial(centerBiome, s, wx, y, wz);
                        if (y < topY - 4) {
                            baseRock = RealisticCaveCarver.pickSubsurfaceBlock(s, wx, y, wz, baseRock);
                        }
                        chunk.setBlock(lx, y, lz, baseRock);
                    } else if (y <= seaLevel) {
                        chunk.setBlock(lx, y, lz,
                                (centerBiome == CustomBiome.FROSTSPIRE_GLACIER && y == seaLevel)
                                        ? Material.ICE : Material.WATER);
                    }
                }

                if (topY < seaLevel) {
                    for (int y = topY + 1; y <= seaLevel; y++) {
                        if (chunk.getType(lx, y, lz) == Material.AIR) {
                            boolean freeze = (centerBiome == CustomBiome.FROSTSPIRE_GLACIER && y == seaLevel);
                            chunk.setBlock(lx, y, lz, freeze ? Material.ICE : Material.WATER);
                        }
                    }
                }

                if (doIslands && maxY >= 220) {
                    generateFloatingIslandColumn(s, centerBiome, wx, wz, lx, lz, chunk);
                }
            }
        }

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                CustomBiome biome = BiomeSampler.sampleOverworld(seed, wx, wz);
                paintSurfaceColumn(s, biome, seaLevel, wx, wz, lx, lz, surfaceHeights[lx][lz], chunk);
            }
        }

        if (plugin.getPluginConfig().isRealisticCaves()) {
            RealisticCaveCarver.carveChunk(seed, chunkX, chunkZ, minY, maxY, surfaceHeights, chunk);
        }
    }

    private double computeBlendedHeight(long seed, int s, int wx, int wz, int seaLevel, double scale) {
        double hCenter = computeRawBiomeHeight(BiomeSampler.sampleOverworld(seed, wx, wz), s, wx, wz, seaLevel, scale);
        double hN = computeRawBiomeHeight(BiomeSampler.sampleOverworld(seed, wx, wz - 10), s, wx, wz, seaLevel, scale);
        double hS = computeRawBiomeHeight(BiomeSampler.sampleOverworld(seed, wx, wz + 10), s, wx, wz, seaLevel, scale);
        double hE = computeRawBiomeHeight(BiomeSampler.sampleOverworld(seed, wx + 10, wz), s, wx, wz, seaLevel, scale);
        double hW = computeRawBiomeHeight(BiomeSampler.sampleOverworld(seed, wx - 10, wz), s, wx, wz, seaLevel, scale);
        return hCenter * 0.44 + (hN + hS + hE + hW) * 0.14;
    }

    private double computeRawBiomeHeight(CustomBiome biome, int s, int wx, int wz, int seaLevel, double scale) {
        double continent = FastNoise.warpedFbm2D(s + 401, wx * 0.0028, wz * 0.0028, 0.55, 3);
        double detail = FastNoise.fbm2D(s + 503, wx * 0.014, wz * 0.014, 3, 2.0, 0.5);
        double ridge = FastNoise.ridged2D(s + 607, wx * 0.0065, wz * 0.0065, 3);

        double riverNoise = Math.abs(FastNoise.warpedFbm2D(s + 709, wx * 0.0019, wz * 0.0019, 0.8, 2));
        double riverCarve = FastNoise.smoothstep(0.08, 0.0, riverNoise) * 24.0;

        double h;
        switch (biome) {
            case AETHER_SPIRES -> {
                double cell = FastNoise.voronoiF1(s + 1009, wx * 0.022, wz * 0.022);
                double spireMask = FastNoise.smoothstep(0.46, 0.22, cell);
                double spireHeight = Math.pow(spireMask, 1.5) * (62.0 + ridge * 58.0);
                h = seaLevel - 6.0 + continent * 16.0 + spireHeight + detail * 5.0;
            }
            case ASHEN_CALDERA -> {
                double crater = FastNoise.voronoiF1(s + 1103, wx * 0.011, wz * 0.011);
                double rim = Math.exp(-Math.pow((crater - 0.55) / 0.17, 2.0)) * 56.0;
                h = seaLevel + 4.0 + rim + ridge * 26.0 + detail * 7.0;
            }
            case LUMINOUS_CRYSTALWOOD -> {
                h = seaLevel + 8.0 + continent * 20.0 + ridge * 22.0 + detail * 6.0;
            }
            case CRIMSON_CANYONLANDS -> {
                double raw = seaLevel + 18.0 + continent * 32.0 + ridge * 40.0;
                double stepped = Math.floor(raw / 9.0) * 9.0 + FastNoise.smoothstep(0.2, 0.8, (raw % 9.0) / 9.0) * 9.0;
                h = stepped - riverCarve * 1.4 + detail * 2.5;
            }
            case SAKURA_HIGHLANDS -> {
                double raw = seaLevel + 14.0 + continent * 28.0 + ridge * 22.0;
                double terrace = Math.floor(raw / 6.0) * 6.0 + FastNoise.smoothstep(0.15, 0.85, (raw % 6.0) / 6.0) * 6.0;
                h = terrace + detail * 3.0;
            }
            case FROSTSPIRE_GLACIER -> {
                double spike = Math.pow(ridge, 2.4) * 78.0;
                h = seaLevel + 6.0 + continent * 18.0 + spike + detail * 5.0;
            }
            case SALTFLAT_MIRAGE -> {
                double brine = FastNoise.smoothstep(-0.22, -0.42, continent) * 9.0;
                h = seaLevel + 2.5 + detail * 1.8 - brine + Math.max(0.0, ridge - 0.72) * 45.0;
            }
            case WHISPERING_MIRE -> {
                h = seaLevel - 2.0 + continent * 11.0 + detail * 6.0;
            }
            case EMERALD_KARST -> {
                double domeCell = FastNoise.voronoiF1(s + 1511, wx * 0.017, wz * 0.017);
                double dome = FastNoise.smoothstep(0.62, 0.14, domeCell) * (44.0 + Math.max(0, continent) * 32.0);
                h = seaLevel + 1.0 + dome + detail * 4.5 - riverCarve * 0.85;
            }
            case OBSIDIAN_RIFT -> {
                double crack = Math.abs(FastNoise.fbm2D(s + 1709, wx * 0.012, wz * 0.012, 2, 2.0, 0.5));
                double fissure = FastNoise.smoothstep(0.14, 0.0, crack) * 42.0;
                double shoulders = FastNoise.smoothstep(0.32, 0.14, crack) * 30.0;
                h = seaLevel + 6.0 + shoulders - fissure + ridge * 24.0;
            }
            default -> h = seaLevel + 6.0 + continent * 20.0 + detail * 5.0;
        }

        double delta = h - seaLevel;
        return seaLevel + delta * scale - (biome == CustomBiome.SALTFLAT_MIRAGE ? 0 : riverCarve * 0.45);
    }

    private Material pickStrataMaterial(CustomBiome biome, int s, int wx, int y, int wz) {
        if (y < 0) {
            return (y < -4 || FastNoise.hashDouble(s + y, wx, wz) < 0.5) ? Material.DEEPSLATE : Material.STONE;
        }
        switch (biome) {
            case CRIMSON_CANYONLANDS -> {
                int band = Math.floorMod(y + (int) (FastNoise.noise2D(s + 88, wx * 0.03, wz * 0.03) * 4), 14);
                return switch (band) {
                    case 0, 1 -> Material.ORANGE_TERRACOTTA;
                    case 2, 3, 4 -> Material.TERRACOTTA;
                    case 5 -> Material.YELLOW_TERRACOTTA;
                    case 6, 7 -> Material.RED_TERRACOTTA;
                    case 8 -> Material.WHITE_TERRACOTTA;
                    case 9, 10 -> Material.RED_SANDSTONE;
                    default -> Material.BROWN_TERRACOTTA;
                };
            }
            case ASHEN_CALDERA -> {
                return (y % 5 == 0) ? Material.BASALT : Material.BLACKSTONE;
            }
            case FROSTSPIRE_GLACIER -> {
                return (y > 76) ? Material.PACKED_ICE : Material.STONE;
            }
            case SALTFLAT_MIRAGE -> {
                return (y > 56) ? Material.SMOOTH_SANDSTONE : Material.STONE;
            }
            case OBSIDIAN_RIFT -> {
                double n = FastNoise.noise3D(s + 909, wx * 0.08, y * 0.08, wz * 0.08);
                if (n > 0.42) return Material.OBSIDIAN;
                if (n > 0.32) return Material.CRYING_OBSIDIAN;
                return Material.DEEPSLATE;
            }
            case EMERALD_KARST -> {
                return (y > 74 && y % 6 == 0) ? Material.CALCITE : Material.STONE;
            }
            default -> {
                return Material.STONE;
            }
        }
    }

    private void paintSurfaceColumn(int s, CustomBiome biome, int seaLevel, int wx, int wz,
                                    int lx, int lz, int topY, ChunkData chunk) {
        if (topY < chunk.getMinHeight() + 3 || topY >= chunk.getMaxHeight() - 2 || chunk.getType(lx, topY, lz) == Material.AIR) return;
        Material above = chunk.getType(lx, topY + 1, lz);
        boolean underwater = (above == Material.WATER || topY < seaLevel);

        if (underwater) {
            Material bed = switch (biome) {
                case WHISPERING_MIRE -> Material.MUD;
                case ASHEN_CALDERA -> Material.MAGMA_BLOCK;
                case SALTFLAT_MIRAGE -> Material.CALCITE;
                default -> (FastNoise.noise2D(s + 303, wx * 0.05, wz * 0.05) > 0.2 ? Material.CLAY : Material.SAND);
            };
            chunk.setBlock(lx, topY, lz, bed);
            return;
        }

        if (topY <= seaLevel + 1 && biome != CustomBiome.ASHEN_CALDERA
                && biome != CustomBiome.WHISPERING_MIRE && biome != CustomBiome.OBSIDIAN_RIFT) {
            chunk.setBlock(lx, topY, lz, biome == CustomBiome.FROSTSPIRE_GLACIER ? Material.SNOW_BLOCK : Material.SAND);
            chunk.setBlock(lx, topY - 1, lz, Material.SANDSTONE);
            return;
        }

        switch (biome) {
            case AETHER_SPIRES -> {
                chunk.setBlock(lx, topY, lz, topY > 115 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
                chunk.setBlock(lx, topY - 1, lz, Material.DIRT);
                chunk.setBlock(lx, topY - 2, lz, Material.COBBLESTONE);
            }
            case ASHEN_CALDERA -> {
                double n = FastNoise.noise2D(s + 412, wx * 0.09, wz * 0.09);
                Material top = n > 0.45 ? Material.MAGMA_BLOCK : (n < -0.15 ? Material.BLACKSTONE : Material.BASALT);
                chunk.setBlock(lx, topY, lz, top);
                chunk.setBlock(lx, topY - 1, lz, Material.BLACKSTONE);
            }
            case LUMINOUS_CRYSTALWOOD -> {
                double n = FastNoise.noise2D(s + 512, wx * 0.07, wz * 0.07);
                Material top = n > 0.35 ? Material.WARPED_NYLIUM : (n < -0.25 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
                chunk.setBlock(lx, topY, lz, top);
                chunk.setBlock(lx, topY - 1, lz, Material.DIRT);
            }
            case CRIMSON_CANYONLANDS -> {
                chunk.setBlock(lx, topY, lz, topY > 98 ? Material.TERRACOTTA : Material.RED_SAND);
                chunk.setBlock(lx, topY - 1, lz, Material.RED_SANDSTONE);
            }
            case SAKURA_HIGHLANDS -> {
                chunk.setBlock(lx, topY, lz, Material.GRASS_BLOCK);
                chunk.setBlock(lx, topY - 1, lz, Material.DIRT);
                chunk.setBlock(lx, topY - 2, lz, Material.DIRT);
            }
            case FROSTSPIRE_GLACIER -> {
                chunk.setBlock(lx, topY, lz, topY > 95 ? Material.BLUE_ICE : Material.SNOW_BLOCK);
                chunk.setBlock(lx, topY - 1, lz, Material.PACKED_ICE);
            }
            case SALTFLAT_MIRAGE -> {
                double edge = FastNoise.voronoiEdge(s + 612, wx * 0.09, wz * 0.09);
                chunk.setBlock(lx, topY, lz, edge < 0.08 ? Material.SMOOTH_QUARTZ : Material.CALCITE);
                chunk.setBlock(lx, topY - 1, lz, Material.CALCITE);
            }
            case WHISPERING_MIRE -> {
                double n = FastNoise.noise2D(s + 712, wx * 0.08, wz * 0.08);
                chunk.setBlock(lx, topY, lz, n > 0.15 ? Material.MOSS_BLOCK : Material.MUD);
                chunk.setBlock(lx, topY - 1, lz, Material.CLAY);
            }
            case EMERALD_KARST -> {
                chunk.setBlock(lx, topY, lz, Material.GRASS_BLOCK);
                chunk.setBlock(lx, topY - 1, lz, Material.MOSS_BLOCK);
                chunk.setBlock(lx, topY - 2, lz, Material.DIRT);
            }
            case OBSIDIAN_RIFT -> {
                double n = FastNoise.noise2D(s + 812, wx * 0.08, wz * 0.08);
                chunk.setBlock(lx, topY, lz, n > 0.28 ? Material.SCULK : (n < -0.2 ? Material.OBSIDIAN : Material.DEEPSLATE));
                chunk.setBlock(lx, topY - 1, lz, Material.DEEPSLATE);
            }
            default -> {
                chunk.setBlock(lx, topY, lz, Material.GRASS_BLOCK);
                chunk.setBlock(lx, topY - 1, lz, Material.DIRT);
            }
        }
    }

    private void generateFloatingIslandColumn(int s, CustomBiome biome, int wx, int wz,
                                              int lx, int lz, ChunkData chunk) {
        double mask = FastNoise.fbm2D(s + 9091, wx * 0.0085, wz * 0.0085, 2, 2.0, 0.5);
        if (mask < 0.36) return;

        double strength = FastNoise.smoothstep(0.36, 0.62, mask);
        int islandCenterY = 166 + (int) (FastNoise.noise2D(s + 9103, wx * 0.006, wz * 0.006) * 24.0);
        int topThickness = 2 + (int) (strength * 5.0);
        int tailDepth = 4 + (int) (strength * 20.0 * (0.6 + 0.4 * FastNoise.ridged2D(s + 9119, wx * 0.04, wz * 0.04, 2)));

        int topY = islandCenterY + topThickness;
        int bottomY = islandCenterY - tailDepth;

        Material islandTop = (biome == CustomBiome.FROSTSPIRE_GLACIER) ? Material.SNOW_BLOCK
                : (biome == CustomBiome.ASHEN_CALDERA ? Material.BASALT : Material.GRASS_BLOCK);
        Material islandCore = (biome == CustomBiome.LUMINOUS_CRYSTALWOOD) ? Material.AMETHYST_BLOCK
                : (biome == CustomBiome.CRIMSON_CANYONLANDS ? Material.TERRACOTTA : Material.STONE);

        for (int y = bottomY; y <= topY; y++) {
            if (y == topY) {
                chunk.setBlock(lx, y, lz, islandTop);
            } else if (y == topY - 1 && islandTop == Material.GRASS_BLOCK) {
                chunk.setBlock(lx, y, lz, Material.DIRT);
            } else if (y == bottomY && FastNoise.hashDouble(s, wx, wz) < 0.25) {
                chunk.setBlock(lx, y, lz, Material.GLOWSTONE);
            } else {
                chunk.setBlock(lx, y, lz, islandCore);
            }
        }
    }

    @Override
    public void generateBedrock(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunk) {
        int minY = worldInfo.getMinHeight();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                chunk.setBlock(x, minY, z, Material.BEDROCK);
                for (int y = minY + 1; y <= minY + 4; y++) {
                    if (random.nextInt(y - minY + 1) == 0) {
                        chunk.setBlock(x, y, z, Material.BEDROCK);
                    }
                }
            }
        }
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) {
        return biomeProvider;
    }

    @Override
    public List<BlockPopulator> getDefaultPopulators(World world) {
        return Collections.singletonList(new OverworldPopulator(plugin));
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        for (int radius = 0; radius <= 128; radius += 8) {
            for (int angle = 0; angle < 8; angle++) {
                int x = (int) (Math.cos(angle * Math.PI / 4.0) * radius);
                int z = (int) (Math.sin(angle * Math.PI / 4.0) * radius);
                int y = world.getHighestBlockYAt(x, z);
                Material mat = world.getBlockAt(x, y, z).getType();
                if (y >= plugin.getPluginConfig().getSeaLevel() && mat.isSolid()
                        && mat != Material.LAVA && mat != Material.MAGMA_BLOCK) {
                    return new Location(world, x + 0.5, y + 1.2, z + 0.5);
                }
            }
        }
        return new Location(world, 0.5, world.getHighestBlockYAt(0, 0) + 1.5, 0.5);
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return false; }
    @Override public boolean shouldGenerateDecorations() { return false; }
    @Override public boolean shouldGenerateMobs() { return plugin.getPluginConfig().isVanillaMobs(); }
    @Override public boolean shouldGenerateStructures() { return plugin.getPluginConfig().isVanillaStructures(); }
}
