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

            for (int y = 134; y > 28; y--) {
                if (!region.isInRegion(wx, y, wz) || !region.isInRegion(wx, y + 7, wz)) continue;
                Material top = region.getType(wx, y, wz);
                if (!top.isSolid() || !region.getType(wx, y + 1, wz).isAir()) continue;

                if (top == Material.AMETHYST_BLOCK || top == Material.CALCITE) {
                    if (random.nextInt(4) == 0) {
                        int h = 2 + random.nextInt(4);
                        for (int dy = 1; dy <= h; dy++) {
                            region.setType(wx, y + dy, wz, Material.AMETHYST_BLOCK);
                        }
                    }
                } else if (top == Material.WARPED_NYLIUM) {
                    if (random.nextInt(3) == 0) {
                        region.setType(wx, y + 1, wz, Material.CHORUS_PLANT);
                    }
                }
                break;
            }
        }
    }
}
