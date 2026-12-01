package com.kwokku.terra.generator;

import com.kwokku.terra.noise.FastNoise;
import org.bukkit.Material;
import org.bukkit.generator.ChunkGenerator;

public final class RealisticCaveCarver {

    private RealisticCaveCarver() {}

    public static void carveChunk(long seed, int chunkX, int chunkZ, int minY, int maxY,
                                  int[][] surfaceHeights, ChunkGenerator.ChunkData chunk) {
        int s = (int) (seed ^ (seed >>> 32));
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int aquiferLevel = -24;
        int lavaLevel = minY + 9;

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                int surfY = surfaceHeights[lx][lz];
                int topCarveY = Math.min(maxY - 4, surfY - 2);

                double sinkhole = FastNoise.voronoiF1(s + 7717, wx * 0.0085, wz * 0.0085);
                boolean openSinkhole = sinkhole < 0.13 && surfY > 68;
                if (openSinkhole) {
                    topCarveY = Math.min(maxY - 2, surfY + 2);
                }

                double pillarMask = FastNoise.voronoiF1(s + 8821, wx * 0.055, wz * 0.055);
                boolean isPillar = pillarMask < 0.19;

                for (int y = minY + 5; y <= topCarveY; y++) {
                    Material current = chunk.getType(lx, y, lz);
                    if (current == Material.AIR || current == Material.WATER || current == Material.LAVA) {
                        continue;
                    }

                    boolean carve = false;

                    double n1 = FastNoise.noise3D(s + 3001, wx * 0.022, y * 0.036, wz * 0.022);
                    double n2 = FastNoise.noise3D(s + 3019, wx * 0.022 + 12.5, y * 0.036 - 4.2, wz * 0.022 + 8.1);
                    double tunnelVal = n1 * n1 + n2 * n2;
                    double tunnelThreshold = (y < 20) ? 0.024 : 0.017;
                    if (tunnelVal < tunnelThreshold) {
                        carve = true;
                    }

                    if (!carve && !isPillar && y >= minY + 8 && y <= 28) {
                        double chamber = FastNoise.fbm3D(s + 4127, wx * 0.0135, y * 0.024, wz * 0.0135, 2);
                        double verticalFade = 1.0 - Math.abs((y + 12.0) / 42.0);
                        if (chamber > (0.47 - verticalFade * 0.16)) {
                            carve = true;
                        }
                    }

                    if (!carve && openSinkhole && y >= 10) {
                        double warp = FastNoise.noise3D(s + 5107, wx * 0.05, y * 0.04, wz * 0.05) * 0.04;
                        if (sinkhole + warp < 0.11) {
                            carve = true;
                        }
                    }

                    if (carve) {
                        if (y >= surfY - 3 && surfY <= 63) {
                            continue;
                        }
                        if (y <= lavaLevel) {
                            chunk.setBlock(lx, y, lz, Material.LAVA);
                        } else if (y <= aquiferLevel && FastNoise.noise2D(s + 6101, wx * 0.012, wz * 0.012) > 0.15) {
                            chunk.setBlock(lx, y, lz, Material.WATER);
                        } else {
                            chunk.setBlock(lx, y, lz, Material.AIR);
                        }
                    }
                }

                double caveStyle = FastNoise.noise2D(s + 9199, wx * 0.014, wz * 0.014);
                for (int y = minY + 6; y < Math.min(surfY - 5, 45); y++) {
                    if (chunk.getType(lx, y, lz) != Material.AIR) continue;
                    Material below = chunk.getType(lx, y - 1, lz);
                    Material above = chunk.getType(lx, y + 1, lz);

                    if (below.isSolid() && below != Material.BEDROCK) {
                        if (caveStyle > 0.25 && y > -15) {
                            chunk.setBlock(lx, y - 1, lz,
                                    FastNoise.hashDouble(s + y, wx, wz) < 0.2 ? Material.CLAY : Material.MOSS_BLOCK);
                        } else if (caveStyle < -0.25 && y < 0) {
                            double h = FastNoise.hashDouble(s + 77 + y, wx, wz);
                            if (h < 0.18) {
                                chunk.setBlock(lx, y - 1, lz, Material.AMETHYST_BLOCK);
                            } else if (h < 0.24) {
                                chunk.setBlock(lx, y - 1, lz, Material.SCULK);
                            }
                        } else if (y < -25 && FastNoise.hashDouble(s + 33 + y, wx, wz) < 0.08) {
                            chunk.setBlock(lx, y - 1, lz, Material.MAGMA_BLOCK);
                        }
                    }

                    if (above.isSolid() && above != Material.BEDROCK) {
                        double ch = FastNoise.hashDouble(s + 505 + y, wx, wz);
                        if (caveStyle > 0.25 && y > -10 && ch < 0.14) {
                            chunk.setBlock(lx, y + 1, lz, Material.MOSS_BLOCK);
                            if (ch < 0.045) {
                                chunk.setBlock(lx, y, lz, Material.CAVE_VINES);
                            }
                        } else if (caveStyle < -0.25 && y < 5 && ch < 0.08) {
                            chunk.setBlock(lx, y + 1, lz, Material.AMETHYST_BLOCK);
                        } else if (ch < 0.015) {
                            chunk.setBlock(lx, y, lz, Material.GLOW_LICHEN);
                        }
                    }
                }
            }
        }
    }

    public static Material pickSubsurfaceBlock(int seed, int wx, int y, int wz, Material defaultStone) {
        boolean deep = (y < 0);
        int h = FastNoise.hash3(seed + 1337, wx, y, wz);
        int roll = (h & 0xFFFF);

        if (roll < 900) {
            double vein = FastNoise.noise3D(seed + 8081, wx * 0.16, y * 0.16, wz * 0.16);
            if (vein > 0.48) {
                if (y <= -16 && roll < 135) {
                    return Material.DEEPSLATE_DIAMOND_ORE;
                }
                if (y <= 16 && roll < 260) {
                    return deep ? Material.DEEPSLATE_REDSTONE_ORE : Material.REDSTONE_ORE;
                }
                if (y <= 32 && roll < 380) {
                    return deep ? Material.DEEPSLATE_GOLD_ORE : Material.GOLD_ORE;
                }
                if (y <= 24 && y >= -32 && roll < 460) {
                    return deep ? Material.DEEPSLATE_LAPIS_ORE : Material.LAPIS_ORE;
                }
                if (y >= 12 && y <= 140 && roll < 540) {
                    return deep ? Material.DEEPSLATE_EMERALD_ORE : Material.EMERALD_ORE;
                }
                if (y <= 72 && roll < 720) {
                    return deep ? Material.DEEPSLATE_IRON_ORE : Material.IRON_ORE;
                }
                if (y >= 0 && y <= 96 && roll < 820) {
                    return Material.COPPER_ORE;
                }
                if (y >= 4 && y <= 135) {
                    return Material.COAL_ORE;
                }
            }
        }
        return defaultStone;
    }
}
