package com.kwokku.terra.structure;

import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;

import java.util.Random;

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

        for (int lx = 0; lx < bp.sizeX(); lx++) {
            for (int lz = 0; lz < bp.sizeZ(); lz++) {
                int[] off = rotateOffset(lx - halfX, lz - halfZ, rot);
                int wx = centerX + off[0];
                int wz = centerZ + off[1];
                Material foundationMat = switch (world.getEnvironment()) {
                    case NETHER -> Material.BLACKSTONE;
                    case THE_END -> Material.END_STONE_BRICKS;
                    default -> Material.COBBLESTONE;
                };
                for (int dy = -4; dy <= -1; dy++) {
                    Block b = world.getBlockAt(wx, baseY + dy, wz);
                    if (!b.getType().isSolid() || b.getType() == Material.WATER || b.getType() == Material.LAVA) {
                        b.setType(foundationMat, false);
                    }
                }
            }
        }

        for (int ly = 0; ly < bp.layers().size(); ly++) {
            Material[][] grid = bp.layers().get(ly);
            for (int lx = 0; lx < bp.sizeX(); lx++) {
                for (int lz = 0; lz < bp.sizeZ(); lz++) {
                    Material mat = grid[lx][lz];
                    int[] off = rotateOffset(lx - halfX, lz - halfZ, rot);
                    int wx = centerX + off[0];
                    int wz = centerZ + off[1];
                    Block target = world.getBlockAt(wx, baseY + ly, wz);

                    if (mat == Material.CHEST || mat == Material.TRAPPED_CHEST || mat == Material.BARREL) {
                        target.setType(mat, false);
                        lootHelper.populateContainerBlock(target, random, lootTier, false);
                    } else if (mat == Material.AIR) {
                        if (ly > 0) target.setType(Material.AIR, false);
                    } else {
                        if (ly >= 3 && (mat == Material.STONE_BRICKS || mat == Material.POLISHED_BLACKSTONE_BRICKS || mat == Material.PURPUR_BLOCK)
                                && random.nextInt(11) == 0) {
                            continue;
                        }
                        target.setType(mat, false);
                    }
                }
            }
        }

        if (bp.name().equals("village_snowy_christmas_cabin")) {
            world.spawnEntity(new Location(world, centerX + 4.5, baseY + 1.0, centerZ + 0.5), EntityType.SNOW_GOLEM);
        } else if (world.getEnvironment() == World.Environment.NETHER) {
            world.spawnEntity(new Location(world, centerX + 1.5, baseY + 1.2, centerZ + 1.5), EntityType.WITHER_SKELETON);
        } else if (world.getEnvironment() == World.Environment.THE_END) {
            world.spawnEntity(new Location(world, centerX + 1.5, baseY + 1.2, centerZ + 1.5), EntityType.SHULKER);
        }

        if (allowBoss && !bp.name().equals("village_snowy_christmas_cabin") && random.nextInt(5) == 0) {
            boolean strong = random.nextInt(3) == 0;
            MobAndBossManager.BossType bossType = switch (world.getEnvironment()) {
                case NETHER -> strong ? MobAndBossManager.BossType.STRONG_NETHER : MobAndBossManager.BossType.WEAK_NETHER;
                case THE_END -> strong ? MobAndBossManager.BossType.STRONG_END : MobAndBossManager.BossType.WEAK_END;
                default -> strong ? MobAndBossManager.BossType.STRONG_OVERWORLD : MobAndBossManager.BossType.WEAK_OVERWORLD;
            };
            bossManager.spawnBoss(new Location(world, centerX + 0.5, baseY + 1.2, centerZ + 0.5), bossType);
        }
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
