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
        boolean arenaOverhaul = plugin.getPluginConfig().isEndDragonArenaOverhaul();

        for (int lx = 0; lx < 16; lx++) {
            int wx = (chunkX << 4) + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = (chunkZ << 4) + lz;

                double dist = Math.hypot(wx, wz);
                if (dist < 148.0) {
                    generateMainDragonArena(lx, lz, wx, wz, dist, arenaOverhaul, random, chunkData);
                } else if (dist >= 880.0) {
                    generateOuterEndIslands(lx, lz, wx, wz, random, chunkData);
                } else if (dist > 220.0 && dist < 820.0) {
                    double bridgeIsland = islandNoise.fbm2D(wx * 0.016, wz * 0.016, 3, 2.0, 0.5);
                    if (bridgeIsland > 0.36) {
                        int topY = (int) Math.round(58 + topNoise.noise2D(wx * 0.04, wz * 0.04) * 14.0);
                        int thick = (int) Math.round((bridgeIsland - 0.36) * 45.0) + 4;
                        for (int y = Math.max(20, topY - thick); y <= topY; y++) {
                            chunkData.setBlock(lx, y, lz, y == topY ? Material.OBSIDIAN : Material.END_STONE);
                        }
                    }
                }
            }
        }
    }

    private void generateMainDragonArena(int lx, int lz, int wx, int wz, double dist, boolean overhaul, Random random, ChunkData chunkData) {
        double edgeNoise = islandNoise.fbm2D(wx * 0.025, wz * 0.025, 3, 2.0, 0.5) * 14.0;
        double effectiveDist = dist + edgeNoise;
        if (effectiveDist > 136.0) return;

        int topY;
        int bottomY;
        if (!overhaul) {
            topY = 60;
            bottomY = Math.max(18, (int) (35 + effectiveDist * 0.18));
        } else if (effectiveDist < 66.0) {
            topY = 62;
            bottomY = 24 + (int) (Math.abs(topNoise.noise2D(wx * 0.03, wz * 0.03)) * 12.0);
        } else {
            double rimT = FastNoise.smoothstep(66.0, 118.0, effectiveDist);
            double crag = spireNoise.ridged2D(wx * 0.025, wz * 0.025, 3) * 20.0;
            topY = (int) Math.round(62 + rimT * 14.0 + crag * rimT);
            bottomY = (int) Math.round(28 + rimT * 26.0);
        }

        for (int y = Math.max(14, bottomY); y <= topY; y++) {
            Material mat = Material.END_STONE;
            if (overhaul && y == topY) {
                if (Math.abs(dist - 24.0) < 1.8 || Math.abs(dist - 54.0) < 2.2) {
                    mat = ((wx + wz) % 3 == 0) ? Material.CRYING_OBSIDIAN : Material.PURPUR_BLOCK;
                } else if (Math.abs(dist - 38.0) < 1.5) {
                    mat = Material.END_STONE_BRICKS;
                } else if (topY > 74) {
                    mat = (random.nextInt(4) == 0) ? Material.AMETHYST_BLOCK : Material.OBSIDIAN;
                }
            }
            chunkData.setBlock(lx, y, lz, mat);
        }
    }

    private void generateOuterEndIslands(int lx, int lz, int wx, int wz, Random random, ChunkData chunkData) {
        double field = islandNoise.fbm2D(wx * 0.0036, wz * 0.0036, 4, 2.08, 0.5);
        double sub = topNoise.fbm2D(wx * 0.011, wz * 0.011, 3, 2.03, 0.5);
        double density = field * 0.85 + sub * 0.35 - 0.10;
        if (density <= 0.0) return;

        double zone = biomeNoise.fbm2D(wx * 0.0018, wz * 0.0018, 3, 2.05, 0.5);
        double elevationShift = biomeNoise.fbm2D((wx + 4096) * 0.0022, (wz - 4096) * 0.0022, 3, 2.0, 0.5) * 32.0;
        double ridge = spireNoise.ridged2D(wx * 0.014, wz * 0.014, 3);

        int baseTop = (int) Math.round(64 + elevationShift + density * 24.0);
        if (zone > 0.25) {
            baseTop += (int) Math.round(ridge * 22.0 * density);
        } else if (zone < -0.25) {
            baseTop += (int) Math.round(ridge * 26.0 * density);
        }

        int topY = Math.max(38, Math.min(136, baseTop));
        int rootDepth = (int) Math.round(12 + density * 44.0 + ridge * 16.0);
        int bottomY = Math.max(12, topY - rootDepth);

        for (int y = bottomY; y <= topY; y++) {
            Material mat;
            if (zone > 0.25) {
                if (y == topY) {
                    mat = (ridge > 0.52) ? Material.AMETHYST_BLOCK : (random.nextInt(3) == 0 ? Material.CALCITE : Material.PURPLE_TERRACOTTA);
                } else if (y >= topY - 2) {
                    mat = Material.CALCITE;
                } else {
                    mat = Material.END_STONE;
                }
            } else if (zone < -0.25) {
                if (y == topY) {
                    mat = (random.nextInt(5) == 0) ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN;
                } else if (y >= topY - 3) {
                    mat = Material.BLACKSTONE;
                } else {
                    mat = Material.END_STONE;
                }
            } else if (zone >= 0.0) {
                if (y == topY) {
                    mat = (sub > 0.05) ? Material.WARPED_NYLIUM : Material.MOSS_BLOCK;
                } else {
                    mat = Material.END_STONE;
                }
            } else {
                if (y == topY) {
                    mat = ((wx + wz) % 4 == 0) ? Material.PURPUR_BLOCK : Material.END_STONE_BRICKS;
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
        return List.of(new EndPopulator());
    }
}
