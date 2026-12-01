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
        OVERWORLD_TITAN(
                "overworld_titan",
                ChatColor.DARK_GREEN + "" + ChatColor.BOLD + "Ancient Earth Titan",
                BarColor.GREEN,
                260.0,
                14.0
        ),
        NETHER_OVERLORD(
                "nether_overlord",
                ChatColor.DARK_RED + "" + ChatColor.BOLD + "Infernal Abyss Lord",
                BarColor.RED,
                340.0,
                18.0
        ),
        END_SOVEREIGN(
                "end_sovereign",
                ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Void Sovereign",
                BarColor.PURPLE,
                420.0,
                21.0
        );

        public final String id;
        public final String displayName;
        public final BarColor barColor;
        public final double maxHp;
        public final double damage;

        BossType(String id, String displayName, BarColor barColor, double maxHp, double damage) {
            this.id = id;
            this.displayName = displayName;
            this.barColor = barColor;
            this.maxHp = maxHp;
            this.damage = damage;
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
        this.bossKey = new NamespacedKey(plugin, "kwokku_boss");
        this.buffedKey = new NamespacedKey(plugin, "kwokku_buffed");
    }

    public void startTask() {
        this.aiTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickBosses, 20L, 20L);
    }

    public void shutdown() {
        if (aiTask != null) {
            aiTask.cancel();
        }
        for (BossBar bar : activeBars.values()) {
            bar.removeAll();
        }
        activeBars.clear();
    }

    /**
     * Tang suc manh quai thuong theo tung the gioi (Overworld / Nether / End)
     */
    @EventHandler
    public void onMobSpawn(CreatureSpawnEvent event) {
        if (!plugin.getPluginConfig().isStrengthenMobs()) return;
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) return;
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Monster)) return;
        if (entity.getPersistentDataContainer().has(bossKey, PersistentDataType.STRING)) return;
        if (entity.getPersistentDataContainer().has(buffedKey, PersistentDataType.BYTE)) return;

        World.Environment env = entity.getWorld().getEnvironment();
        double hpMult;
        double dmgMult;
        if (env == World.Environment.NETHER) {
            hpMult = plugin.getPluginConfig().getNetherHpMult();
            dmgMult = 1.35;
        } else if (env == World.Environment.THE_END) {
            hpMult = plugin.getPluginConfig().getEndHpMult();
            dmgMult = 1.45;
        } else {
            hpMult = plugin.getPluginConfig().getOverworldHpMult();
            dmgMult = 1.20;
        }

        CompatUtils.scaleAttribute(entity, "max_health", "generic.max_health", hpMult);
        CompatUtils.scaleAttribute(entity, "attack_damage", "generic.attack_damage", dmgMult);
        double newMax = CompatUtils.getAttributeValue(entity, "max_health", "generic.max_health", 20.0);
        entity.setHealth(Math.min(newMax, entity.getHealth() * hpMult));

        // Trang bi ngau nhien cho quai nguy hiem hon
        EntityEquipment eq = entity.getEquipment();
        if (eq != null) {
            if (env == World.Environment.NETHER && random.nextInt(4) == 0) {
                eq.setHelmet(new ItemStack(Material.GOLDEN_HELMET));
                eq.setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
                if (entity instanceof WitherSkeleton) {
                    eq.setItemInMainHand(enchanted(Material.DIAMOND_SWORD, Enchantment.FIRE_ASPECT, 1, Enchantment.SHARPNESS, 2));
                }
            } else if (env == World.Environment.NORMAL && entity instanceof Zombie && random.nextInt(6) == 0) {
                eq.setHelmet(new ItemStack(Material.IRON_HELMET));
                eq.setItemInMainHand(new ItemStack(Material.IRON_SWORD));
            }
        }

        entity.getPersistentDataContainer().set(buffedKey, PersistentDataType.BYTE, (byte) 1);
    }

    public LivingEntity spawnBoss(Location loc, BossType type) {
        if (loc == null || loc.getWorld() == null) return null;
        World world = loc.getWorld();

        LivingEntity boss;
        if (type == BossType.OVERWORLD_TITAN) {
            boss = (LivingEntity) world.spawnEntity(loc, EntityType.ZOMBIE);
            EntityEquipment eq = boss.getEquipment();
            if (eq != null) {
                eq.setHelmet(enchanted(Material.DIAMOND_HELMET, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setChestplate(enchanted(Material.DIAMOND_CHESTPLATE, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setLeggings(enchanted(Material.DIAMOND_LEGGINGS, Enchantment.PROTECTION, 2, Enchantment.UNBREAKING, 3));
                eq.setBoots(enchanted(Material.DIAMOND_BOOTS, Enchantment.PROTECTION, 2, Enchantment.UNBREAKING, 3));
                eq.setItemInMainHand(enchanted(Material.DIAMOND_AXE, Enchantment.SHARPNESS, 4, Enchantment.UNBREAKING, 3));
                eq.setItemInMainHandDropChance(0.0f);
                eq.setHelmetDropChance(0.0f);
                eq.setChestplateDropChance(0.0f);
                eq.setLeggingsDropChance(0.0f);
                eq.setBootsDropChance(0.0f);
            }
        } else if (type == BossType.NETHER_OVERLORD) {
            boss = (LivingEntity) world.spawnEntity(loc, EntityType.WITHER_SKELETON);
            EntityEquipment eq = boss.getEquipment();
            if (eq != null) {
                eq.setHelmet(enchanted(Material.NETHERITE_HELMET, Enchantment.PROTECTION, 3, Enchantment.FIRE_PROTECTION, 4));
                eq.setChestplate(enchanted(Material.NETHERITE_CHESTPLATE, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setLeggings(enchanted(Material.GOLDEN_LEGGINGS, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setBoots(enchanted(Material.NETHERITE_BOOTS, Enchantment.PROTECTION, 3, Enchantment.UNBREAKING, 3));
                eq.setItemInMainHand(enchanted(Material.NETHERITE_SWORD, Enchantment.SHARPNESS, 4, Enchantment.FIRE_ASPECT, 2));
                eq.setItemInMainHandDropChance(0.0f);
                eq.setHelmetDropChance(0.0f);
                eq.setChestplateDropChance(0.0f);
                eq.setLeggingsDropChance(0.0f);
                eq.setBootsDropChance(0.0f);
            }
            boss.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false));
        } else {
            boss = (LivingEntity) world.spawnEntity(loc, EntityType.ENDERMAN);
            if (boss instanceof Enderman em) {
                em.setCarriedBlock(Material.CRYING_OBSIDIAN.createBlockData());
            }
            boss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1, false, false));
            boss.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 0, false, false));
        }

        boss.setCustomName(type.displayName);
        boss.setCustomNameVisible(true);
        boss.setRemoveWhenFarAway(false);

        CompatUtils.setAttribute(boss, "max_health", "generic.max_health", type.maxHp);
        CompatUtils.setAttribute(boss, "attack_damage", "generic.attack_damage", type.damage);
        CompatUtils.setAttribute(boss, "armor", "generic.armor", 12.0);
        boss.setHealth(type.maxHp);

        boss.getPersistentDataContainer().set(bossKey, PersistentDataType.STRING, type.id);

        BossBar bar = Bukkit.createBossBar(type.displayName, type.barColor, BarStyle.SEGMENTED_10);
        bar.setProgress(1.0);
        activeBars.put(boss.getUniqueId(), bar);

        world.playSound(loc, Sound.ENTITY_WITHER_SPAWN, 1.4f, 0.85f);
        world.spawnParticle(Particle.EXPLOSION_EMITTER, loc.clone().add(0, 1, 0), 1);
        return boss;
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

            double maxHp = CompatUtils.getAttributeValue(boss, "max_health", "generic.max_health", 200.0);
            double progress = Math.max(0.0, Math.min(1.0, boss.getHealth() / maxHp));
            bar.setProgress(progress);

            Location loc = boss.getLocation();
            for (Player p : boss.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(loc) <= 48.0 * 48.0) {
                    if (!bar.getPlayers().contains(p)) bar.addPlayer(p);
                } else {
                    if (bar.getPlayers().contains(p)) bar.removePlayer(p);
                }
            }

            // Ky nang dac biet moi 6 giay
            if (tickCounter % 6 == 0) {
                String typeId = boss.getPersistentDataContainer().get(bossKey, PersistentDataType.STRING);
                BossType type = BossType.byId(typeId);
                if (type != null) {
                    triggerBossSkill(boss, type);
                }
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

        if (type == BossType.OVERWORLD_TITAN) {
            // Song xung kich hat vang nguoi choi gan
            w.spawnParticle(Particle.CLOUD, loc.clone().add(0, 0.5, 0), 25, 2.5, 0.4, 2.5, 0.08);
            w.playSound(loc, Sound.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.7f);
            for (Player p : w.getPlayers()) {
                if (p.getLocation().distanceSquared(loc) <= 8.0 * 8.0) {
                    Vector push = p.getLocation().toVector().subtract(loc.toVector()).normalize().multiply(1.1).setY(0.55);
                    p.setVelocity(push);
                    p.damage(5.0, boss);
                }
            }
        } else if (type == BossType.NETHER_OVERLORD) {
            // Vong lua dia nguc + hieu ung Wither
            w.spawnParticle(Particle.FLAME, loc.clone().add(0, 1, 0), 40, 3.0, 1.0, 3.0, 0.08);
            w.playSound(loc, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.75f);
            for (Player p : w.getPlayers()) {
                if (p.getLocation().distanceSquared(loc) <= 10.0 * 10.0) {
                    p.setFireTicks(80);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 0));
                }
            }
        } else if (type == BossType.END_SOVEREIGN) {
            // Dich chuyen ap sat + Levitation + Blindness nhe
            w.spawnParticle(Particle.PORTAL, loc.clone().add(0, 1, 0), 45, 1.5, 1.5, 1.5, 0.2);
            Location behind = nearest.getLocation().clone().add(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            boss.teleport(behind);
            w.playSound(behind, Sound.ENTITY_ENDERMAN_TELEPORT, 1.6f, 0.7f);
            nearest.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 40, 1));
            nearest.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0));
        }
    }

    @EventHandler
    public void onBossDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        String typeId = entity.getPersistentDataContainer().get(bossKey, PersistentDataType.STRING);
        if (typeId == null) return;

        BossBar bar = activeBars.remove(entity.getUniqueId());
        if (bar != null) {
            bar.removeAll();
        }

        BossType type = BossType.byId(typeId);
        if (type == null) return;

        event.setDroppedExp(event.getDroppedExp() + 450);
        if (type == BossType.OVERWORLD_TITAN) {
            event.getDrops().add(enchanted(Material.DIAMOND_SWORD, Enchantment.SHARPNESS, 4, Enchantment.UNBREAKING, 3));
            event.getDrops().add(new ItemStack(Material.DIAMOND, 6 + random.nextInt(5)));
            event.getDrops().add(new ItemStack(Material.GOLDEN_APPLE, 4));
        } else if (type == BossType.NETHER_OVERLORD) {
            event.getDrops().add(new ItemStack(Material.NETHERITE_SCRAP, 3 + random.nextInt(3)));
            event.getDrops().add(enchanted(Material.DIAMOND_AXE, Enchantment.SHARPNESS, 4, Enchantment.FIRE_ASPECT, 2));
            event.getDrops().add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
            event.getDrops().add(new ItemStack(Material.BLAZE_ROD, 8));
        } else if (type == BossType.END_SOVEREIGN) {
            event.getDrops().add(new ItemStack(Material.NETHERITE_INGOT, 1));
            event.getDrops().add(new ItemStack(Material.SHULKER_SHELL, 4 + random.nextInt(3)));
            event.getDrops().add(enchanted(Material.DIAMOND_BOOTS, Enchantment.FEATHER_FALLING, 4, Enchantment.PROTECTION, 4));
            event.getDrops().add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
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
