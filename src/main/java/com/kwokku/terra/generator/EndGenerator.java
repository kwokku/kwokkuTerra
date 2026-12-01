package com.kwokku.terra.generator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.populator.EndPopulator;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

/**
 * The End phong cach BetterEnd:
 * - Dao chinh rong thoang cho tran dau Rong
 * - Quan dao ngoai chia 5 sinh canh ky ao kieu BetterEnd:
 *   1. Crystal Highlands (Calcite, Amethyst, Purple Terracotta)
 *   2. Chorus & Warped Sky-Forest (Warped Nylium, Moss, cay tan du phat sang)
 *   3. Amber & Gold Glades (Smooth Sandstone, Honeycomb, cay nam phat sang vang)
 *   4. Shadow Obsidian Wastes (Obsidian, Crying Obsidian, Blackstone)
 *   5. Ancient End Sanctuaries (End Stone Bricks, Purpur)
 */
public class EndGenerator extends ChunkGenerator {

    private final KwokkuTerraPlugin plugin;
    private FastNoise islandNoise;
    private FastNoise biomeNoise;
    private FastNoise topNoise;
    private FastNoise spireNoise;
    private long cachedSeed = Long.MIN_VALUE;

    public EndGenerator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    private synchronized void ensureNoise(long seed) {
        if (this.cachedSeed != seed || this.islandNoise == null) {
            this.islandNoise = new FastNoise(seed + 421L);
            this.biomeNoise = new FastNoise(seed + 911L);
            this.topNoise = new FastNoise(seed + 1877L);
            this.spireNoise = new FastNoise(seed + 3329L);
            this.cachedSeed = seed;
        }
    }

