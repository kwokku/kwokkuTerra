package com.kwokku.terra.structure;

import com.kwokku.terra.KwokkuTerraPlugin;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * v5.7.0 Ruined Nether Portal Overhaul:
 * - Detects vanilla Ruined Portals cleanly via obsidian + netherrack signature
 * - Builds ancient blackstone arches, hanging iron chains, soul lanterns, gilded blackstone accents,
 *   soul-fire braziers, and organic nether corruption spread
 * - STRICTLY PRESERVES every Ruined Portal chest & its original vanilla Nether loot table!
 */
public class RuinedPortalOverhaulManager {

    private final KwokkuTerraPlugin plugin;
    private final LootHelper lootHelper;

    public RuinedPortalOverhaulManager(KwokkuTerraPlugin plugin, LootHelper lootHelper) {
        this.plugin = plugin;
        this.lootHelper = lootHelper;
    }

    public void overhaulChunk(Chunk chunk, Random random) {
        if (!plugin.getPluginConfig().isOverhaulRuinedPortalsEnabled()) return;
        World world = chunk.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return;

        int baseX = chunk.getX() << 4;
        int baseZ = chunk.getZ() << 4;
        int minY = Math.max(world.getMinHeight() + 10, 48);
        int maxY = Math.min(world.getMaxHeight() - 20, 175);

        List<Block> obsidianBlocks = new ArrayList<>();
        int netherrackCount = 0;

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                for (int y = minY; y <= maxY; y++) {
                    Material m = world.getBlockAt(wx, y, wz).getType();
                    if (m == Material.OBSIDIAN || m == Material.CRYING_OBSIDIAN) {
                        obsidianBlocks.add(world.getBlockAt(wx, y, wz));
                    } else if (m == Material.NETHERRACK) {
                        netherrackCount++;
                    }
                }
            }
        }

        // Authentic vanilla Ruined Portal signature: cluster of obsidian + netherrack in Overworld
        if (obsidianBlocks.size() < 6 || netherrackCount < 5) return;

        // Compute portal center & floor Y
        int sumX = 0, sumZ = 0, minObsY = maxY, maxObsY = minY;
        for (Block b : obsidianBlocks) {
            sumX += b.getX();
            sumZ += b.getZ();
            if (b.getY() < minObsY) minObsY = b.getY();
            if (b.getY() > maxObsY) maxObsY = b.getY();
        }
        int cx = sumX / obsidianBlocks.size();
        int cz = sumZ / obsidianBlocks.size();
        int baseY = minObsY;

        // 1. FIRST: Locate & mark all chests around the ruined portal so vanilla loot is 100% preserved!
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                for (int dy = -4; dy <= 8; dy++) {
                    Block b = world.getBlockAt(cx + dx, baseY + dy, cz + dz);
                    if (b.getType() == Material.CHEST || b.getType() == Material.TRAPPED_CHEST) {
                        lootHelper.markVanillaPreserved(b);
                    }
                }
            }
        }

        // 2. Enhance portal frame with subtle crying obsidian & hanging chains/lanterns
        for (Block obs : obsidianBlocks) {
            if (obs.getType() == Material.OBSIDIAN && random.nextInt(5) == 0) {
                obs.setType(Material.CRYING_OBSIDIAN, false);
            }
            if (obs.getY() >= maxObsY - 1 && random.nextInt(3) == 0) {
                Block below = obs.getRelative(0, -1, 0);
                Block below2 = obs.getRelative(0, -2, 0);
                if (below.getType().isAir()) {
                    below.setType(Material.CHAIN, false);
                    if (below2.getType().isAir() && random.nextBoolean()) {
                        below2.setType(Material.SOUL_LANTERN, false);
                    }
                }
            }
        }

        // 3. Build 4 weathered Polished Blackstone Archway Pillars & Soul-Fire Braziers around the portal
        int[][] corners = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] c : corners) {
            int px = cx + c[0];
            int pz = cz + c[1];
            int groundY = findSafeGround(world, px, baseY, pz);
            if (groundY < minY) continue;

            int pillarH = 3 + random.nextInt(4);
            for (int dy = 1; dy <= pillarH; dy++) {
                Block target = world.getBlockAt(px, groundY + dy, pz);
                if (isProtectedBlock(target.getType())) break;
                Material mat = (dy == 1) ? Material.POLISHED_BLACKSTONE_BRICKS
                        : (dy == pillarH ? Material.CHISELED_POLISHED_BLACKSTONE
                        : (random.nextInt(4) == 0 ? Material.GILDED_BLACKSTONE : Material.CRACKED_POLISHED_BLACKSTONE_BRICKS));
                target.setType(mat, false);
            }
            Block cap = world.getBlockAt(px, groundY + pillarH + 1, pz);
            if (cap.getType().isAir()) {
                if (random.nextBoolean()) {
                    cap.setType(Material.SOUL_LANTERN, false);
                } else {
                    Block soil = world.getBlockAt(px, groundY + pillarH, pz);
                    if (!isProtectedBlock(soil.getType())) {
                        soil.setType(Material.SOUL_SOIL, false);
                        cap.setType(Material.SOUL_FIRE, false);
                    }
                }
            }
        }

        // 4. Organic Nether Corruption Rim (blackstone, crimson nylium, gilded blackstone, magma veins)
        int radius = 7;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > radius + (random.nextDouble() - 0.5) * 1.8) continue;
                int wx = cx + dx;
                int wz = cz + dz;
                int gy = findSafeGround(world, wx, baseY, wz);
                if (gy < minY) continue;

                Block g = world.getBlockAt(wx, gy, wz);
                Material cur = g.getType();
                if (isProtectedBlock(cur) || cur == Material.OBSIDIAN || cur == Material.CRYING_OBSIDIAN || cur == Material.GOLD_BLOCK) {
                    continue;
                }
                if (cur == Material.GRASS_BLOCK || cur == Material.DIRT || cur == Material.STONE || cur == Material.SAND || cur == Material.NETHERRACK) {
                    int roll = random.nextInt(100);
                    if (roll < 28) {
                        g.setType(Material.BLACKSTONE, false);
                    } else if (roll < 48) {
                        g.setType(Material.POLISHED_BLACKSTONE_BRICKS, false);
                    } else if (roll < 64) {
                        g.setType(Material.CRIMSON_NYLIUM, false);
                        Block above = g.getRelative(0, 1, 0);
                        if (above.getType().isAir() && random.nextInt(4) == 0) {
                            above.setType(random.nextBoolean() ? Material.CRIMSON_ROOTS : Material.CRIMSON_FUNGUS, false);
                        }
                    } else if (roll < 74) {
                        g.setType(Material.MAGMA_BLOCK, false);
                    } else if (roll < 80) {
                        g.setType(Material.GILDED_BLACKSTONE, false);
                    } else if (roll < 90) {
                        g.setType(Material.NETHERRACK, false);
                    }
                }
            }
        }
    }

    private int findSafeGround(World world, int x, int hintY, int z) {
        for (int dy = 4; dy >= -5; dy--) {
            int y = hintY + dy;
            if (y <= world.getMinHeight() + 5 || y >= world.getMaxHeight() - 6) continue;
            Material m = world.getBlockAt(x, y, z).getType();
            Material up = world.getBlockAt(x, y + 1, z).getType();
            if (m.isSolid() && !isProtectedBlock(m) && (up.isAir() || up == Material.SNOW || up == Material.SHORT_GRASS)) {
                return y;
            }
        }
        return -1;
    }

    private boolean isProtectedBlock(Material m) {
        return m == Material.CHEST || m == Material.TRAPPED_CHEST || m == Material.BARREL || m == Material.BEDROCK;
    }
}
