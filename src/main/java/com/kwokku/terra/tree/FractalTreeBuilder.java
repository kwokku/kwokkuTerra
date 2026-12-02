package com.kwokku.terra.tree;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.generator.LimitedRegion;

import java.util.Random;

public final class FractalTreeBuilder {

    @FunctionalInterface
    private interface BlockSetter {
        void set(int x, int y, int z, Material mat, boolean onlyIfAirOrSnow);
    }

    private FractalTreeBuilder() {
    }

    private static BlockSetter fromRegion(LimitedRegion region) {
        return (x, y, z, mat, onlyIfAirOrSnow) -> {
            if (!region.isInRegion(x, y, z)) return;
            if (!onlyIfAirOrSnow) {
                region.setType(x, y, z, mat);
                return;
            }
            Material cur = region.getType(x, y, z);
            if (cur.isAir() || cur == Material.SNOW) {
                region.setType(x, y, z, mat);
            }
        };
    }

    private static BlockSetter fromWorld(World world) {
        return (x, y, z, mat, onlyIfAirOrSnow) -> {
            if (y < world.getMinHeight() + 2 || y >= world.getMaxHeight() - 2) return;
            Block b = world.getBlockAt(x, y, z);
            if (!onlyIfAirOrSnow) {
                b.setType(mat, false);
                return;
            }
            Material cur = b.getType();
            if (cur.isAir() || cur == Material.SNOW) {
                b.setType(mat, false);
            }
        };
    }

    public static void buildAncientOak(LimitedRegion region, int x, int y, int z, Random random) {
        buildAncientOak(fromRegion(region), x, y, z, random);
    }

    public static void buildAncientOak(World world, int x, int y, int z, Random random) {
        buildAncientOak(fromWorld(world), x, y, z, random);
    }

