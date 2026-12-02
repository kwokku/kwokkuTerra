package com.kwokku.terra.boss;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.WitherSkeleton;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MobAndBossManager implements Listener {

    public enum BossType {
        WEAK_OVERWORLD("weak_overworld", ChatColor.GREEN + "Forest Marauder (Boss Yếu)", BarColor.GREEN, 95.0, 8.0, false),
        STRONG_OVERWORLD("strong_overworld", ChatColor.DARK_GREEN + "" + ChatColor.BOLD + "Ancient Earth Titan (Boss Mạnh)", BarColor.GREEN, 280.0, 15.0, true),
        WEAK_NETHER("weak_nether", ChatColor.RED + "Ash Stalker (Boss Yếu)", BarColor.RED, 120.0, 11.0, false),
        STRONG_NETHER("strong_nether", ChatColor.DARK_RED + "" + ChatColor.BOLD + "Infernal Abyss Lord (Boss Mạnh)", BarColor.RED, 380.0, 19.0, true),
        WEAK_END("weak_end", ChatColor.LIGHT_PURPLE + "Void Sentinel (Boss Yếu)", BarColor.PURPLE, 140.0, 12.0, false),
        STRONG_END("strong_end", ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Void Sovereign (Boss Mạnh)", BarColor.PURPLE, 460.0, 22.0, true),
        MINE_OVERSEER("mine_overseer", ChatColor.GOLD + "" + ChatColor.BOLD + "Chúa Tể Hầm Mỏ Bỏ Hoang (Boss Mỏ)", BarColor.YELLOW, 320.0, 17.0, true);

        public final String id;
        public final String displayName;
        public final BarColor barColor;
        public final double maxHp;
        public final double damage;
        public final boolean strong;

        BossType(String id, String displayName, BarColor barColor, double maxHp, double damage, boolean strong) {
            this.id = id;
            this.displayName = displayName;
            this.barColor = barColor;
            this.maxHp = maxHp;
            this.damage = damage;
            this.strong = strong;
        }

        public static BossType byId(String id) {
            if (id == null) return null;
            for (BossType t : values()) {
                if (t.id.equalsIgnoreCase(id)) return t;
            }
            return null;
        }
    }

    private final KwokkuTerraPlugin plugin;
    private final NamespacedKey bossKey;
    private final NamespacedKey buffedKey;
    private final Map<UUID, BossBar> activeBars = new ConcurrentHashMap<>();
    private final Random random = new Random();
    private BukkitTask aiTask;
    private int tickCounter = 0;

    public MobAndBossManager(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
        this.bossKey = new NamespacedKey(plugin, "kwokku_boss_v569");
        this.buffedKey = new NamespacedKey(plugin, "kwokku_buffed_v569");
    }

    public void startTask() {
        this.aiTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickBosses, 20L, 20L);
    }

    public void shutdown() {
        if (aiTask != null) aiTask.cancel();
        for (BossBar bar : activeBars.values()) bar.removeAll();
        activeBars.clear();
    }

    @EventHandler
    public void onMobSpawn(CreatureSpawnEvent event) {
        if (!plugin.getPluginConfig().isStrengthenMobs()) return;
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) return;
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Monster)) return;
        if (entity.getPersistentDataContainer().has(bossKey, PersistentDataType.STRING)) return;
        if (entity.getPersistentDataContainer().has(buffedKey, PersistentDataType.BYTE)) return;

        World.Environment env = entity.getWorld().getEnvironment();
        double hpMult = switch (env) {
            case NETHER -> plugin.getPluginConfig().getNetherHpMult();
            case THE_END -> plugin.getPluginConfig().getEndHpMult();
            default -> plugin.getPluginConfig().getOverworldHpMult();
        };
        double dmgMult = (env == World.Environment.NORMAL) ? 1.20 : 1.38;

        CompatUtils.scaleAttribute(entity, "max_health", "generic.max_health", hpMult);
        CompatUtils.scaleAttribute(entity, "attack_damage", "generic.attack_damage", dmgMult);
        double newMax = CompatUtils.getAttributeValue(entity, "max_health", "generic.max_health", 20.0);
        entity.setHealth(Math.min(newMax, entity.getHealth() * hpMult));

        EntityEquipment eq = entity.getEquipment();
        if (eq != null) {
            if (env == World.Environment.NETHER && random.nextInt(4) == 0) {
                eq.setHelmet(new ItemStack(Material.GOLDEN_HELMET));
                if (entity instanceof WitherSkeleton) {
                    eq.setItemInMainHand(enchanted(Material.IRON_SWORD, Enchantment.FIRE_ASPECT, 1, Enchantment.SHARPNESS, 1));
                }
            } else if (env == World.Environment.NORMAL && entity instanceof Zombie && random.nextInt(6) == 0) {
                eq.setHelmet(new ItemStack(Material.LEATHER_HELMET));
                eq.setItemInMainHand(new ItemStack(Material.STONE_SWORD));
            }
        }

        entity.getPersistentDataContainer().set(buffedKey, PersistentDataType.BYTE, (byte) 1);
    }

    public LivingEntity spawnBoss(Location loc, BossType type) {
        if (loc == null || loc.getWorld() == null) return null;
        World world = loc.getWorld();

        LivingEntity boss;
        if (type == BossType.WEAK_OVERWORLD || type == BossType.STRONG_OVERWORLD) {
            boss = (LivingEntity) world.spawnEntity(loc, EntityType.ZOMBIE);
            EntityEquipment eq = boss.getEquipment();
            if (eq != null) {
                if (type.strong) {
                    eq.setHelmet(enchanted(Material.DIAMOND_HELMET, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                    eq.setChestplate(enchanted(Material.DIAMOND_CHESTPLATE, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                    eq.setLeggings(enchanted(Material.DIAMOND_LEGGINGS, Enchantment.PROTECTION, 2, Enchantment.UNBREAKING, 3));
                    eq.setBoots(enchanted(Material.DIAMOND_BOOTS, Enchantment.PROTECTION, 2, Enchantment.UNBREAKING, 3));
                    eq.setItemInMainHand(enchanted(Material.DIAMOND_AXE, Enchantment.SHARPNESS, 4, Enchantment.UNBREAKING, 3));
                } else {
                    eq.setHelmet(new ItemStack(Material.IRON_HELMET));
                    eq.setChestplate(new ItemStack(Material.CHAINMAIL_CHESTPLATE));
                    eq.setItemInMainHand(new ItemStack(Material.IRON_SWORD));
                }
                clearDrops(eq);
            }
        } else if (type == BossType.MINE_OVERSEER) {
            boss = (LivingEntity) world.spawnEntity(loc, EntityType.WITHER_SKELETON);
            EntityEquipment eq = boss.getEquipment();
            if (eq != null) {
                eq.setHelmet(enchanted(Material.GOLDEN_HELMET, Enchantment.PROTECTION, 4, Enchantment.UNBREAKING, 3));
                eq.setChestplate(enchanted(Material.NETHERITE_CHESTPLATE, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setLeggings(enchanted(Material.DIAMOND_LEGGINGS, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setBoots(enchanted(Material.DIAMOND_BOOTS, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setItemInMainHand(enchanted(Material.DIAMOND_PICKAXE, Enchantment.SHARPNESS, 5, Enchantment.EFFICIENCY, 4));
                clearDrops(eq);
            }
            boss.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false));
            boss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0, false, false));
        } else if (type == BossType.WEAK_NETHER || type == BossType.STRONG_NETHER) {
            boss = (LivingEntity) world.spawnEntity(loc, EntityType.WITHER_SKELETON);
            EntityEquipment eq = boss.getEquipment();
            if (eq != null) {
                if (type.strong) {
                    eq.setHelmet(enchanted(Material.NETHERITE_HELMET, Enchantment.PROTECTION, 3, Enchantment.FIRE_PROTECTION, 4));
                    eq.setChestplate(enchanted(Material.NETHERITE_CHESTPLATE, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                    eq.setLeggings(enchanted(Material.GOLDEN_LEGGINGS, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                    eq.setBoots(enchanted(Material.NETHERITE_BOOTS, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                    eq.setItemInMainHand(enchanted(Material.NETHERITE_SWORD, Enchantment.SHARPNESS, 4, Enchantment.FIRE_ASPECT, 2));
                } else {
                    eq.setHelmet(new ItemStack(Material.GOLDEN_HELMET));
                    eq.setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
                    eq.setItemInMainHand(new ItemStack(Material.GOLDEN_SWORD));
                }
                clearDrops(eq);
            }
            boss.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false));
        } else {
            boss = (LivingEntity) world.spawnEntity(loc, EntityType.ENDERMAN);
            if (boss instanceof Enderman em) {
                em.setCarriedBlock(Material.CRYING_OBSIDIAN.createBlockData());
            }
            boss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, type.strong ? 1 : 0, false, false));
            if (type.strong) {
                boss.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 0, false, false));
            }
        }

        boss.setCustomName(type.displayName);
        boss.setCustomNameVisible(true);
        boss.setRemoveWhenFarAway(false);

        CompatUtils.setAttribute(boss, "max_health", "generic.max_health", type.maxHp);
        CompatUtils.setAttribute(boss, "attack_damage", "generic.attack_damage", type.damage);
        CompatUtils.setAttribute(boss, "armor", "generic.armor", type.strong ? 12.0 : 4.0);
        boss.setHealth(type.maxHp);
        boss.getPersistentDataContainer().set(bossKey, PersistentDataType.STRING, type.id);

        BossBar bar = Bukkit.createBossBar(type.displayName, type.barColor, BarStyle.SEGMENTED_10);
        bar.setProgress(1.0);
        activeBars.put(boss.getUniqueId(), bar);

        world.playSound(loc, Sound.ENTITY_WITHER_SPAWN, type.strong ? 1.4f : 0.9f, type.strong ? 0.85f : 1.1f);
        if (type.strong) {
            world.spawnParticle(Particle.EXPLOSION_EMITTER, loc.clone().add(0, 1, 0), 1);
        }
        return boss;
    }

    public LivingEntity spawnCursedMiner(Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        World world = loc.getWorld();
        LivingEntity miner = (LivingEntity) world.spawnEntity(loc, random.nextBoolean() ? EntityType.ZOMBIE : EntityType.SKELETON);
        miner.setCustomName(ChatColor.GOLD + "Thợ Mỏ Bị Nguyền");
        miner.setCustomNameVisible(false);
        CompatUtils.setAttribute(miner, "max_health", "generic.max_health", 42.0);
        CompatUtils.setAttribute(miner, "attack_damage", "generic.attack_damage", 7.5);
        miner.setHealth(42.0);
        EntityEquipment eq = miner.getEquipment();
        if (eq != null) {
            eq.setHelmet(new ItemStack(Material.GOLDEN_HELMET));
            eq.setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
            eq.setItemInMainHand(enchanted(Material.IRON_PICKAXE, Enchantment.SHARPNESS, 2, Enchantment.EFFICIENCY, 3));
            eq.setHelmetDropChance(0.15f);
            eq.setChestplateDropChance(0.10f);
            eq.setItemInMainHandDropChance(0.25f);
        }
        miner.getPersistentDataContainer().set(buffedKey, PersistentDataType.BYTE, (byte) 1);
        return miner;
    }

    private void clearDrops(EntityEquipment eq) {
        eq.setItemInMainHandDropChance(0.0f);
        eq.setHelmetDropChance(0.0f);
        eq.setChestplateDropChance(0.0f);
        eq.setLeggingsDropChance(0.0f);
        eq.setBootsDropChance(0.0f);
    }

    private void tickBosses() {
        tickCounter++;
        Iterator<Map.Entry<UUID, BossBar>> it = activeBars.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, BossBar> entry = it.next();
            Entity ent = Bukkit.getEntity(entry.getKey());
            BossBar bar = entry.getValue();

            if (!(ent instanceof LivingEntity boss) || boss.isDead() || !boss.isValid()) {
                bar.removeAll();
                it.remove();
                continue;
            }

            double maxHp = CompatUtils.getAttributeValue(boss, "max_health", "generic.max_health", 100.0);
            bar.setProgress(Math.max(0.0, Math.min(1.0, boss.getHealth() / maxHp)));

            Location loc = boss.getLocation();
            for (Player p : boss.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(loc) <= 48.0 * 48.0) {
                    if (!bar.getPlayers().contains(p)) bar.addPlayer(p);
                } else {
                    if (bar.getPlayers().contains(p)) bar.removePlayer(p);
                }
            }

            if (tickCounter % 7 == 0) {
                String typeId = boss.getPersistentDataContainer().get(bossKey, PersistentDataType.STRING);
                BossType type = BossType.byId(typeId);
                if (type != null) triggerBossSkill(boss, type);
            }
        }
    }

    private void triggerBossSkill(LivingEntity boss, BossType type) {
        Location loc = boss.getLocation();
        World w = boss.getWorld();
        Player nearest = null;
        double bestDist = 18.0 * 18.0;
        for (Player p : w.getPlayers()) {
            double d = p.getLocation().distanceSquared(loc);
            if (d < bestDist) {
                bestDist = d;
                nearest = p;
            }
        }
        if (nearest == null) return;

        if (type == BossType.WEAK_OVERWORLD || type == BossType.STRONG_OVERWORLD) {
            w.spawnParticle(Particle.CLOUD, loc.clone().add(0, 0.5, 0), type.strong ? 25 : 10, 2.0, 0.3, 2.0, 0.06);
            double radius = type.strong ? 8.0 : 5.5;
            for (Player p : w.getPlayers()) {
                if (p.getLocation().distanceSquared(loc) <= radius * radius) {
                    Vector push = p.getLocation().toVector().subtract(loc.toVector()).normalize().multiply(type.strong ? 1.1 : 0.7).setY(type.strong ? 0.5 : 0.35);
                    p.setVelocity(push);
                    p.damage(type.strong ? 5.0 : 2.5, boss);
                }
            }
        } else if (type == BossType.MINE_OVERSEER) {
            boss = (LivingEntity) world.spawnEntity(loc, EntityType.WITHER_SKELETON);
            EntityEquipment eq = boss.getEquipment();
            if (eq != null) {
                eq.setHelmet(enchanted(Material.GOLDEN_HELMET, Enchantment.PROTECTION, 4, Enchantment.UNBREAKING, 3));
                eq.setChestplate(enchanted(Material.NETHERITE_CHESTPLATE, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setLeggings(enchanted(Material.DIAMOND_LEGGINGS, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setBoots(enchanted(Material.DIAMOND_BOOTS, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setItemInMainHand(enchanted(Material.DIAMOND_PICKAXE, Enchantment.SHARPNESS, 5, Enchantment.EFFICIENCY, 4));
                clearDrops(eq);
            }
            boss.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false));
            boss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0, false, false));
        } else if (type == BossType.MINE_OVERSEER) {
            // Cave-in shockwave + Cave Spider ambush
            w.spawnParticle(Particle.CLOUD, loc.clone().add(0, 0.8, 0), 30, 2.5, 0.6, 2.5, 0.08);
            w.playSound(loc, Sound.BLOCK_STONE_BREAK, 1.4f, 0.6f);
            for (Player p : w.getPlayers()) {
                if (p.getLocation().distanceSquared(loc) <= 10.0 * 10.0) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0));
                    p.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 100, 1));
                    p.damage(4.0, boss);
                }
            }
            if (random.nextInt(2) == 0) {
                w.spawnEntity(loc.clone().add(1.5, 0.2, 0), EntityType.CAVE_SPIDER);
                w.spawnEntity(loc.clone().add(-1.5, 0.2, 0), EntityType.SILVERFISH);
            }
        } else if (type == BossType.WEAK_NETHER || type == BossType.STRONG_NETHER) {
            w.spawnParticle(Particle.FLAME, loc.clone().add(0, 1, 0), type.strong ? 35 : 14, 2.5, 0.8, 2.5, 0.07);
            double radius = type.strong ? 10.0 : 6.0;
            for (Player p : w.getPlayers()) {
                if (p.getLocation().distanceSquared(loc) <= radius * radius) {
                    p.setFireTicks(type.strong ? 80 : 40);
                    if (type.strong) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 0));
                    }
                }
            }
        } else {
            w.spawnParticle(Particle.PORTAL, loc.clone().add(0, 1, 0), type.strong ? 40 : 16, 1.5, 1.2, 1.5, 0.15);
            Location behind = nearest.getLocation().clone().add(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            boss.teleport(behind);
            if (type.strong) {
                nearest.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 35, 1));
                nearest.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 50, 0));
            }
        }
    }

    @EventHandler
    public void onBossDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        String typeId = entity.getPersistentDataContainer().get(bossKey, PersistentDataType.STRING);
        if (typeId == null) return;

        BossBar bar = activeBars.remove(entity.getUniqueId());
        if (bar != null) bar.removeAll();

        BossType type = BossType.byId(typeId);
        if (type == null) return;

        event.setDroppedExp(event.getDroppedExp() + (type.strong ? 500 : 140));
        switch (type) {
            case WEAK_OVERWORLD -> {
                event.getDrops().add(new ItemStack(Material.IRON_INGOT, 6 + random.nextInt(6)));
                event.getDrops().add(new ItemStack(Material.EMERALD, 3 + random.nextInt(4)));
                event.getDrops().add(new ItemStack(Material.GOLDEN_APPLE, 1 + random.nextInt(2)));
            }
            case STRONG_OVERWORLD -> {
                event.getDrops().add(enchanted(Material.DIAMOND_SWORD, Enchantment.SHARPNESS, 4, Enchantment.UNBREAKING, 3));
                event.getDrops().add(new ItemStack(Material.DIAMOND, 6 + random.nextInt(5)));
                event.getDrops().add(new ItemStack(Material.GOLDEN_APPLE, 4));
            }
            case WEAK_NETHER -> {
                event.getDrops().add(new ItemStack(Material.GOLD_INGOT, 8 + random.nextInt(8)));
                event.getDrops().add(new ItemStack(Material.BLAZE_ROD, 2 + random.nextInt(3)));
                event.getDrops().add(new ItemStack(Material.NETHERITE_SCRAP, 1));
            }
            case STRONG_NETHER -> {
                event.getDrops().add(new ItemStack(Material.NETHERITE_SCRAP, 3 + random.nextInt(3)));
                event.getDrops().add(enchanted(Material.DIAMOND_AXE, Enchantment.SHARPNESS, 4, Enchantment.FIRE_ASPECT, 2));
                event.getDrops().add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
            }
            case WEAK_END -> {
                event.getDrops().add(new ItemStack(Material.ENDER_PEARL, 5 + random.nextInt(5)));
                event.getDrops().add(new ItemStack(Material.DIAMOND, 3 + random.nextInt(3)));
                event.getDrops().add(new ItemStack(Material.SHULKER_SHELL, 1));
            }
            case MINE_OVERSEER -> {
                event.getDrops().add(enchanted(Material.DIAMOND_PICKAXE, Enchantment.FORTUNE, 3, Enchantment.EFFICIENCY, 5));
                event.getDrops().add(new ItemStack(Material.DIAMOND, 8 + random.nextInt(8)));
                event.getDrops().add(new ItemStack(Material.GOLD_BLOCK, 2 + random.nextInt(3)));
                event.getDrops().add(new ItemStack(Material.NETHERITE_SCRAP, 1 + random.nextInt(2)));
                event.getDrops().add(new ItemStack(Material.GOLDEN_APPLE, 3 + random.nextInt(3)));
            }
            case STRONG_END -> {
                event.getDrops().add(new ItemStack(Material.NETHERITE_INGOT, 1));
                event.getDrops().add(new ItemStack(Material.SHULKER_SHELL, 4 + random.nextInt(3)));
                event.getDrops().add(enchanted(Material.DIAMOND_BOOTS, Enchantment.FEATHER_FALLING, 4, Enchantment.PROTECTION, 4));
                event.getDrops().add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
            }
        }
    }

    private ItemStack enchanted(Material mat, Enchantment e1, int l1, Enchantment e2, int l2) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.addEnchant(e1, l1, true);
            meta.addEnchant(e2, l2, true);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
