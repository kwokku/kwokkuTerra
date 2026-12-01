package com.kwokku.terra.populator;

import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * Trang tri Dia Nguc kinh di:
 * - Xuong suon khong lo nhom len tu dat linh hon
 * - Cot bazan sac nhon + lua linh hon + xich sat treo tran + nhu da magma/glowstone
 */
public class NetherPopulator extends BlockPopulator {

    @Override
    public void populate(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, LimitedRegion region) {
        for (int i = 0; i < 4; i++) {
            int wx = (chunkX << 4) + 2 + random.nextInt(12);
            int wz = (chunkZ << 4) + 2 + random.nextInt(12);

            for (int y = 33; y < 102; y++) {
                if (!region.isInRegion(wx, y, wz) || !region.isInRegion(wx, y + 9, wz)) continue;
                Material g = region.getType(wx, y, wz);
                if ((g == Material.NETHERRACK || g == Material.BLACKSTONE || g == Material.SOUL_SOIL || g == Material.SOUL_SAND || g == Material.BASALT)
                        && region.getType(wx, y + 1, wz).isAir()) {
                    if ((g == Material.SOUL_SOIL || g == Material.SOUL_SAND) && random.nextInt(4) == 0) {
                        // Vom xuong khong lo kinh di
                        for (int dy = 1; dy <= 5; dy++) {
                            region.setType(wx, y + dy, wz, Material.BONE_BLOCK);
                        }
                        if (region.isInRegion(wx + 1, y + 6, wz)) {
                            region.setType(wx + 1, y + 6, wz, Material.BONE_BLOCK);
                        }
                        if (region.isInRegion(wx + 2, y + 5, wz)) {
                            region.setType(wx + 2, y + 5, wz, Material.BONE_BLOCK);
                        }
                    } else if (random.nextInt(5) == 0) {
                        int h = 3 + random.nextInt(6);
                        for (int dy = 1; dy <= h; dy++) {
                            region.setType(wx, y + dy, wz, Material.POLISHED_BASALT);
                        }
                        region.setType(wx, y + h + 1, wz, random.nextBoolean() ? Material.SHROOMLIGHT : Material.MAGMA_BLOCK);
                    } else if (g == Material.SOUL_SOIL && random.nextInt(4) == 0) {
                        region.setType(wx, y + 1, wz, Material.SOUL_FIRE);
                    }
                    break;
                }
            }

            // Xich sat + den linh hon / nhu da glowstone treo tran hang
            if (random.nextInt(3) == 0) {
                for (int y = 112; y > 65; y--) {
                    if (!region.isInRegion(wx, y, wz) || !region.isInRegion(wx, y - 6, wz)) continue;
                    if (region.getType(wx, y, wz).isSolid() && region.getType(wx, y - 1, wz).isAir()) {
                        int len = 2 + random.nextInt(4);
                        if (random.nextBoolean()) {
                            for (int dy = 1; dy <= len; dy++) {
                                region.setType(wx, y - dy, wz, dy == len ? Material.SOUL_LANTERN : Material.CHAIN);
                            }
                        } else {
                            for (int dy = 1; dy <= len; dy++) {
                                region.setType(wx, y - dy, wz, dy == len ? Material.GLOWSTONE : Material.BASALT);
                            }
                        }
                        break;
                    }
                }
            }
        }
    }
}