    private static void buildAncientOak(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 7 + random.nextInt(5);
        placeRoots(setter, x, y, z, Material.OAK_LOG, random);

        double leanX = (random.nextDouble() - 0.5) * 0.45;
        double leanZ = (random.nextDouble() - 0.5) * 0.45;
        int topX = x, topZ = z;

        for (int dy = 0; dy < height; dy++) {
            topX = (int) Math.round(x + leanX * dy);
            topZ = (int) Math.round(z + leanZ * dy);
            setter.set(topX, y + dy, topZ, Material.OAK_LOG, false);
            if (height >= 9 && dy < height - 2) {
                setter.set(topX + 1, y + dy, topZ, Material.OAK_LOG, false);
            }
        }

        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}};
        for (int i = 0; i < 4; i++) {
            int[] d = dirs[(i + random.nextInt(dirs.length)) % dirs.length];
            int bLen = 3 + random.nextInt(3);
            int bx = topX, by = y + height - 2, bz = topZ;
            for (int step = 1; step <= bLen; step++) {
                bx += d[0];
                bz += d[1];
                if (step % 2 == 0) by++;
                setter.set(bx, by, bz, Material.OAK_LOG, false);
            }
            placeCanopyBlob(setter, bx, by + 1, bz, 3, 2, Material.OAK_LEAVES, Material.AZALEA_LEAVES, true, random);
        }
        placeCanopyBlob(setter, topX, y + height + 1, topZ, 4, 2, Material.OAK_LEAVES, Material.FLOWERING_AZALEA_LEAVES, true, random);
    }

    public static void buildGiantSpruce(LimitedRegion region, int x, int y, int z, Random random) {
        buildGiantSpruce(fromRegion(region), x, y, z, random);
    }

    public static void buildGiantSpruce(World world, int x, int y, int z, Random random) {
        buildGiantSpruce(fromWorld(world), x, y, z, random);
    }

    private static void buildGiantSpruce(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 13 + random.nextInt(7);
        placeRoots(setter, x, y, z, Material.SPRUCE_LOG, random);

        for (int dy = 0; dy < height; dy++) {
            setter.set(x, y + dy, z, Material.SPRUCE_LOG, false);
        }

        int startLeaf = Math.max(3, height / 3);
        for (int dy = startLeaf; dy <= height + 1; dy++) {
            double progress = (double) (dy - startLeaf) / Math.max(1, (height + 1 - startLeaf));
            int radius = (int) Math.round((1.0 - progress) * 4.2);
            if ((dy - startLeaf) % 2 == 1 && radius > 1) radius--;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dz == 0 && dy < height) continue;
                    if (dx * dx + dz * dz <= radius * radius + 1) {
                        setter.set(x + dx, y + dy, z + dz, Material.SPRUCE_LEAVES, true);
                    }
                }
            }
        }
        setter.set(x, y + height + 2, z, Material.SPRUCE_LEAVES, true);
    }

    public static void buildChristmasSpruce(LimitedRegion region, int x, int y, int z, Random random) {
        buildChristmasSpruce(fromRegion(region), x, y, z, random);
    }

    public static void buildChristmasSpruce(World world, int x, int y, int z, Random random) {
        buildChristmasSpruce(fromWorld(world), x, y, z, random);
    }

    private static void buildChristmasSpruce(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 11 + random.nextInt(5);
        placeRoots(setter, x, y, z, Material.SPRUCE_LOG, random);

        for (int dy = 0; dy < height; dy++) {
            setter.set(x, y + dy, z, Material.SPRUCE_LOG, false);
        }

        int startLeaf = 3;
        for (int dy = startLeaf; dy <= height; dy++) {
            double progress = (double) (dy - startLeaf) / Math.max(1, (height - startLeaf));
            int radius = (int) Math.round((1.0 - progress) * 4.4);
            if ((dy - startLeaf) % 2 == 1 && radius > 1) radius--;

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dz == 0 && dy < height) continue;
                    int d2 = dx * dx + dz * dz;
                    if (d2 <= radius * radius + 1) {
                        boolean outerRing = radius >= 2 && d2 >= (radius - 1) * (radius - 1);
                        Material block = Material.SPRUCE_LEAVES;

                        if (outerRing && random.nextInt(8) == 0) {
                            block = switch (random.nextInt(4)) {
                                case 0 -> Material.RED_CONCRETE;
                                case 1 -> Material.GOLD_BLOCK;
                                case 2 -> Material.YELLOW_CONCRETE;
                                default -> Material.OCHRE_FROGLIGHT;
                            };
                        }
                        setter.set(x + dx, y + dy, z + dz, block, true);

                        if (block == Material.SPRUCE_LEAVES && outerRing && random.nextInt(3) == 0) {
                            setter.set(x + dx, y + dy + 1, z + dz, Material.SNOW, true);
                        }
                    }
                }
            }

            if (dy == startLeaf && radius >= 3) {
                int[][] hangers = {{radius - 1, 0}, {-(radius - 1), 0}, {0, radius - 1}, {0, -(radius - 1)}};
                for (int[] h : hangers) {
                    if (random.nextBoolean()) {
                        setter.set(x + h[0], y + dy - 1, z + h[1], Material.LANTERN, true);
                    }
                }
            }
        }

        setter.set(x, y + height + 1, z, Material.SHROOMLIGHT, false);
        setter.set(x, y + height + 2, z, Material.END_ROD, true);

        int[][] giftSpots = {{2, 1}, {-2, 1}, {1, -2}, {-1, -2}, {2, -1}};
        for (int[] g : giftSpots) {
            if (random.nextInt(5) < 3) {
                Material giftMat = switch (random.nextInt(4)) {
                    case 0 -> Material.RED_WOOL;
                    case 1 -> Material.GREEN_WOOL;
                    case 2 -> Material.YELLOW_WOOL;
                    default -> Material.RED_GLAZED_TERRACOTTA;
                };
                setter.set(x + g[0], y, z + g[1], giftMat, true);
            }
        }
    }

    public static void buildTallBirch(LimitedRegion region, int x, int y, int z, Random random) {
        buildTallBirch(fromRegion(region), x, y, z, random);
    }

    public static void buildTallBirch(World world, int x, int y, int z, Random random) {
        buildTallBirch(fromWorld(world), x, y, z, random);
    }

    private static void buildTallBirch(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 9 + random.nextInt(5);
        double leanX = (random.nextDouble() - 0.5) * 0.35;
        double leanZ = (random.nextDouble() - 0.5) * 0.35;
        int tx = x, tz = z;
        for (int dy = 0; dy < height; dy++) {
            tx = (int) Math.round(x + leanX * dy);
            tz = (int) Math.round(z + leanZ * dy);
            setter.set(tx, y + dy, tz, Material.BIRCH_LOG, false);
        }
        placeCanopyBlob(setter, tx, y + height, tz, 3, 3, Material.BIRCH_LEAVES, Material.BIRCH_LEAVES, false, random);
    }

    public static void buildJungleCanopyTree(LimitedRegion region, int x, int y, int z, Random random) {
        buildJungleCanopyTree(fromRegion(region), x, y, z, random);
    }

    public static void buildJungleCanopyTree(World world, int x, int y, int z, Random random) {
        buildJungleCanopyTree(fromWorld(world), x, y, z, random);
    }

    private static void buildJungleCanopyTree(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 14 + random.nextInt(8);
        placeRoots(setter, x, y, z, Material.JUNGLE_LOG, random);
        for (int dy = 0; dy < height; dy++) {
            setter.set(x, y + dy, z, Material.JUNGLE_LOG, false);
            setter.set(x + 1, y + dy, z, Material.JUNGLE_LOG, false);
            setter.set(x, y + dy, z + 1, Material.JUNGLE_LOG, false);
            setter.set(x + 1, y + dy, z + 1, Material.JUNGLE_LOG, false);
        }
        placeCanopyBlob(setter, x, y + height, z, 5, 2, Material.JUNGLE_LEAVES, Material.AZALEA_LEAVES, true, random);
        placeCanopyBlob(setter, x + 3, y + height - 2, z + 2, 3, 2, Material.JUNGLE_LEAVES, Material.JUNGLE_LEAVES, true, random);
        placeCanopyBlob(setter, x - 2, y + height - 2, z - 2, 3, 2, Material.JUNGLE_LEAVES, Material.JUNGLE_LEAVES, true, random);
    }

    public static void buildSavannaAcacia(LimitedRegion region, int x, int y, int z, Random random) {
        buildSavannaAcacia(fromRegion(region), x, y, z, random);
    }

    public static void buildSavannaAcacia(World world, int x, int y, int z, Random random) {
        buildSavannaAcacia(fromWorld(world), x, y, z, random);
    }

    private static void buildSavannaAcacia(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 6 + random.nextInt(3);
        int dxDir = random.nextBoolean() ? 1 : -1;
        int dzDir = random.nextBoolean() ? 1 : -1;
        int tx = x, tz = z;
        for (int dy = 0; dy < height; dy++) {
            if (dy >= 2) {
                tx += dxDir;
                if (dy % 2 == 0) tz += dzDir;
            }
            setter.set(tx, y + dy, tz, Material.ACACIA_LOG, false);
        }
        placeFlatUmbrella(setter, tx, y + height, tz, 4, Material.ACACIA_LEAVES);
        placeFlatUmbrella(setter, x - dxDir * 2, y + height - 1, z - dzDir * 2, 3, Material.ACACIA_LEAVES);
    }

    public static void buildSwampWillow(LimitedRegion region, int x, int y, int z, Random random) {
        buildSwampWillow(fromRegion(region), x, y, z, random);
    }

    public static void buildSwampWillow(World world, int x, int y, int z, Random random) {
        buildSwampWillow(fromWorld(world), x, y, z, random);
    }

    private static void buildSwampWillow(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 6 + random.nextInt(3);
        placeRoots(setter, x, y, z, Material.MANGROVE_LOG, random);
        for (int dy = 0; dy < height; dy++) {
            setter.set(x, y + dy, z, Material.MANGROVE_LOG, false);
        }
        placeCanopyBlob(setter, x, y + height, z, 4, 2, Material.OAK_LEAVES, Material.MANGROVE_LEAVES, true, random);
    }

    public static void buildBetterEndCanopyTree(LimitedRegion region, int x, int y, int z, boolean amberVariant, Random random) {
        buildBetterEndCanopyTree(fromRegion(region), x, y, z, amberVariant, random);
    }

    private static void buildBetterEndCanopyTree(BlockSetter setter, int x, int y, int z, boolean amberVariant, Random random) {
        int height = 8 + random.nextInt(6);
        Material trunk = amberVariant ? Material.STRIPPED_ACACIA_WOOD : Material.WARPED_STEM;
        Material leafMain = amberVariant ? Material.YELLOW_TERRACOTTA : Material.WARPED_WART_BLOCK;
        Material leafAccent = amberVariant ? Material.HONEYCOMB_BLOCK : Material.AMETHYST_BLOCK;
        Material fruit = amberVariant ? Material.SHROOMLIGHT : Material.PEARLESCENT_FROGLIGHT;

        double leanX = (random.nextDouble() - 0.5) * 0.5;
        double leanZ = (random.nextDouble() - 0.5) * 0.5;
        int tx = x, tz = z;
        for (int dy = 0; dy < height; dy++) {
            tx = (int) Math.round(x + leanX * dy);
            tz = (int) Math.round(z + leanZ * dy);
            setter.set(tx, y + dy, tz, trunk, false);
        }

        int rad = 4 + random.nextInt(2);
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= rad) {
                    Material m = (random.nextInt(5) == 0) ? leafAccent : leafMain;
                    setter.set(tx + dx, y + height, tz + dz, m, true);
                    if (d <= rad - 1.5) {
                        setter.set(tx + dx, y + height + 1, tz + dz, leafMain, true);
                    }
                    if (d > 1.8 && d < rad - 0.5 && random.nextInt(7) == 0) {
                        setter.set(tx + dx, y + height - 1, tz + dz, fruit, true);
                    }
                }
            }
        }
    }


    public static void buildPalmTree(LimitedRegion region, int x, int y, int z, Random random) {
        buildPalmTree(fromRegion(region), x, y, z, random);
    }

    public static void buildPalmTree(World world, int x, int y, int z, Random random) {
        buildPalmTree(fromWorld(world), x, y, z, random);
    }

    private static void buildPalmTree(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 7 + random.nextInt(4);
        double dirX = (random.nextDouble() - 0.5) * 0.9;
        double dirZ = (random.nextDouble() - 0.5) * 0.9;
        int tx = x, tz = z;

        for (int dy = 0; dy < height; dy++) {
            double curve = (double) dy / height;
            tx = (int) Math.round(x + dirX * curve * 3.2);
            tz = (int) Math.round(z + dirZ * curve * 3.2);
            setter.set(tx, y + dy, tz, Material.JUNGLE_LOG, false);
        }

        int topY = y + height;
        setter.set(tx, topY, tz, Material.JUNGLE_LEAVES, false);

        // 4 main drooping palm fronds + 4 diagonal fronds
        int[][] cardinal = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : cardinal) {
            for (int step = 1; step <= 4; step++) {
                int fy = (step <= 2) ? topY + 1 : (step == 3 ? topY : topY - 1);
                setter.set(tx + d[0] * step, fy, tz + d[1] * step, Material.JUNGLE_LEAVES, true);
            }
        }
        int[][] diag = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        for (int[] d : diag) {
            setter.set(tx + d[0], topY + 1, tz + d[1], Material.JUNGLE_LEAVES, true);
            setter.set(tx + d[0] * 2, topY, tz + d[1] * 2, Material.JUNGLE_LEAVES, true);
            setter.set(tx + d[0] * 3, topY - 1, tz + d[1] * 3, Material.JUNGLE_LEAVES, true);
        }

        // Coconuts (mangrove propagules / honeycombs / shroomlight accents) under crown
        for (int[] d : cardinal) {
            if (random.nextBoolean()) {
                setter.set(tx + d[0], topY - 1, tz + d[1], Material.BEE_NEST, true);
            }
        }
    }


    public static void buildGiantSakura(LimitedRegion region, int x, int y, int z, Random random) {
        buildGiantSakura(fromRegion(region), x, y, z, random);
    }

    public static void buildGiantSakura(World world, int x, int y, int z, Random random) {
        buildGiantSakura(fromWorld(world), x, y, z, random);
    }

    private static void buildGiantSakura(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 7 + random.nextInt(5);
        placeRoots(setter, x, y, z, Material.CHERRY_LOG, random);
        double leanX = (random.nextDouble() - 0.5) * 0.7;
        double leanZ = (random.nextDouble() - 0.5) * 0.7;
        int tx = x, tz = z;
        for (int dy = 0; dy < height; dy++) {
            tx = (int) Math.round(x + leanX * dy);
            tz = (int) Math.round(z + leanZ * dy);
            setter.set(tx, y + dy, tz, Material.CHERRY_LOG, false);
        }
        int[][] branches = {{2, 1}, {-2, 1}, {1, -2}, {-1, -2}};
        for (int[] b : branches) {
            int bx = tx + b[0];
            int bz = tz + b[1];
            setter.set(tx + Integer.signum(b[0]), y + height - 1, tz + Integer.signum(b[1]), Material.CHERRY_LOG, false);
            setter.set(bx, y + height, bz, Material.CHERRY_LOG, false);
            placeCanopyBlob(setter, bx, y + height + 1, bz, 3, 2, Material.CHERRY_LEAVES, Material.CHERRY_LEAVES, false, random);
        }
        placeCanopyBlob(setter, tx, y + height + 2, tz, 4, 2, Material.CHERRY_LEAVES, Material.FLOWERING_AZALEA_LEAVES, false, random);
    }

    public static void buildCrystalTree(LimitedRegion region, int x, int y, int z, Random random) {
        buildCrystalTree(fromRegion(region), x, y, z, random);
    }

    public static void buildCrystalTree(World world, int x, int y, int z, Random random) {
        buildCrystalTree(fromWorld(world), x, y, z, random);
    }

    private static void buildCrystalTree(BlockSetter setter, int x, int y, int z, Random random) {
        int height = 8 + random.nextInt(5);
        double leanX = (random.nextDouble() - 0.5) * 0.4;
        double leanZ = (random.nextDouble() - 0.5) * 0.4;
        int tx = x, tz = z;
        for (int dy = 0; dy < height; dy++) {
            tx = (int) Math.round(x + leanX * dy);
            tz = (int) Math.round(z + leanZ * dy);
            setter.set(tx, y + dy, tz, Material.WARPED_STEM, false);
        }
        placeCanopyBlob(setter, tx, y + height + 1, tz, 4, 2, Material.WARPED_WART_BLOCK, Material.AMETHYST_BLOCK, false, random);
        setter.set(tx, y + height - 1, tz + 1, Material.SHROOMLIGHT, true);
        setter.set(tx, y + height - 1, tz - 1, Material.PEARLESCENT_FROGLIGHT, true);
    }

    private static void placeRoots(BlockSetter setter, int x, int y, int z, Material log, Random random) {
        int[][] roots = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] r : roots) {
            if (random.nextBoolean()) {
                setter.set(x + r[0], y, z + r[1], log, false);
                setter.set(x + r[0], y - 1, z + r[1], log, false);
            }
        }
    }

    private static void placeFlatUmbrella(BlockSetter setter, int cx, int cy, int cz, int radius, Material leaf) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= radius) {
                    setter.set(cx + dx, cy, cz + dz, leaf, true);
                    if (d <= radius - 1.5) {
                        setter.set(cx + dx, cy + 1, cz + dz, leaf, true);
                    }
                }
            }
        }
    }

    private static void placeCanopyBlob(BlockSetter setter, int cx, int cy, int cz, int rx, int ry,
                                        Material mainLeaf, Material accentLeaf, boolean vines, Random random) {
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dy = -ry; dy <= ry; dy++) {
                for (int dz = -rx; dz <= rx; dz++) {
                    double norm = (double) (dx * dx) / (rx * rx) + (double) (dy * dy) / (ry * ry) + (double) (dz * dz) / (rx * rx);
                    if (norm <= 1.05) {
                        Material m = (random.nextInt(5) == 0) ? accentLeaf : mainLeaf;
                        setter.set(cx + dx, cy + dy, cz + dz, m, true);
                        if (vines && dy == -ry + 1 && random.nextInt(5) == 0) {
                            for (int v = 1; v <= 2 + random.nextInt(2); v++) {
                                setter.set(cx + dx, cy + dy - v, cz + dz, Material.VINE, true);
                            }
                        }
                    }
                }
            }
        }
    }
}
