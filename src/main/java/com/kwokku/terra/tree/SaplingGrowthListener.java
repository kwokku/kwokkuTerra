package com.kwokku.terra.tree;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.StructureGrowEvent;

import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Ensures saplings and mushrooms grown naturally or via bone meal
 * produce custom kwokkuTerra trees matching world generation.
 */
public class SaplingGrowthListener implements Listener {

    private final KwokkuTerraPlugin plugin;
    private final Set<Long> growingCoords = new HashSet<>();

    public SaplingGrowthListener(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onStructureGrow(StructureGrowEvent event) {
        if (!plugin.getPluginConfig().isCustomSaplingGrowthEnabled()) return;
        if (!plugin.getPluginConfig().isDenseFractalTreesEnabled()) return;

        Location loc = event.getLocation();
        World world = loc.getWorld();
        if (world == null || world.getEnvironment() != World.Environment.NORMAL) return;

        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        long key = (((long) x & 0x3FFFFFFL) << 38) | (((long) z & 0x3FFFFFFL) << 12) | ((long) y & 0xFFFL);
        if (growingCoords.contains(key)) return;

        TreeType species = event.getSpecies();
        if (species == null) return;
        String spName = species.name().toUpperCase(Locale.ROOT);
        if (spName.contains("CHORUS") || spName.contains("CRIMSON") || spName.contains("WARPED")) return;

        event.setCancelled(true);
        growingCoords.add(key);

        boolean christmas = plugin.getPluginConfig().isChristmasModeEnabled();
        String bKey = CompatUtils.biomeKey(world.getBiome(x, y, z));
        Random rng = new Random(world.getSeed() ^ ((long) x * 73856093L) ^ ((long) z * 19349663L) ^ ((long) y * 83492791L));

        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                Block origin = world.getBlockAt(x, y, z);
                String matName = origin.getType().name();
                if (matName.endsWith("_SAPLING") || origin.getType() == Material.RED_MUSHROOM || origin.getType() == Material.BROWN_MUSHROOM) {
                    origin.setType(Material.AIR, false);
                }

                if (spName.contains("REDWOOD") || spName.contains("SPRUCE")) {
                    if (bKey.contains("SNOWY") && christmas) {
                        FractalTreeBuilder.buildChristmasSpruce(world, x, y, z, rng);
                    } else {
                        FractalTreeBuilder.buildGiantSpruce(world, x, y, z, rng);
                    }
                    return;
                }
                if (spName.contains("CHERRY")) {
                    FractalTreeBuilder.buildGiantSakura(world, x, y, z, rng);
                    return;
                }
                if (spName.contains("BIRCH")) {
                    FractalTreeBuilder.buildTallBirch(world, x, y, z, rng);
                    return;
                }
                if (spName.contains("JUNGLE") || spName.contains("COCOA")) {
                    FractalTreeBuilder.buildJungleCanopyTree(world, x, y, z, rng);
                    return;
                }
                if (spName.contains("ACACIA")) {
                    FractalTreeBuilder.buildSavannaAcacia(world, x, y, z, rng);
                    return;
                }
                if (spName.contains("MANGROVE")) {
                    FractalTreeBuilder.buildSwampWillow(world, x, y, z, rng);
                    return;
                }

                if (bKey.contains("SNOWY") && christmas) {
                    FractalTreeBuilder.buildChristmasSpruce(world, x, y, z, rng);
                } else if (bKey.contains("TAIGA") || bKey.contains("SNOWY")) {
                    FractalTreeBuilder.buildGiantSpruce(world, x, y, z, rng);
                } else if (bKey.contains("BIRCH")) {
                    FractalTreeBuilder.buildTallBirch(world, x, y, z, rng);
                } else if (bKey.contains("SAVANNA")) {
                    FractalTreeBuilder.buildSavannaAcacia(world, x, y, z, rng);
                } else if (bKey.contains("JUNGLE")) {
                    FractalTreeBuilder.buildJungleCanopyTree(world, x, y, z, rng);
                } else if (bKey.contains("SWAMP")) {
                    FractalTreeBuilder.buildSwampWillow(world, x, y, z, rng);
                } else {
                    FractalTreeBuilder.buildAncientOak(world, x, y, z, rng);
                }
            } finally {
                growingCoords.remove(key);
            }
        });
    }
}
