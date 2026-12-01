package com.kwokku.terra.populator;

import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

public class EndPopulator extends BlockPopulator {

    @Override
    public void populate(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, LimitedRegion region) {
        for (int i = 0; i < 3; i++) {
            int wx = (chunkX << 4) + 2 + random.nextInt(12);
            int wz = (chunkZ << 4) + 2 + random.nextInt(12);

            for (int y = 136; y > 28; y--) {
                if (!region.isInRegion(wx, y, wz) || !region.isInRegion(wx, y + 9, wz)) continue;
                Material top = region.getType(wx, y, wz);
                if (!top.isSolid() || !region.getType(wx, y + 1, wz).isAir()) continue;

                if (top == Material.AMETHYST_BLOCK || top == Material.CALCITE || top == Material.PURPLE_TERRACOTTA) {
                    if (random.nextInt(4) == 0) {
                        int h = 3 + random.nextInt(5);
                        for (int dy = 1; dy <= h; dy++) {
                            region.setType(wx, y + dy, wz, dy == h ? Material.BUDDING_AMETHYST : Material.AMETHYST_BLOCK);
                        }
                        region.setType(wx, y + h + 1, wz, Material.END_ROD);
                    }
                } else if (top == Material.OBSIDIAN || top == Material.CRYING_OBSIDIAN) {
                    if (random.nextInt(5) == 0) {
                        int h = 2 + random.nextInt(4);
                        for (int dy = 1; dy <= h; dy++) {
                            region.setType(wx, y + dy, wz, Material.CRYING_OBSIDIAN);
                        }
                        region.setType(wx, y + h + 1, wz, Material.SOUL_LANTERN);
                    }
                } else if (top == Material.WARPED_NYLIUM || top == Material.MOSS_BLOCK) {
                    if (random.nextInt(4) == 0) {
                        int h = 3 + random.nextInt(4);
                        for (int dy = 1; dy <= h; dy++) {
                            region.setType(wx, y + dy, wz, Material.WARPED_STEM);
                        }
                        region.setType(wx, y + h + 1, wz, Material.SHROOMLIGHT);
                    }
                } else if (top == Material.END_STONE_BRICKS || top == Material.PURPUR_BLOCK) {
                    if (random.nextInt(7) == 0) {
                        region.setType(wx, y + 1, wz, Material.PURPUR_PILLAR);
                        region.setType(wx, y + 2, wz, Material.PURPUR_PILLAR);
                        region.setType(wx, y + 3, wz, Material.END_ROD);
                    }
                }
                break;
            }
        }
    }
}
