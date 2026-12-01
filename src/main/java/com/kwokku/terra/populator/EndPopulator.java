package com.kwokku.terra.populator;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.tree.FractalTreeBuilder;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * Trang tri quan dao ngoai phong cach BetterEnd:
 * - Cay tan du ky ao phat sang (Chorus Canopy Tree & Amber Glow Tree)
 * - Cum tinh the Amethyst nhon + den End Rod
 * - Tru Crying Obsidian + Soul Lantern o vung bong toi
 */
public class EndPopulator extends BlockPopulator {

    private final KwokkuTerraPlugin plugin;

    public EndPopulator(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, LimitedRegion region) {
        if (!plugin.getPluginConfig().isBetterEndIslands()) return;

        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        if (Math.hypot(baseX + 8, baseZ + 8) < 200.0) return; // Giu dao chinh thoang de danh Rong

        for (int i = 0; i < 3; i++) {
            int wx = baseX + 4 + random.nextInt(8);
            int wz = baseZ + 4 + random.nextInt(8);

            for (int y = 136; y > 28; y--) {
                if (!region.isInRegion(wx, y, wz) || !region.isInRegion(wx, y + 10, wz)) continue;
                Material top = region.getType(wx, y, wz);
                if (!top.isSolid() || !region.getType(wx, y + 1, wz).isAir()) continue;

                if (top == Material.WARPED_NYLIUM || top == Material.MOSS_BLOCK) {
                    if (random.nextInt(3) == 0) {
                        FractalTreeBuilder.buildBetterEndCanopyTree(region, wx, y + 1, wz, false, random);
                    }
                } else if (top == Material.YELLOW_TERRACOTTA || top == Material.SMOOTH_SANDSTONE) {
                    if (random.nextInt(4) == 0) {
                        FractalTreeBuilder.buildBetterEndCanopyTree(region, wx, y + 1, wz, true, random);
                    }
                } else if (top == Material.AMETHYST_BLOCK || top == Material.CALCITE || top == Material.PURPLE_TERRACOTTA) {
                    if (random.nextInt(3) == 0) {
                        int h = 3 + random.nextInt(5);
                        for (int dy = 1; dy <= h; dy++) {
                            region.setType(wx, y + dy, wz, dy == h ? Material.BUDDING_AMETHYST : Material.AMETHYST_BLOCK);
                        }
                        region.setType(wx, y + h + 1, wz, Material.END_ROD);
                    }
                } else if (top == Material.OBSIDIAN || top == Material.CRYING_OBSIDIAN) {
                    if (random.nextInt(4) == 0) {
                        int h = 2 + random.nextInt(4);
                        for (int dy = 1; dy <= h; dy++) {
                            region.setType(wx, y + dy, wz, Material.CRYING_OBSIDIAN);
                        }
                        region.setType(wx, y + h + 1, wz, Material.SOUL_LANTERN);
                    }
                }
                break;
            }
        }
    }
}
