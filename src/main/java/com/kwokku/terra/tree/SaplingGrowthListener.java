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
        if (!isTreeSpecies(species)) return;

        // Cancel vanilla tree blocks and build custom tree 1 tick later so block state updates cleanly
        event.setCancelled(true);
        growingCoords.add(key);

        boolean christmas = plugin.getPluginConfig().isChristmasModeEnabled();
        String bKey = CompatUtils.biomeKey(world.getBiome(x, y, z));
        Random rng = new Random(world.getSeed() ^ ((long) x * 73856093L) ^ ((long) z * 19349663L) ^ ((long) y * 83492791L));

        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                Block origin = world.getBlockAt(x, y, z);
                if (origin.getType().name().endsWith("_SAPLING") || origin.getType() == Material.RED_MUSHROOM || origin.getType() == Material.BROWN_MUSHROOM) {
                    origin.setType(Material.AIR, false);
                }
                if (bKey.contains("SNOWY") && christmas && (species == TreeType.REDWOOD || species == TreeType.MEGA_REDWOOD || species == TreeType.SPRUCE)) {
                    FractalTreeBuilder.buildChristmasSpruce(world, x, y, z, rng);
                    return;
                }
                switch (species) {
                    case REDWOOD, MEGA_REDWOOD, SPRUCE -> FractalTreeBuilder.buildGiantSpruce(world, x, y, z, rng);
                    case BIRCH, TALL_BIRCH, MEGA_BIRCH -> FractalTreeBuilder.buildTallBirch(world, x, y, z, rng);
                    case JUNGLE, MEGA_JUNGLE, SMALL_JUNGLE, COCOA_TREE -> FractalTreeBuilder.buildJungleCanopyTree(world, x, y, z, rng);
                    case ACACIA -> FractalTreeBuilder.buildSavannaAcacia(world, x, y, z, rng);
                    case MANGROVE, TALL_MANGROVE -> FractalTreeBuilder.buildSwampWillow(world, x, y, z, rng);
                    default -> {
                        if (bKey.contains("TAIGA") || bKey.contains("SNOWY")) {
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
                    }
                }
            } finally {
                growingCoords.remove(key);
            }
        });
    }

    private boolean isTreeSpecies(TreeType t) {
        if (t == null) return false;
        return t != TreeType.CHORUS_PLANT && t != TreeType.CRIMSON_FUNGUS && t != TreeType.WARPED_FUNGUS;
    }
}
