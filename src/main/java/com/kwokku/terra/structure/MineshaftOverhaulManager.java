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
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Overhauls abandoned mineshafts with stealthy, professional traps & balanced risk-reward:
 * - Zero exposed TNT and zero mismatched stone plates on wood floors
 * - Camouflaged matching wood pressure plates tucked under cobwebs + TNT buried 2 blocks under solid flooring
 * - Booby-trapped chests (TRAPPED_CHEST) that trigger cave-ins / spider ambushes / poison clouds
 * - Realistic ore exposure (mostly Coal/Copper/Iron/Lapis, occasional Gold, rare deep Diamond)
 */
public class MineshaftOverhaulManager implements Listener {

    private final KwokkuTerraPlugin plugin;
    private final BlueprintLoader blueprintLoader;
    private final LootHelper lootHelper;
    private final MobAndBossManager bossManager;
    private final Random hazardRandom = new Random();
    private final Set<Long> sprungTrappedChests = new HashSet<>();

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
                        } else if (below.getType().isAir() && random.nextInt(16) == 0) {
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

        // 1. REALISTIC BALANCED ORE EXPOSURE (mostly iron/coal/copper/lapis, occasional gold, rare deep diamond)
        int avgY = !railSpots.isEmpty() ? railSpots.get(0).getY()
                : (!floorPlanks.isEmpty() ? floorPlanks.get(0).getY() : 10);
        for (int v = 0; v < 5; v++) {
            int ox = baseX + 2 + random.nextInt(12);
            int oy = Math.max(minY + 2, Math.min(maxY - 2, avgY + random.nextInt(11) - 5));
            int oz = baseZ + 2 + random.nextInt(12);
            int roll = random.nextInt(100);
            Material sOre, dOre;
            if (roll < 6 && oy < -8) {
                sOre = Material.DIAMOND_ORE;
                dOre = Material.DEEPSLATE_DIAMOND_ORE;
            } else if (roll < 20) {
                sOre = Material.GOLD_ORE;
                dOre = Material.DEEPSLATE_GOLD_ORE;
            } else if (roll < 52) {
                sOre = Material.IRON_ORE;
                dOre = Material.DEEPSLATE_IRON_ORE;
            } else if (roll < 74) {
                sOre = Material.COAL_ORE;
                dOre = Material.DEEPSLATE_COAL_ORE;
            } else if (roll < 88) {
                sOre = Material.COPPER_ORE;
                dOre = Material.DEEPSLATE_COPPER_ORE;
            } else {
                sOre = Material.LAPIS_ORE;
                dOre = Material.DEEPSLATE_LAPIS_ORE;
            }
            placeVein(world, ox, oy, oz, sOre, dOre, 4 + random.nextInt(3), random);
        }

        // 2. STEALTHY CAMOUFLAGED TRAPS & SCRAP-HEAVY SUPPLY CHESTS
        int trapsPlaced = 0;
        int chestsPlaced = 0;
        int spawnersPlaced = 0;

        for (Block floor : floorPlanks) {
            int fx = floor.getX();
            int fy = floor.getY();
            int fz = floor.getZ();
            Block above = world.getBlockAt(fx, fy + 1, fz);
            if (!above.getType().isAir()) continue;

            boolean deep = fy < 0;
            int roll = random.nextInt(100);

            if (roll < 2 && trapsPlaced < 2 && fy > minY + 4) {
                // STEALTH TRAP: Matching wood pressure plate hidden underneath a cobweb, with TNT buried 2 blocks down under solid stone!
                Block sub1 = world.getBlockAt(fx, fy - 1, fz);
                Block sub2 = world.getBlockAt(fx, fy - 2, fz);
                if (sub1.getType().isSolid() && sub2.getType().isSolid()) {
                    sub2.setType(Material.TNT, false);
                    sub1.setType(deep ? Material.DEEPSLATE : Material.STONE, false);
                    above.setType(deep ? Material.DARK_OAK_PRESSURE_PLATE : Material.SPRUCE_PRESSURE_PLATE, false);
                    Block headWeb = world.getBlockAt(fx, fy + 2, fz);
                    if (headWeb.getType().isAir()) {
                        headWeb.setType(Material.COBWEB, false);
                    }
                    trapsPlaced++;
                }
            } else if (roll < 5 && chestsPlaced < 1) {
                // 45% chance the corridor chest is a booby-trapped TRAPPED_CHEST (looks identical at a glance!)
                boolean trapped = random.nextInt(100) < 45;
                above.setType(trapped ? Material.TRAPPED_CHEST : (random.nextBoolean() ? Material.CHEST : Material.BARREL), false);
                lootHelper.populateContainerBlock(above, random, LootHelper.LootTier.MINESHAFT_STEALTH, false);
                chestsPlaced++;
            } else if (roll == 6 && spawnersPlaced < 1) {
                // Hidden spawner tucked in cobwebbed corner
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
                    spawner.setDelay(50);
                    spawner.update(true, false);
                }
                Block web = world.getBlockAt(fx, fy + 2, fz);
                if (web.getType().isAir()) web.setType(Material.COBWEB, false);
                spawnersPlaced++;
            }
        }

        // 3. DEEP ABANDONED MINE HALL (11x11 spacious chamber with stealth traps & balanced loot)
        if (plugin.getPluginConfig().isMineshaftVaultsEnabled() && avgY <= 20 && random.nextInt(9) == 0) {
            BlueprintLoader.Blueprint vault = blueprintLoader.get("ug_mine_vault");
            if (vault != null) {
                int vx = baseX + 8;
                int vz = baseZ + 8;
                int vy = Math.max(minY + 4, Math.min(18, avgY - 1));
                BlueprintStructurePlacer.placeBlueprint(
                        world, vx, vy, vz, vault, random,
                        lootHelper, LootHelper.LootTier.MINESHAFT_STEALTH,
                        bossManager, false, false, 0
                );
                if (plugin.getPluginConfig().isBossesEnabled() && plugin.getPluginConfig().isBossNaturalSpawn() && random.nextInt(4) == 0) {
                    bossManager.spawnBoss(new Location(world, vx + 0.5, vy + 2.2, vz + 0.5), MobAndBossManager.BossType.MINE_OVERSEER);
                }
            }
        }

        // 4. CURSED MINER GUARD PATROL
        if (!floorPlanks.isEmpty() && random.nextInt(2) == 0) {
            Block spawnFloor = floorPlanks.get(random.nextInt(floorPlanks.size()));
            Location spawnLoc = spawnFloor.getLocation().add(0.5, 1.1, 0.5);
            if (spawnFloor.getRelative(0, 1, 0).getType().isAir() && spawnFloor.getRelative(0, 2, 0).getType().isAir()) {
                bossManager.spawnCursedMiner(spawnLoc);
                if (avgY < 6 && plugin.getPluginConfig().isBossesEnabled()
                        && plugin.getPluginConfig().isBossNaturalSpawn()
                        && random.nextInt(14) == 0) {
                    bossManager.spawnBoss(spawnLoc, MobAndBossManager.BossType.MINE_OVERSEER);
                }
            }
        }
    }

    private void placeVein(World world, int sx, int sy, int sz, Material stoneOre, Material deepOre, int size, Random random) {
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
     * Stealth Trapped Chest Trigger: opening a TRAPPED_CHEST inside a mineshaft triggers
     * a realistic ambush (poison gas / cave-in / spider ambush / hidden delayed blast).
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpenTrappedMineChest(PlayerInteractEvent event) {
        if (!plugin.getPluginConfig().isMineshaftHazardsEnabled()) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.TRAPPED_CHEST) return;
        if (block.getWorld().getEnvironment() != World.Environment.NORMAL || block.getY() > 48) return;

        long key = (((long) block.getX() & 0x3FFFFFFL) << 38) | (((long) block.getZ() & 0x3FFFFFFL) << 12) | ((long) block.getY() & 0xFFFL);
        if (!sprungTrappedChests.add(key)) return;
        if (sprungTrappedChests.size() > 2000) sprungTrappedChests.clear();

        Player player = event.getPlayer();
        World world = block.getWorld();
        Location loc = block.getLocation().add(0.5, 0.5, 0.5);

        int trap = hazardRandom.nextInt(3);
        if (trap == 0) {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.DARK_RED + "" + ChatColor.BOLD + "BẪY RƯƠNG! Khí độc & sập trần đang kích hoạt!"));
            world.playSound(loc, Sound.BLOCK_TRIPWIRE_CLICK_ON, 1.4f, 0.7f);
            player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 100, 0));
            player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 80, 0));
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Block roof = world.getBlockAt(block.getX() + dx, block.getY() + 3, block.getZ() + dz);
                    if (roof.getType().isAir() && hazardRandom.nextBoolean()) {
                        roof.setType(Material.GRAVEL, true);
                    }
                }
            }
        } else if (trap == 1) {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.GOLD + "" + ChatColor.BOLD + "PHỤC KÍCH! Rương bị cài bẫy gọi nhện hang!"));
            world.playSound(loc, Sound.BLOCK_TRIPWIRE_CLICK_ON, 1.4f, 0.9f);
            world.spawnEntity(loc.clone().add(1, 0.5, 0), EntityType.CAVE_SPIDER);
            world.spawnEntity(loc.clone().add(-1, 0.5, 0), EntityType.CAVE_SPIDER);
        } else {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.RED + "" + ChatColor.BOLD + "CẠCH! Kíp nổ ẩn dưới rương vừa được châm!"));
            world.playSound(loc, Sound.ENTITY_TNT_PRIMED, 1.4f, 0.9f);
            TNTPrimed tnt = world.spawn(loc.clone().add(0, -1.0, 0), TNTPrimed.class);
            tnt.setFuseTicks(55);
        }
    }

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

        if (hazardRandom.nextDouble() >= 0.20) return;

        Player player = event.getPlayer();
        Location loc = block.getLocation().add(0.5, 0.5, 0.5);
        int hazardType = hazardRandom.nextInt(3);

        if (hazardType == 0) {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.RED + "" + ChatColor.BOLD + "CẢNH BÁO! Hầm mỏ rung chuyển sập trần!"));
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
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.GOLD + "" + ChatColor.BOLD + "NGUY HIỂM! Quái vật chui ra từ kẽ đá!"));
            world.playSound(loc, Sound.AMBIENT_CAVE, 1.2f, 0.8f);
            if (hazardRandom.nextBoolean()) {
                world.spawnEntity(loc, EntityType.CAVE_SPIDER);
                world.spawnEntity(loc, EntityType.CAVE_SPIDER);
            } else {
                world.spawnEntity(loc, EntityType.SILVERFISH);
                world.spawnEntity(loc, EntityType.SILVERFISH);
            }
        } else {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent(ChatColor.DARK_RED + "" + ChatColor.BOLD + "CHẠY NGAY! Chạm phải thuốc nổ cũ trong mỏ!"));
            world.playSound(loc, Sound.ENTITY_TNT_PRIMED, 1.4f, 1.0f);
            TNTPrimed tnt = world.spawn(loc, TNTPrimed.class);
            tnt.setFuseTicks(55);
        }
    }

    private boolean isHighValueMineBlock(Material m) {
        return m == Material.DIAMOND_ORE || m == Material.DEEPSLATE_DIAMOND_ORE
                || m == Material.GOLD_ORE || m == Material.DEEPSLATE_GOLD_ORE
                || m == Material.EMERALD_ORE || m == Material.DEEPSLATE_EMERALD_ORE
                || m == Material.IRON_ORE || m == Material.DEEPSLATE_IRON_ORE;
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