    @Override
    public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData chunkData) {
        ensureNoise(worldInfo.getSeed());
        boolean betterEnd = plugin.getPluginConfig().isBetterEndIslands();

        for (int lx = 0; lx < 16; lx++) {
            int wx = (chunkX << 4) + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = (chunkZ << 4) + lz;

                double dist = Math.hypot(wx, wz);
                if (dist < 145.0) {
                    generateMainIsland(lx, lz, wx, wz, dist, chunkData);
                } else if (dist >= 720.0) {
                    generateBetterEndOuterIslands(lx, lz, wx, wz, betterEnd, random, chunkData);
                } else if (dist > 190.0 && dist < 690.0) {
                    // Dao buoc nhay (Stepping-stone sky islands) noi tu dao chinh ra quan dao ngoai
                    double hop = islandNoise.fbm2D(wx * 0.014, wz * 0.014, 3, 2.0, 0.5);
                    if (hop > 0.31) {
                        int topY = (int) Math.round(64 + topNoise.fbm2D(wx * 0.022, wz * 0.022, 2, 2.0, 0.5) * 18.0);
                        int thick = (int) Math.round((hop - 0.31) * 44.0) + 6;
                        for (int y = Math.max(20, topY - thick); y <= topY; y++) {
                            Material m = (y == topY && betterEnd) ? Material.WARPED_NYLIUM : Material.END_STONE;
                            chunkData.setBlock(lx, y, lz, m);
                        }
                    }
                }
            }
        }
    }

    private void generateMainIsland(int lx, int lz, int wx, int wz, double dist, ChunkData chunkData) {
        double edgeWave = islandNoise.fbm2D(wx * 0.02, wz * 0.02, 3, 2.0, 0.5) * 12.0;
        double effDist = dist + edgeWave;
        if (effDist > 128.0) return;

        double rimRise = FastNoise.smoothstep(80.0, 125.0, effDist) * 6.0;
        double wave = topNoise.fbm2D(wx * 0.018, wz * 0.018, 2, 2.0, 0.5) * 2.0;
        int topY = (int) Math.round(62 + rimRise + wave);
        int bottomY = Math.max(18, (int) (32 + effDist * 0.14));

        for (int y = bottomY; y <= topY; y++) {
            chunkData.setBlock(lx, y, lz, Material.END_STONE);
        }
    }

    private void generateBetterEndOuterIslands(int lx, int lz, int wx, int wz, boolean betterEnd, Random random, ChunkData chunkData) {
        double field = islandNoise.fbm2D(wx * 0.0036, wz * 0.0036, 4, 2.08, 0.5);
        double sub = topNoise.fbm2D(wx * 0.011, wz * 0.011, 3, 2.03, 0.5);
        double density = field * 0.86 + sub * 0.36 - 0.09;
        if (density <= 0.0) return;

        if (!betterEnd) {
            int topY = (int) Math.round(62 + density * 24.0);
            int bottomY = Math.max(18, topY - (int) Math.round(14 + density * 36.0));
            for (int y = bottomY; y <= topY; y++) {
                chunkData.setBlock(lx, y, lz, Material.END_STONE);
            }
            return;
        }

        double zone = biomeNoise.fbm2D(wx * 0.0017, wz * 0.0017, 3, 2.05, 0.5);
        double humidity = biomeNoise.fbm2D((wx - 7000) * 0.0019, (wz + 7000) * 0.0019, 3, 2.04, 0.5);
        double elevationShift = biomeNoise.fbm2D((wx + 4096) * 0.0022, (wz - 4096) * 0.0022, 3, 2.0, 0.5) * 34.0;
        double ridge = spireNoise.ridged2D(wx * 0.014, wz * 0.014, 3);

        int baseTop = (int) Math.round(66 + elevationShift + density * 24.0);
        if (zone > 0.24 || zone < -0.24) {
            baseTop += (int) Math.round(ridge * 20.0 * density);
        }

        int topY = Math.max(38, Math.min(138, baseTop));
        int rootDepth = (int) Math.round(14 + density * 46.0 + ridge * 16.0);
        int bottomY = Math.max(10, topY - rootDepth);

        for (int y = bottomY; y <= topY; y++) {
            Material mat;
            if (zone > 0.24) {
                // Biome 1: Crystal Highlands (Calcite, Amethyst, Purple Terracotta)
                if (y == topY) {
                    mat = (ridge > 0.50) ? Material.AMETHYST_BLOCK : (random.nextInt(3) == 0 ? Material.CALCITE : Material.PURPLE_TERRACOTTA);
                } else if (y >= topY - 2) {
                    mat = Material.CALCITE;
                } else {
                    mat = Material.END_STONE;
                }
            } else if (zone < -0.24) {
                // Biome 2: Shadow Obsidian Wastes
                if (y == topY) {
                    mat = (random.nextInt(5) == 0) ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN;
                } else if (y >= topY - 2) {
                    mat = Material.BLACKSTONE;
                } else {
                    mat = Material.END_STONE;
                }
            } else if (humidity > 0.14) {
                // Biome 3: Amber & Gold Glades
                if (y == topY) {
                    mat = (sub > 0.08) ? Material.YELLOW_TERRACOTTA : Material.SMOOTH_SANDSTONE;
                } else if (y >= topY - 2) {
                    mat = Material.SANDSTONE;
                } else {
                    mat = Material.END_STONE;
                }
            } else if (zone >= -0.05) {
                // Biome 4: Chorus & Warped Sky-Forest (BetterEnd vibe)
                if (y == topY) {
                    mat = (sub > 0.08) ? Material.MOSS_BLOCK : Material.WARPED_NYLIUM;
                } else {
                    mat = Material.END_STONE;
                }
            } else {
                // Biome 5: Ancient End Sanctuary Isles
                if (y == topY) {
                    mat = ((wx + wz) % 5 == 0) ? Material.PURPUR_BLOCK : Material.END_STONE_BRICKS;
                } else {
                    mat = Material.END_STONE;
                }
            }
            chunkData.setBlock(lx, y, lz, mat);
        }
    }

    @Override
    public boolean shouldGenerateNoise() {
        return false;
    }

    @Override
    public boolean shouldGenerateSurface() {
        return false;
    }

    @Override
    public boolean shouldGenerateCaves() {
        return false;
    }

    @Override
    public boolean shouldGenerateDecorations() {
        return true;
    }

    @Override
    public boolean shouldGenerateMobs() {
        return true;
    }

    @Override
    public boolean shouldGenerateStructures() {
        return true;
    }

    @Override
    public List<BlockPopulator> getDefaultPopulators(org.bukkit.World world) {
        return List.of(new EndPopulator(plugin));
    }
}
