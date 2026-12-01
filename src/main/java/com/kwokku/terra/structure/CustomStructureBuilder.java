package com.kwokku.terra.structure;

import com.kwokku.terra.noise.FastNoise;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.EndPortalFrame;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.entity.EntityType;
import org.bukkit.generator.LimitedRegion;

import java.util.Random;

public final class CustomStructureBuilder {

    private CustomStructureBuilder() {}

    private static void put(LimitedRegion r, int x, int y, int z, Material m) {
        if (r.isInRegion(x, y, z)) {
            r.setType(x, y, z, m);
        }
    }

    private static void putHangingLantern(LimitedRegion r, int x, int y, int z, Material lanternMat) {
        if (!r.isInRegion(x, y, z)) return;
        try {
            BlockData bd = Bukkit.createBlockData(lanternMat);
            if (bd instanceof Lantern l) {
                l.setHanging(true);
            }
            r.setBlockData(x, y, z, bd);
        } catch (Throwable e) {
            r.setType(x, y, z, lanternMat);
        }
    }

    public static void buildWatchtower(LimitedRegion r, int cx, int baseY, int cz, Random rand) {
        Material bricks = CompatUtils.tuffBricks();
        Material accent = CompatUtils.chiseledTuff();
        int height = 16 + rand.nextInt(8);
        int radius = 4;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius + 1) {
                    for (int dy = -6; dy <= 0; dy++) {
                        put(r, cx + dx, baseY + dy, cz + dz, Material.COBBLESTONE);
                    }
                }
            }
        }

        for (int y = 1; y <= height; y++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 <= radius * radius + 1 && d2 >= (radius - 1) * (radius - 1)) {
                        if (y <= 3 && Math.abs(dx) <= 1 && dz == radius) {
                            put(r, cx + dx, baseY + y, cz + dz, Material.AIR);
                            continue;
                        }
                        if (y % 5 == 3 && (dx == 0 || dz == 0)) {
                            put(r, cx + dx, baseY + y, cz + dz, Material.IRON_BARS);
                            continue;
                        }
                        int roll = rand.nextInt(10);
                        Material wall = (y == height) ? accent
                                : (roll == 0 ? Material.MOSSY_STONE_BRICKS
                                : (roll == 1 ? Material.CRACKED_STONE_BRICKS : bricks));
                        put(r, cx + dx, baseY + y, cz + dz, wall);
                    } else if (d2 < (radius - 1) * (radius - 1)) {
                        if (y % 5 == 0 && !(dx == 0 && dz == 0)) {
                            put(r, cx + dx, baseY + y, cz + dz, Material.DARK_OAK_PLANKS);
                        } else {
                            put(r, cx + dx, baseY + y, cz + dz, Material.AIR);
                        }
                    }
                }
            }
            put(r, cx, baseY + y, cz, Material.OAK_LOG);
        }

        for (int dx = -radius - 1; dx <= radius + 1; dx++) {
            for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 <= (radius + 1) * (radius + 1) && d2 >= radius * radius) {
                    put(r, cx + dx, baseY + height, cz + dz, accent);
                    if ((dx + dz) % 2 == 0) {
                        put(r, cx + dx, baseY + height + 1, cz + dz, Material.STONE_BRICK_WALL);
                    }
                }
            }
        }
        put(r, cx, baseY + height + 1, cz, Material.CAMPFIRE);
        LootHelper.placeChest(r, cx + 1, baseY + height - 4, cz + 1, rand, LootHelper.Tier.SURFACE_RUIN);
        LootHelper.placeChest(r, cx - 1, baseY + 1, cz - 1, rand, LootHelper.Tier.SURFACE_RUIN);
    }

    public static void buildRelicShrine(LimitedRegion r, int cx, int baseY, int cz, Random rand) {
        Material stone = CompatUtils.tuffBricks();
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 7) {
                    for (int dy = -4; dy <= 0; dy++) {
                        put(r, cx + dx, baseY + dy, cz + dz,
                                dy == 0 ? ((dx + dz) % 2 == 0 ? stone : Material.POLISHED_ANDESITE) : Material.STONE_BRICKS);
                    }
                    for (int dy = 1; dy <= 7; dy++) {
                        put(r, cx + dx, baseY + dy, cz + dz, Material.AIR);
                    }
                }
            }
        }

        int[][] corners = {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        for (int[] c : corners) {
            for (int y = 1; y <= 6; y++) {
                put(r, cx + c[0], baseY + y, cz + c[1], y == 1 || y == 6 ? Material.CHISELED_STONE_BRICKS : Material.QUARTZ_PILLAR);
            }
            put(r, cx + c[0], baseY + 7, cz + c[1], Material.LANTERN);
        }

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz <= 11) {
                    put(r, cx + dx, baseY + 7, cz + dz, stone);
                }
                if (dx * dx + dz * dz <= 4) {
                    put(r, cx + dx, baseY + 8, cz + dz, Material.AMETHYST_BLOCK);
                }
            }
        }
        put(r, cx, baseY + 9, cz, Material.SEA_LANTERN);
        put(r, cx, baseY + 1, cz, Material.CHISELED_DEEPSLATE);
        put(r, cx, baseY + 2, cz, Material.AMETHYST_CLUSTER);
        putHangingLantern(r, cx, baseY + 6, cz, Material.SOUL_LANTERN);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -4; dy <= -2; dy++) {
                    put(r, cx + dx, baseY + dy, cz + dz, Material.AIR);
                }
                put(r, cx + dx, baseY - 5, cz + dz, Material.DEEPSLATE_BRICKS);
            }
        }
        LootHelper.placeChest(r, cx, baseY - 4, cz, rand, LootHelper.Tier.SURFACE_RUIN);
    }

    public static void buildFloatingMonolith(LimitedRegion r, int cx, int skyY, int cz, Random rand) {
        for (int dy = -6; dy <= 0; dy++) {
            int rad = Math.max(1, (dy + 7) / 2);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx * dx + dz * dz <= rad * rad + 1) {
                        put(r, cx + dx, skyY + dy, cz + dz,
                                dy == 0 ? Material.QUARTZ_BLOCK : (dy < -4 ? Material.AMETHYST_BLOCK : Material.DEEPSLATE_TILES));
                    }
                }
            }
        }
        int[][] fins = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}};
        for (int[] f : fins) {
            for (int y = 1; y <= 6; y++) {
                put(r, cx + f[0], skyY + y, cz + f[1], y == 6 ? Material.SEA_LANTERN : Material.QUARTZ_PILLAR);
            }
        }
        put(r, cx, skyY + 3, cz, Material.AMETHYST_BLOCK);
        put(r, cx, skyY + 4, cz, Material.SEA_LANTERN);
        put(r, cx, skyY + 5, cz, Material.AMETHYST_BLOCK);
        LootHelper.placeChest(r, cx + 1, skyY + 1, cz, rand, LootHelper.Tier.SKY_MONOLITH);

        put(r, cx, skyY, cz + 2, Material.WATER);
    }

    public static void buildDwarfVault(LimitedRegion r, int cx, int y, int cz, Random rand) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int dy = 0; dy <= 6; dy++) {
                    boolean border = (Math.abs(dx) == 5 || Math.abs(dz) == 5 || dy == 0 || dy == 6);
                    if (border) {
                        Material m = (dy == 0) ? Material.POLISHED_DEEPSLATE
                                : ((dx + dz) % 3 == 0 ? Material.CHISELED_DEEPSLATE : Material.DEEPSLATE_BRICKS);
                        put(r, cx + dx, y + dy, cz + dz, m);
                    } else {
                        put(r, cx + dx, y + dy, cz + dz, Material.AIR);
                    }
                }
            }
        }
        for (int dy = 1; dy <= 3; dy++) {
            put(r, cx, y + dy, cz + 5, Material.AIR);
            put(r, cx + 1, y + dy, cz + 5, Material.AIR);
            put(r, cx - 1, y + dy, cz + 5, Material.AIR);
        }
        int[][] p = {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
        for (int[] c : p) {
            for (int dy = 1; dy <= 5; dy++) {
                put(r, cx + c[0], y + dy, cz + c[1], dy == 3 ? Material.GILDED_BLACKSTONE : Material.DEEPSLATE_TILES);
            }
            putHangingLantern(r, cx + c[0] / 2, y + 5, cz + c[1] / 2, Material.SOUL_LANTERN);
        }
        LootHelper.placeSpawner(r, cx, y + 1, cz, rand.nextBoolean() ? EntityType.SKELETON : EntityType.ZOMBIE);
        LootHelper.placeChest(r, cx - 3, y + 1, cz, rand, LootHelper.Tier.DEEP_VAULT);
        LootHelper.placeChest(r, cx + 3, y + 1, cz, rand, LootHelper.Tier.DEEP_VAULT);
    }

    public static void buildEndRiftSanctum(LimitedRegion r, int cx, int y, int cz, Random rand) {
        int rad = 7;
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > rad * rad + 2) continue;
                for (int dy = -2; dy <= 9; dy++) {
                    boolean shell = (d2 >= (rad - 1) * (rad - 1) || dy == -2 || dy == 9);
                    if (shell) {
                        Material m = (dy == -2 || dy == 9) ? Material.OBSIDIAN
                                : ((dx + dz + dy) % 3 == 0 ? Material.CRYING_OBSIDIAN : Material.DEEPSLATE_BRICKS);
                        put(r, cx + dx, y + dy, cz + dz, m);
                    } else if (dy == 0) {
                        put(r, cx + dx, y, cz + dz,
                                (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) ? Material.PURPUR_BLOCK : Material.POLISHED_DEEPSLATE);
                    } else if (dy > 0) {
                        put(r, cx + dx, y + dy, cz + dz, Material.AIR);
                    } else {
                        put(r, cx + dx, y + dy, cz + dz, Material.DEEPSLATE);
                    }
                }
            }
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                put(r, cx + dx, y, cz + dz, Material.LAVA);
                put(r, cx + dx, y - 1, cz + dz, Material.OBSIDIAN);
            }
        }

        for (int i = -1; i <= 1; i++) {
            placePortalFrame(r, cx + i, y + 1, cz - 2, BlockFace.SOUTH, rand.nextInt(10) == 0);
            placePortalFrame(r, cx + i, y + 1, cz + 2, BlockFace.NORTH, rand.nextInt(10) == 0);
            placePortalFrame(r, cx - 2, y + 1, cz + i, BlockFace.EAST, rand.nextInt(10) == 0);
            placePortalFrame(r, cx + 2, y + 1, cz + i, BlockFace.WEST, rand.nextInt(10) == 0);
        }

        int[][] corners = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] c : corners) {
            for (int dy = 1; dy <= 8; dy++) {
                put(r, cx + c[0], y + dy, cz + c[1], dy == 5 ? Material.SEA_LANTERN : Material.QUARTZ_PILLAR);
            }
        }
        LootHelper.placeChest(r, cx, y + 1, cz - 5, rand, LootHelper.Tier.END_SANCTUM);
        LootHelper.placeChest(r, cx, y + 1, cz + 5, rand, LootHelper.Tier.END_SANCTUM);
    }

    private static void placePortalFrame(LimitedRegion r, int x, int y, int z, BlockFace facing, boolean hasEye) {
        if (!r.isInRegion(x, y, z)) return;
        try {
            BlockData bd = Bukkit.createBlockData(Material.END_PORTAL_FRAME);
            if (bd instanceof EndPortalFrame frame) {
                frame.setFacing(facing);
                frame.setEye(hasEye);
            }
            r.setBlockData(x, y, z, bd);
        } catch (Throwable e) {
            r.setType(x, y, z, Material.END_PORTAL_FRAME);
        }
    }

    public static void buildNetherCitadel(LimitedRegion r, int cx, int baseY, int cz, Random rand) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int dy = -6; dy <= 0; dy++) {
                    put(r, cx + dx, baseY + dy, cz + dz,
                            dy == 0 ? Material.POLISHED_BLACKSTONE_BRICKS : Material.BLACKSTONE);
                }
                for (int dy = 1; dy <= 10; dy++) {
                    boolean wall = (Math.abs(dx) == 5 || Math.abs(dz) == 5);
                    if (wall && (dy <= 2 || Math.abs(dx) >= 4 && Math.abs(dz) >= 4 || dy == 9)) {
                        put(r, cx + dx, baseY + dy, cz + dz,
                                (dx + dz) % 2 == 0 ? Material.NETHER_BRICKS : Material.POLISHED_BLACKSTONE_BRICKS);
                    } else if (dy == 10 && wall) {
                        put(r, cx + dx, baseY + dy, cz + dz, Material.GILDED_BLACKSTONE);
                    } else {
                        put(r, cx + dx, baseY + dy, cz + dz, Material.AIR);
                    }
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            put(r, cx + dx, baseY, cz - 3, Material.SOUL_SAND);
            put(r, cx + dx, baseY + 1, cz - 3, Material.NETHER_WART);
        }
        LootHelper.placeSpawner(r, cx, baseY + 1, cz, EntityType.BLAZE);
        LootHelper.placeChest(r, cx + 3, baseY + 1, cz + 3, rand, LootHelper.Tier.NETHER_CITADEL);
        LootHelper.placeChest(r, cx - 3, baseY + 1, cz + 3, rand, LootHelper.Tier.NETHER_CITADEL);
    }

    public static void buildAstralObservatory(LimitedRegion r, int cx, int baseY, int cz, Random rand) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (dx * dx + dz * dz <= 28) {
                    put(r, cx + dx, baseY, cz + dz,
                            (dx + dz) % 2 == 0 ? Material.PURPUR_BLOCK : Material.END_STONE_BRICKS);
                    for (int dy = 1; dy <= 8; dy++) {
                        put(r, cx + dx, baseY + dy, cz + dz, Material.AIR);
                    }
                }
            }
        }
        int[][] pillars = {{-4, 0}, {4, 0}, {0, -4}, {0, 4}};
        for (int[] p : pillars) {
            for (int dy = 1; dy <= 7; dy++) {
                put(r, cx + p[0], baseY + dy, cz + p[1], Material.PURPUR_PILLAR);
            }
            put(r, cx + p[0], baseY + 8, cz + p[1], Material.END_ROD);
        }
        put(r, cx, baseY + 5, cz, Material.SEA_LANTERN);
        put(r, cx + 1, baseY + 5, cz, Material.AMETHYST_BLOCK);
        put(r, cx - 1, baseY + 5, cz, Material.AMETHYST_BLOCK);
        put(r, cx, baseY + 5, cz + 1, Material.AMETHYST_BLOCK);
        put(r, cx, baseY + 5, cz - 1, Material.AMETHYST_BLOCK);
        put(r, cx, baseY + 6, cz, Material.END_ROD);

        LootHelper.placeChest(r, cx, baseY + 1, cz, rand, LootHelper.Tier.ASTRAL_OBSERVATORY);
        LootHelper.placeChest(r, cx + 2, baseY + 1, cz, rand, LootHelper.Tier.ASTRAL_OBSERVATORY);
    }

    public static boolean isSanctumChunk(long seed, int chunkX, int chunkZ) {
        int regionX = Math.floorDiv(chunkX, 100);
        int regionZ = Math.floorDiv(chunkZ, 100);
        if (Math.abs(chunkX) < 75 && Math.abs(chunkZ) < 75) return false;
        int s = (int) (seed ^ (seed >>> 32)) + 55109;
        int h = FastNoise.hash2(s, regionX, regionZ);
        int targetX = regionX * 100 + Math.floorMod(h, 80) + 10;
        int targetZ = regionZ * 100 + Math.floorMod(h >>> 12, 80) + 10;
        return chunkX == targetX && chunkZ == targetZ;
    }

    public static int[] findNearestSanctum(long seed, int playerX, int playerZ) {
        int pChunkX = playerX >> 4;
        int pChunkZ = playerZ >> 4;
        int pRegX = Math.floorDiv(pChunkX, 100);
        int pRegZ = Math.floorDiv(pChunkZ, 100);
        int s = (int) (seed ^ (seed >>> 32)) + 55109;

        int bestX = 0, bestZ = 0;
        double bestDist = Double.MAX_VALUE;

        for (int rx = pRegX - 2; rx <= pRegX + 2; rx++) {
            for (int rz = pRegZ - 2; rz <= pRegZ + 2; rz++) {
                int h = FastNoise.hash2(s, rx, rz);
                int cx = rx * 100 + Math.floorMod(h, 80) + 10;
                int cz = rz * 100 + Math.floorMod(h >>> 12, 80) + 10;
                if (Math.abs(cx) < 75 && Math.abs(cz) < 75) continue;
                int wx = (cx << 4) + 8;
                int wz = (cz << 4) + 8;
                double d = Math.hypot(wx - playerX, wz - playerZ);
                if (d < bestDist) {
                    bestDist = d;
                    bestX = wx;
                    bestZ = wz;
                }
            }
        }
        return new int[]{bestX, bestZ, (int) bestDist};
    }
}
