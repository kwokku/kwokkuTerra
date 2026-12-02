package com.kwokku.terra.structure;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.boss.MobAndBossManager;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Overhauls abandoned mineshafts into High-Risk, High-Reward zones:
 * - Rich exposed ore veins, raw gold/iron stockpiles, rich miner chests & deep treasure vaults
 * - Deadly TNT pressure-plate traps, lava floor breaches, spider/silverfish spawners,
 *   Cursed Miner guards, Mine Overseer boss, and unstable cave-in hazards when mining deep ores.
 */
public class MineshaftOverhaulManager implements Listener {

    private final KwokkuTerraPlugin plugin;
    private final BlueprintLoader blueprintLoader;
    private final LootHelper lootHelper;
    private final MobAndBossManager bossManager;
    private final Random hazardRandom = new Random();

    public MineshaftOverhaulManager(KwokkuTerraPlugin plugin, BlueprintLoader blueprintLoader,
                                    LootHelper lootHelper, MobAndBossManager bossManager) {
        this.plugin = plugin;
        this.blueprintLoader = blueprintLoader;
        this.lootHelper = lootHelper;
        this.bossManager = bossManager;
    }

    public void overhaulChunk(Chunk chunk, Random random) {
        if (!plugin.getPluginConfig().isOverhaulMineshaftsEnabled()) return;
        World world = chunk.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return;

        int minY = world.getMinHeight() + 8;
        int maxY = 52;
        int baseX = chunk.getX() << 4;
        int baseZ = chunk.getZ() << 4;

        List<Block> railSpots = new ArrayList<>();
        List<Block> floorPlanks = new ArrayList<>();
        int mineshaftBlocks = 0;

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                for (int y = minY; y <= maxY; y++) {
                    Block b = world.getBlockAt(wx, y, wz);
                    Material m = b.getType();

                    if (m == Material.OAK_PLANKS || m == Material.DARK_OAK_PLANKS) {
                        mineshaftBlocks++;
                        boolean deep = y < 0;
                        b.setType(deep ? Material.DARK_OAK_PLANKS : Material.SPRUCE_PLANKS, false);

                        Block above = world.getBlockAt(wx, y + 1, wz);
                        Block below = world.getBlockAt(wx, y - 1, wz);
                        if (above.getType().isAir()) {
                            floorPlanks.add(b);
                        } else if (below.getType().isAir() && random.nextInt(14) == 0) {
                            // Atmospheric hanging lantern under overhead support beam
                            below.setType(deep ? Material.SOUL_LANTERN : Material.LANTERN, false);
                        }
                    } else if (m == Material.OAK_FENCE || m == Material.DARK_OAK_FENCE) {
                        mineshaftBlocks++;
                        b.setType(y < 0 ? Material.DARK_OAK_FENCE : Material.SPRUCE_FENCE, false);
                    } else if (m == Material.RAIL) {
                        mineshaftBlocks++;
                        railSpots.add(b);
                    }
                }
            }
        }

        if (mineshaftBlocks < 10) return;

        // 1. RICHNESS: Exposed massive ore veins hugging the mineshaft elevation
        int avgY = !railSpots.isEmpty() ? railSpots.get(0).getY()
                : (!floorPlanks.isEmpty() ? floorPlanks.get(0).getY() : 10);
        for (int v = 0; v < 8; v++) {
            int ox = baseX + 2 + random.nextInt(12);
            int oy = Math.max(minY + 2, Math.min(maxY - 2, avgY + random.nextInt(13) - 6));
            int oz = baseZ + 2 + random.nextInt(12);
            int roll = random.nextInt(100);
            Material sOre, dOre;
            if (roll < 22) {
                sOre = Material.DIAMOND_ORE;
                dOre = Material.DEEPSLATE_DIAMOND_ORE;
            } else if (roll < 48) {
                sOre = Material.GOLD_ORE;
                dOre = Material.DEEPSLATE_GOLD_ORE;
            } else if (roll < 72) {
                sOre = Material.IRON_ORE;
                dOre = Material.DEEPSLATE_IRON_ORE;
            } else if (roll < 86) {
                sOre = Material.EMERALD_ORE;
                dOre = Material.DEEPSLATE_EMERALD_ORE;
            } else {
                sOre = Material.LAPIS_ORE;
                dOre = Material.DEEPSLATE_LAPIS_ORE;
            }
            placeRichVein(world, ox, oy, oz, sOre, dOre, 6 + random.nextInt(4), random);
        }

        // 2. ORE STOCKPILES + RICH SUPPLY CHESTS + TRAPS along corridors
        int trapsPlaced = 0;
        int chestsPlaced = 0;
        int spawnersPlaced = 0;
        int stockpilesPlaced = 0;

        for (Block floor : floorPlanks) {
            int fx = floor.getX();
            int fy = floor.getY();
            int fz = floor.getZ();
            Block above = world.getBlockAt(fx, fy + 1, fz);
            if (!above.getType().isAir()) continue;

            int roll = random.nextInt(100);
            if (roll < 4 && trapsPlaced < 3 && fy > minY + 3) {
                // Lethal TNT pressure-plate trap hidden in the mineshaft walkway
                Block under = world.getBlockAt(fx, fy - 1, fz);
                if (under.getType().isSolid() || under.getType().isAir()) {
                    under.setType(Material.TNT, false);
                    floor.setType(fy < 0 ? Material.DEEPSLATE : Material.STONE, false);
                    above.setType(Material.STONE_PRESSURE_PLATE, false);
                    trapsPlaced++;
                }
            } else if (roll < 8 && chestsPlaced < 2) {
                // Rich miner supply chest / barrel
                above.setType(random.nextBoolean() ? Material.CHEST : Material.BARREL, false);
                lootHelper.populateContainerBlock(above, random, LootHelper.LootTier.MINESHAFT_RICH, false);
                chestsPlaced++;
            } else if (roll < 13 && stockpilesPlaced < 3) {
                // Valuable raw ore block stockpile beside path (bait & reward)
                Material pile = switch (random.nextInt(5)) {
                    case 0 -> Material.RAW_GOLD_BLOCK;
                    case 1 -> Material.RAW_IRON_BLOCK;
                    case 2 -> Material.RAW_COPPER_BLOCK;
                    case 3 -> Material.COAL_BLOCK;
                    default -> (fy < 0 && random.nextInt(4) == 0) ? Material.DIAMOND_BLOCK : Material.GOLD_ORE;
                };
                above.setType(pile, false);
                // Sometimes rig raw gold / diamond stockpile with TNT underneath!
                if ((pile == Material.RAW_GOLD_BLOCK || pile == Material.DIAMOND_BLOCK) && random.nextInt(3) == 0) {
                    world.getBlockAt(fx, fy - 1, fz).setType(Material.TNT, false);
                }
                stockpilesPlaced++;
            } else if (roll < 15 && spawnersPlaced < 1) {
                // Dangerous hostile spawner nest wrapped in cobwebs
                above.setType(Material.SPAWNER, false);
                BlockState st = above.getState();
                if (st instanceof CreatureSpawner spawner) {
                    EntityType mob = switch (random.nextInt(4)) {
                        case 0 -> EntityType.CAVE_SPIDER;
                        case 1 -> EntityType.SKELETON;
                        case 2 -> EntityType.SILVERFISH;
                        default -> EntityType.ZOMBIE;
                    };
                    spawner.setSpawnedType(mob);
                    spawner.setDelay(40);
                    spawner.update(true, false);
                }
                Block web = world.getBlockAt(fx, fy + 2, fz);
                if (web.getType().isAir()) web.setType(Material.COBWEB, false);
                spawnersPlaced++;
            } else if (roll == 16 && fy < 16) {
                // Lava / magma floor hazard breach
                floor.setType(random.nextBoolean() ? Material.MAGMA_BLOCK : Material.LAVA, false);
            }
        }

        // 3. DEEP ABANDONED MINE TREASURE VAULT (rare fortified room with massive loot & traps)
        if (plugin.getPluginConfig().isMineshaftVaultsEnabled() && avgY <= 24 && random.nextInt(7) == 0) {
            BlueprintLoader.Blueprint vault = blueprintLoader.get("ug_mine_vault");
            if (vault != null) {
                int vx = baseX + 8;
                int vz = baseZ + 8;
                int vy = Math.max(minY + 4, Math.min(20, avgY));
                BlueprintStructurePlacer.placeBlueprint(
                        world, vx, vy, vz, vault, random,
                        lootHelper, LootHelper.LootTier.MINESHAFT_RICH,
                        bossManager, false, false, 0
                );
                if (plugin.getPluginConfig().isBossesEnabled() && plugin.getPluginConfig().isBossNaturalSpawn() && random.nextInt(3) == 0) {
                    bossManager.spawnBoss(new Location(world, vx + 0.5, vy + 1.5, vz + 0.5), MobAndBossManager.BossType.MINE_OVERSEER);
                }
            }
        }

        // 4. CURSED MINER PATROL & OCCASIONAL BOSS IN DEEP MINESHAFTS
        if (!floorPlanks.isEmpty()) {
            Block spawnFloor = floorPlanks.get(random.nextInt(floorPlanks.size()));
            Location spawnLoc = spawnFloor.getLocation().add(0.5, 1.1, 0.5);
            if (spawnFloor.getRelative(0, 1, 0).getType().isAir() && spawnFloor.getRelative(0, 2, 0).getType().isAir()) {
                int guards = 1 + random.nextInt(2);
                for (int g = 0; g < guards; g++) {
                    bossManager.spawnCursedMiner(spawnLoc);
                }
                if (avgY < 10 && plugin.getPluginConfig().isBossesEnabled()
                        && plugin.getPluginConfig().isBossNaturalSpawn()
                        && random.nextInt(12) == 0) {
                    bossManager.spawnBoss(spawnLoc, MobAndBossManager.BossType.MINE_OVERSEER);
                }
            }
        }
    }

    private void placeRichVein(World world, int sx, int sy, int sz, Material stoneOre, Material deepOre, int size, Random random) {
        int x = sx, y = sy, z = sz;
        int minY = world.getMinHeight() + 5;
        int maxY = world.getMaxHeight() - 10;
        for (int i = 0; i < size; i++) {
            if (y > minY && y < maxY) {
                Block b = world.getBlockAt(x, y, z);
                Material cur = b.getType();
                if (cur == Material.STONE || cur == Material.ANDESITE || cur == Material.GRANITE || cur == Material.DIORITE) {
                    b.setType(stoneOre, false);
                } else if (cur == Material.DEEPSLATE || cur == Material.TUFF) {
                    b.setType(deepOre, false);
                }
            }
            x += random.nextInt(3) - 1;
            y += random.nextInt(3) - 1;
            z += random.nextInt(3) - 1;
        }
    }

    /**
     * Interactive Mineshaft Danger:
     * Mining high-value ores/stockpiles inside deep abandoned mineshafts can trigger
     * cave-ins, spider/silverfish ambushes, or unstable blasting charges!
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMineRichOre(BlockBreakEvent event) {
        if (!plugin.getPluginConfig().isMineshaftHazardsEnabled()) return;
        Block block = event.getBlock();
        World world = block.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) return;
        if (block.getY() > 44) return;

        Material m = block.getType();
        if (!isHighValueMineBlock(m)) return;
        if (!isInsideMineshaft(block)) return;

        // 22% chance to trigger a dangerous mineshaft hazard
        if (hazardRandom.nextDouble() >= 0.22) return;

        Player player = event.getPlayer();
        Location loc = block.getLocation().add(0.5, 0.5, 0.5);
        int hazardType = hazardRandom.nextInt(3);

        if (hazardType == 0) {
            // Cave-in rumble: falling gravel + darkness + mining fatigue
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.RED + "" + ChatColor.BOLD + "CẢNH BÁO! Hầm mỏ đang rung chuyển sập trần!"));
            world.playSound(loc, Sound.BLOCK_STONE_BREAK, 1.5f, 0.5f);
            player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 70, 0));
            player.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 80, 0));
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Block roof = world.getBlockAt(block.getX() + dx, block.getY() + 3, block.getZ() + dz);
                    if (roof.getType().isAir() && hazardRandom.nextBoolean()) {
                        roof.setType(Material.GRAVEL, true);
                    }
                }
            }
        } else if (hazardType == 1) {
            // Ambush from inside the ore vein
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.GOLD + "" + ChatColor.BOLD + "NGUY HIỂM! Quái vật chui ra từ mạch quặng!"));
            world.playSound(loc, Sound.AMBIENT_CAVE, 1.2f, 0.8f);
            if (hazardRandom.nextBoolean()) {
                world.spawnEntity(loc, EntityType.CAVE_SPIDER);
                world.spawnEntity(loc, EntityType.CAVE_SPIDER);
            } else {
                world.spawnEntity(loc, EntityType.SILVERFISH);
                world.spawnEntity(loc, EntityType.SILVERFISH);
                world.spawnEntity(loc, EntityType.SILVERFISH);
            }
        } else {
            // Unstable old mining dynamite (2.5s fuse so attentive players can dodge!)
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.DARK_RED + "" + ChatColor.BOLD + "CHẠY NGAY! Chạm phải thuốc nổ bỏ quên trong mỏ!"));
            world.playSound(loc, Sound.ENTITY_TNT_PRIMED, 1.4f, 1.0f);
            TNTPrimed tnt = world.spawn(loc, TNTPrimed.class);
            tnt.setFuseTicks(50);
        }
    }

    private boolean isHighValueMineBlock(Material m) {
        return m == Material.DIAMOND_ORE || m == Material.DEEPSLATE_DIAMOND_ORE
                || m == Material.GOLD_ORE || m == Material.DEEPSLATE_GOLD_ORE
                || m == Material.EMERALD_ORE || m == Material.DEEPSLATE_EMERALD_ORE
                || m == Material.RAW_GOLD_BLOCK || m == Material.RAW_IRON_BLOCK
                || m == Material.DIAMOND_BLOCK;
    }

    private boolean isInsideMineshaft(Block center) {
        World w = center.getWorld();
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();
        for (int dx = -5; dx <= 5; dx += 2) {
            for (int dy = -3; dy <= 3; dy += 2) {
                for (int dz = -5; dz <= 5; dz += 2) {
                    Material m = w.getBlockAt(cx + dx, cy + dy, cz + dz).getType();
                    if (m == Material.RAIL || m == Material.COBWEB
                            || m == Material.SPRUCE_FENCE || m == Material.DARK_OAK_FENCE
                            || m == Material.OAK_FENCE) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
