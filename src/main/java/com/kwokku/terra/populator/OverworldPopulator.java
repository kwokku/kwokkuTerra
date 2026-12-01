package com.kwokku.terra.populator;

import com.kwokku.terra.KwokkuTerraPlugin;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * Trang tri bo song (mia, hoa sung, tang da, khuc go do) va tang cuong mach quang phong phu trong hang/nui.
 */
public class OverworldPopulator extends BlockPopulator {

    private final KwokkuTerraPlugin plugin;

    public OverworldPopulator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, LimitedRegion region) {
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        // 1. Trang tri song & bo song: hoa sung, mia, tang da ven bo
        for (int i = 0; i < 6; i++) {
            int wx = baseX + 1 + random.nextInt(14);
            int wz = baseZ + 1 + random.nextInt(14);
            if (!region.isInRegion(wx, seaLevel + 3, wz)) continue;

            Material atSea = region.getType(wx, seaLevel, wz);
            if (atSea == Material.WATER && region.getType(wx, seaLevel + 1, wz).isAir()) {
                // Hoa sung tren mat nuoc song/ho
                if (random.nextInt(5) == 0 && isNearLand(region, wx, seaLevel, wz)) {
                    region.setType(wx, seaLevel + 1, wz, Material.LILY_PAD);
                }
            } else if ((atSea == Material.GRASS_BLOCK || atSea == Material.SAND || atSea == Material.DIRT)
                    && region.getType(wx, seaLevel + 1, wz).isAir()
                    && isAdjacentToWater(region, wx, seaLevel, wz)) {
                // Mia moc tu nhien ven bo song
                int h = 2 + random.nextInt(3);
                for (int dy = 1; dy <= h; dy++) {
                    if (region.isInRegion(wx, seaLevel + dy, wz) && region.getType(wx, seaLevel + dy, wz).isAir()) {
                        region.setType(wx, seaLevel + dy, wz, Material.SUGAR_CANE);
                    }
                }
            }
        }

        // 2. Tang da reu & khuc go do trong rung/dong bang
        if (random.nextInt(3) == 0) {
            int wx = baseX + 3 + random.nextInt(10);
            int wz = baseZ + 3 + random.nextInt(10);
            for (int y = Math.min(worldInfo.getMaxHeight() - 6, 128); y > seaLevel; y--) {
                if (!region.isInRegion(wx, y, wz)) continue;
                Material m = region.getType(wx, y, wz);
                if ((m == Material.GRASS_BLOCK || m == Material.PODZOL) && region.getType(wx, y + 1, wz).isAir()) {
                    if (random.nextBoolean()) {
                        placeMossyBoulder(region, wx, y + 1, wz, random);
                    } else {
                        placeFallenLog(region, wx, y + 1, wz, random);
                    }
                    break;
                }
            }
        }

        // 3. Mach khoang san phong phu hon duoi long dat & trong nui
        if (plugin.getPluginConfig().isRichOresEnabled()) {
            spawnExtraOreVeins(worldInfo, region, baseX, baseZ, random);
        }
    }

    private void spawnExtraOreVeins(WorldInfo info, LimitedRegion region, int baseX, int baseZ, Random random) {
        int minY = info.getMinHeight();
        // Sat & Than & Dong o tang trung va nui
        placeVein(region, baseX + random.nextInt(16), 10 + random.nextInt(85), baseZ + random.nextInt(16), Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE, 7, random);
        placeVein(region, baseX + random.nextInt(16), 20 + random.nextInt(90), baseZ + random.nextInt(16), Material.COAL_ORE, Material.DEEPSLATE_COAL_ORE, 9, random);
        placeVein(region, baseX + random.nextInt(16), 5 + random.nextInt(65), baseZ + random.nextInt(16), Material.COPPER_ORE, Material.DEEPSLATE_COPPER_ORE, 7, random);

        // Vang, Redstone, Lapis o tang sau
        placeVein(region, baseX + random.nextInt(16), minY + 12 + random.nextInt(60), baseZ + random.nextInt(16), Material.GOLD_ORE, Material.DEEPSLATE_GOLD_ORE, 6, random);
        placeVein(region, baseX + random.nextInt(16), minY + 8 + random.nextInt(40), baseZ + random.nextInt(16), Material.REDSTONE_ORE, Material.DEEPSLATE_REDSTONE_ORE, 6, random);
        placeVein(region, baseX + random.nextInt(16), minY + 16 + random.nextInt(45), baseZ + random.nextInt(16), Material.LAPIS_ORE, Material.DEEPSLATE_LAPIS_ORE, 5, random);

        // Kim cuong & Ngoc luc bao phong phu hon
        if (random.nextInt(2) == 0) {
            placeVein(region, baseX + random.nextInt(16), minY + 6 + random.nextInt(24), baseZ + random.nextInt(16), Material.DIAMOND_ORE, Material.DEEPSLATE_DIAMOND_ORE, 5, random);
        }
        if (random.nextInt(3) == 0) {
            placeVein(region, baseX + random.nextInt(16), 40 + random.nextInt(80), baseZ + random.nextInt(16), Material.EMERALD_ORE, Material.DEEPSLATE_EMERALD_ORE, 3, random);
        }
    }

    private void placeVein(LimitedRegion region, int sx, int sy, int sz, Material stoneOre, Material deepOre, int size, Random random) {
        int x = sx, y = sy, z = sz;
        for (int i = 0; i < size; i++) {
            if (region.isInRegion(x, y, z)) {
                Material cur = region.getType(x, y, z);
                if (cur == Material.STONE) {
                    region.setType(x, y, z, stoneOre);
                } else if (cur == Material.DEEPSLATE || cur == Material.TUFF) {
                    region.setType(x, y, z, deepOre);
                }
            }
            x += random.nextInt(3) - 1;
            y += random.nextInt(3) - 1;
            z += random.nextInt(3) - 1;
        }
    }

    private boolean isAdjacentToWater(LimitedRegion region, int x, int y, int z) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            if (region.isInRegion(x + d[0], y, z + d[1]) && region.getType(x + d[0], y, z + d[1]) == Material.WATER) {
                return true;
            }
        }
        return false;
    }

    private boolean isNearLand(LimitedRegion region, int x, int y, int z) {
        int[][] dirs = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        for (int[] d : dirs) {
            if (region.isInRegion(x + d[0], y, z + d[1]) && region.getType(x + d[0], y, z + d[1]).isSolid()) {
                return true;
            }
        }
        return false;
    }

    private void placeMossyBoulder(LimitedRegion region, int x, int y, int z, Random random) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) + dy > 2) continue;
                    if (!region.isInRegion(x + dx, y + dy, z + dz)) continue;
                    region.setType(x + dx, y + dy, z + dz, random.nextBoolean() ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                }
            }
        }
    }

    private void placeFallenLog(LimitedRegion region, int x, int y, int z, Random random) {
        boolean alongX = random.nextBoolean();
        for (int i = 0; i < 4; i++) {
            int lx = alongX ? x + i : x;
            int lz = alongX ? z : z + i;
            if (!region.isInRegion(lx, y, lz) || !region.isInRegion(lx, y - 1, lz)) continue;
            if (region.getType(lx, y - 1, lz).isSolid() && region.getType(lx, y, lz).isAir()) {
                region.setType(lx, y, lz, Material.OAK_LOG);
                if (random.nextInt(3) == 0 && region.isInRegion(lx, y + 1, lz) && region.getType(lx, y + 1, lz).isAir()) {
                    region.setType(lx, y + 1, lz, Material.MOSS_CARPET);
                }
            }
        }
    }
}
