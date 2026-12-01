package com.kwokku.terra.structure;

import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;

import java.util.Random;

public final class BlueprintStructurePlacer {

    private BlueprintStructurePlacer() {
    }

    public static void placeBlueprint(World world, int centerX, int baseY, int centerZ,
                                      BlueprintLoader.Blueprint bp, Random random,
                                      LootHelper lootHelper, LootHelper.LootTier lootTier,
                                      MobAndBossManager bossManager, boolean allowBoss) {
        if (bp == null) return;
        if (baseY < world.getMinHeight() + 8 || baseY > world.getMaxHeight() - bp.layers().size() - 6) return;

        int rot = random.nextInt(4); // Xoay 4 huong (0, 90, 180, 270 do) de khong bao gio bi copy-paste 1 goc nhin
        int halfX = bp.sizeX() / 2;
        int halfZ = bp.sizeZ() / 2;

        // 1. Dat mong vung chac xuong duoi tranh lo lung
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

        // 2. Dat tung tang theo ban ve .terra + hao mon ngau nhien nhe cho tu nhien
        for (int ly = 0; ly < bp.layers().size(); ly++) {
            Material[][] grid = bp.layers().get(ly);
            for (int lx = 0; lx < bp.sizeX(); lx++) {
                for (int lz = 0; lz < bp.sizeZ(); lz++) {
                    Material mat = grid[lx][lz];
                    int[] off = rotateOffset(lx - halfX, lz - halfZ, rot);
                    int wx = centerX + off[0];
                    int wz = centerZ + off[1];
                    Block target = world.getBlockAt(wx, baseY + ly, wz);

                    if (mat == Material.CHEST || mat == Material.BARREL) {
                        target.setType(mat, false);
                        lootHelper.populateContainerBlock(target, random, lootTier, false);
                    } else if (mat == Material.AIR) {
                        if (ly > 0) {
                            target.setType(Material.AIR, false);
                        }
                    } else {
                        // Tao do cu ky tu nhien o cac tang cao
                        if (ly >= 3 && (mat == Material.STONE_BRICKS || mat == Material.POLISHED_BLACKSTONE_BRICKS || mat == Material.PURPUR_BLOCK)
                                && random.nextInt(11) == 0) {
                            continue;
                        }
                        target.setType(mat, false);
                    }
                }
            }
        }

        // 3. Linh gac & Boss (yeu hoac manh)
        if (world.getEnvironment() == World.Environment.NETHER) {
            world.spawnEntity(new Location(world, centerX + 1.5, baseY + 1.2, centerZ + 1.5), EntityType.WITHER_SKELETON);
        } else if (world.getEnvironment() == World.Environment.THE_END) {
            world.spawnEntity(new Location(world, centerX + 1.5, baseY + 1.2, centerZ + 1.5), EntityType.SHULKER);
        }

        if (allowBoss && random.nextInt(4) == 0) {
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
