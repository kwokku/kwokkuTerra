package com.kwokku.terra.structure;

import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.Axis;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class BlueprintStructurePlacer {

    private BlueprintStructurePlacer() {
    }

    public static void placeBlueprint(World world, int centerX, int baseY, int centerZ,
                                      BlueprintLoader.Blueprint bp, Random random,
                                      LootHelper lootHelper, LootHelper.LootTier lootTier,
                                      MobAndBossManager bossManager, boolean allowBoss,
                                      boolean shiftBiome, int shiftRadius) {
        if (bp == null) return;
        if (baseY < world.getMinHeight() + 8 || baseY > world.getMaxHeight() - bp.layers().size() - 6) return;

        int rot = random.nextInt(4);
        int halfX = bp.sizeX() / 2;
        int halfZ = bp.sizeZ() / 2;
        boolean isVillage = bp.name().startsWith("village_");
        boolean isStiltHouse = bp.name().equals("village_swamp_stilt_house");
        boolean isDesert = bp.name().equals("village_desert_market");
        boolean isRuin = bp.name().startsWith("ow_") || bp.name().startsWith("ne_") || bp.name().startsWith("end_");
        boolean isUnderwaterRuin = bp.name().equals("ow_aqueduct_arch") && baseY < 58;

        if (shiftBiome && shiftRadius > 0) {
            Biome targetBiome = switch (world.getEnvironment()) {
                case NETHER -> Biome.CRIMSON_FOREST;
                case THE_END -> Biome.END_HIGHLANDS;
                default -> switch (bp.name()) {
                    case "village_cherry_pagoda" -> Biome.CHERRY_GROVE;
                    case "village_swamp_stilt_house" -> Biome.SWAMP;
                    case "village_desert_market" -> Biome.DESERT;
                    case "village_snowy_christmas_cabin" -> Biome.SNOWY_PLAINS;
                    default -> Biome.LUSH_CAVES;
                };
            };
            Material groundSwap = switch (world.getEnvironment()) {
                case NETHER -> Material.CRIMSON_NYLIUM;
                case THE_END -> Material.END_STONE;
                default -> switch (bp.name()) {
                    case "village_cherry_pagoda" -> Material.GRASS_BLOCK;
                    case "village_swamp_stilt_house" -> Material.MUD;
                    case "village_desert_market" -> Material.SAND;
                    case "village_snowy_christmas_cabin" -> Material.SNOW_BLOCK;
                    default -> Material.MOSS_BLOCK;
                };
            };

            for (int dx = -shiftRadius; dx <= shiftRadius; dx++) {
                for (int dz = -shiftRadius; dz <= shiftRadius; dz++) {
                    if (dx * dx + dz * dz > shiftRadius * shiftRadius) continue;
                    int bx = centerX + dx;
                    int bz = centerZ + dz;
                    world.setBiome(bx, baseY, bz, targetBiome);
                    for (int dy = -2; dy <= 2; dy++) {
                        Block b = world.getBlockAt(bx, baseY + dy, bz);
                        Block up = world.getBlockAt(bx, baseY + dy + 1, bz);
                        if (b.getType().isSolid() && b.getType() != Material.CHEST && b.getType() != Material.BARREL && up.getType().isAir()) {
                            b.setType(groundSwap, false);
                            break;
                        }
                    }
                }
            }
        }

        // 1. AUTO-FOUNDATION SYSTEM (Requirement 1):
        // Fill EVERY structural footprint column down to solid ground (up to 24 blocks) with mixed stone
        // so houses/structures NEVER float on slopes or hills!
        BlueprintLoader.BlockSpec[][] baseLayer = bp.layers().get(0);
        int minFoundationY = world.getMinHeight() + 5;
        for (int lx = 0; lx < bp.sizeX(); lx++) {
            for (int lz = 0; lz < bp.sizeZ(); lz++) {
                BlueprintLoader.BlockSpec baseSpec = baseLayer[lx][lz];
                if (!needsFoundation(baseSpec)) continue;

                int[] off = rotateOffset(lx - halfX, lz - halfZ, rot);
                int wx = centerX + off[0];
                int wz = centerZ + off[1];

                int solidStreak = 0;
                for (int depth = 1; depth <= 24; depth++) {
                    int fy = baseY - depth;
                    if (fy <= minFoundationY) break;

                    Block b = world.getBlockAt(wx, fy, wz);
                    Material cur = b.getType();
                    if (isSolidNaturalSupport(cur)) {
                        solidStreak++;
                        if (solidStreak >= 2) break;
                        continue;
                    }
                    solidStreak = 0;
                    b.setType(isUnderwaterRuin ? pickOceanFoundationMaterial(random) : pickFoundationMaterial(world, isStiltHouse, isDesert, baseSpec.material(), random), false);
                }
            }
        }

        // 2. PLACE ALL LAYERS WITH ROTATED BLOCKDATA
        List<Block> connectableBlocks = new ArrayList<>();
        for (int ly = 0; ly < bp.layers().size(); ly++) {
            BlueprintLoader.BlockSpec[][] grid = bp.layers().get(ly);
            for (int lx = 0; lx < bp.sizeX(); lx++) {
                for (int lz = 0; lz < bp.sizeZ(); lz++) {
                    BlueprintLoader.BlockSpec spec = grid[lx][lz];
                    Material mat = spec.material();
                    int[] off = rotateOffset(lx - halfX, lz - halfZ, rot);
                    int wx = centerX + off[0];
                    int wz = centerZ + off[1];
                    Block target = world.getBlockAt(wx, baseY + ly, wz);

                    if (mat == Material.CHEST || mat == Material.TRAPPED_CHEST || mat == Material.BARREL) {
                        BlockData bd = createRotatedBlockData(spec, rot);
                        if (isUnderwaterRuin && bd instanceof Waterlogged wl) wl.setWaterlogged(true);
                        target.setBlockData(bd, false);
                        lootHelper.populateContainerBlock(target, random, lootTier, false);
                    } else if (mat == Material.AIR) {
                        if (ly > 0) {
                            target.setType(isUnderwaterRuin ? Material.WATER : Material.AIR, false);
                        }
                    } else {
                        // Only weather genuine ruins, NEVER punch holes in village houses
                        if (isRuin && !isVillage && ly >= 3
                                && (mat == Material.STONE_BRICKS || mat == Material.POLISHED_BLACKSTONE_BRICKS || mat == Material.PURPUR_BLOCK)
                                && random.nextInt(11) == 0) {
                            if (isUnderwaterRuin) target.setType(Material.WATER, false);
                            continue;
                        }
                        BlockData bd = createRotatedBlockData(spec, rot);
                        if (isUnderwaterRuin && bd instanceof Waterlogged wl) wl.setWaterlogged(true);
                        target.setBlockData(bd, false);
                        if (ly >= 1 && isConnectableBlock(mat)) {
                            connectableBlocks.add(target);
                        }
                    }
                }
            }
        }

        // 3. SAFE CONNECTION PASS so stairs corners, cobblestone walls, fences & glass panes join seamlessly
        for (Block b : connectableBlocks) {
            if (!hasLiquidOrCropNeighbor(b)) {
                b.setBlockData(b.getBlockData(), true);
            }
        }

        // 4. STRUCTURE ENTITIES
        if (bp.name().equals("village_snowy_christmas_cabin")) {
            world.spawnEntity(new Location(world, centerX + 5.5, baseY + 1.0, centerZ + 0.5), EntityType.SNOW_GOLEM);
        } else if (world.getEnvironment() == World.Environment.NETHER) {
            world.spawnEntity(new Location(world, centerX + 1.5, baseY + 1.2, centerZ + 1.5), EntityType.WITHER_SKELETON);
        } else if (world.getEnvironment() == World.Environment.THE_END) {
            world.spawnEntity(new Location(world, centerX + 1.5, baseY + 1.2, centerZ + 1.5), EntityType.SHULKER);
        }

        if (allowBoss && !isVillage && random.nextInt(5) == 0) {
            boolean strong = random.nextInt(3) == 0;
            MobAndBossManager.BossType bossType = switch (world.getEnvironment()) {
                case NETHER -> strong ? MobAndBossManager.BossType.STRONG_NETHER : MobAndBossManager.BossType.WEAK_NETHER;
                case THE_END -> strong ? MobAndBossManager.BossType.STRONG_END : MobAndBossManager.BossType.WEAK_END;
                default -> strong ? MobAndBossManager.BossType.STRONG_OVERWORLD : MobAndBossManager.BossType.WEAK_OVERWORLD;
            };
            bossManager.spawnBoss(new Location(world, centerX + 0.5, baseY + 1.2, centerZ + 0.5), bossType);
        }
    }

    private static boolean needsFoundation(BlueprintLoader.BlockSpec spec) {
        if (spec == null || spec.isAir()) return false;
        Material m = spec.material();
        String name = m.name();
        if (name.endsWith("_LEAVES") || m == Material.WHEAT || m == Material.SHORT_GRASS
                || m == Material.TALL_GRASS || m == Material.SNOW || m == Material.COBWEB
                || m == Material.LANTERN || m == Material.SOUL_LANTERN || m == Material.FLOWER_POT || m == Material.KELP || m == Material.KELP_PLANT) {
            return false;
        }
        return true;
    }

    private static boolean isSolidNaturalSupport(Material m) {
        if (m == null || !m.isSolid()) return false;
        String name = m.name();
        if (name.endsWith("_LEAVES") || m == Material.SNOW || m == Material.POWDER_SNOW) {
            return false;
        }
        return true;
    }


    private static Material pickOceanFoundationMaterial(Random random) {
        int r = random.nextInt(100);
        if (r < 42) return Material.MOSSY_STONE_BRICKS;
        if (r < 72) return Material.CRACKED_STONE_BRICKS;
        if (r < 90) return Material.PRISMARINE_BRICKS;
        return Material.DARK_PRISMARINE;
    }

    private static Material pickFoundationMaterial(World world, boolean isStiltHouse, boolean isDesert, Material baseMat, Random random) {
        if (world.getEnvironment() == World.Environment.NETHER) {
            return random.nextInt(3) == 0 ? Material.POLISHED_BLACKSTONE_BRICKS : Material.BLACKSTONE;
        }
        if (world.getEnvironment() == World.Environment.THE_END) {
            return Material.END_STONE_BRICKS;
        }
        if (isStiltHouse && baseMat == Material.MANGROVE_LOG) {
            return Material.MANGROVE_LOG;
        }
        if (isDesert) {
            return random.nextInt(3) == 0 ? Material.CUT_SANDSTONE : Material.SANDSTONE;
        }
        if (baseMat == Material.DIRT_PATH || baseMat == Material.COARSE_DIRT || baseMat == Material.GRASS_BLOCK || baseMat == Material.FARMLAND) {
            return random.nextInt(4) == 0 ? Material.COBBLESTONE : Material.DIRT;
        }
        int r = random.nextInt(100);
        if (r < 48) return Material.COBBLESTONE;
        if (r < 80) return Material.STONE_BRICKS;
        if (r < 92) return Material.ANDESITE;
        return Material.MOSSY_COBBLESTONE;
    }

    private static BlockData createRotatedBlockData(BlueprintLoader.BlockSpec spec, int rot) {
        BlockData bd;
        if (spec.blockDataString() != null) {
            try {
                bd = Bukkit.createBlockData(spec.blockDataString());
            } catch (IllegalArgumentException e) {
                bd = spec.material().createBlockData();
            }
        } else {
            bd = spec.material().createBlockData();
        }

        int steps = rot & 3;
        if (steps == 0) return bd;

        if (bd instanceof Directional dir) {
            BlockFace face = dir.getFacing();
            BlockFace rotated = rotateFaceClockwise(face, steps);
            if (dir.getFaces().contains(rotated)) {
                dir.setFacing(rotated);
            }
        }
        if (bd instanceof Orientable orient) {
            if ((steps & 1) == 1) {
                if (orient.getAxis() == Axis.X) orient.setAxis(Axis.Z);
                else if (orient.getAxis() == Axis.Z) orient.setAxis(Axis.X);
            }
        }
        if (bd instanceof MultipleFacing mf) {
            Set<BlockFace> oldFaces = new HashSet<>(mf.getFaces());
            for (BlockFace f : oldFaces) {
                mf.setFace(f, false);
            }
            for (BlockFace f : oldFaces) {
                BlockFace rf = rotateFaceClockwise(f, steps);
                if (mf.getAllowedFaces().contains(rf)) {
                    mf.setFace(rf, true);
                }
            }
        }
        return bd;
    }

    private static BlockFace rotateFaceClockwise(BlockFace face, int steps) {
        BlockFace cur = face;
        for (int i = 0; i < (steps & 3); i++) {
            cur = switch (cur) {
                case NORTH -> BlockFace.EAST;
                case EAST -> BlockFace.SOUTH;
                case SOUTH -> BlockFace.WEST;
                case WEST -> BlockFace.NORTH;
                default -> cur;
            };
        }
        return cur;
    }

    private static boolean isConnectableBlock(Material m) {
        String n = m.name();
        return n.endsWith("_STAIRS") || n.endsWith("_FENCE") || n.endsWith("_WALL")
                || n.endsWith("GLASS_PANE") || m == Material.IRON_BARS;
    }

    private static boolean hasLiquidOrCropNeighbor(Block b) {
        BlockFace[] faces = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN};
        for (BlockFace f : faces) {
            Material m = b.getRelative(f).getType();
            if (m == Material.WATER || m == Material.LAVA || m == Material.WHEAT || m == Material.FARMLAND || m == Material.TNT) {
                return true;
            }
        }
        return false;
    }

    private static int[] rotateOffset(int dx, int dz, int rot) {
        return switch (rot & 3) {
            case 1 -> new int[]{-dz, dx};
            case 2 -> new int[]{-dx, -dz};
            case 3 -> new int[]{dz, -dx};
            default -> new int[]{dx, dz};
        };
    }
}
