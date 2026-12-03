package com.kwokku.terra.hud;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.biome.EarthClimate;
import com.kwokku.terra.util.CompatUtils;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BiomeHudManager implements Listener {

    private final KwokkuTerraPlugin plugin;
    private final Set<UUID> hudEnabled = ConcurrentHashMap.newKeySet();
    private BukkitTask task;

    public BiomeHudManager(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    public void startTask() {
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tickHud, 30L, 30L);
    }

    public void shutdown() {
        if (task != null) task.cancel();
        hudEnabled.clear();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        hudEnabled.remove(event.getPlayer().getUniqueId());
    }

    public boolean toggle(Player player) {
        UUID id = player.getUniqueId();
        if (hudEnabled.contains(id)) {
            hudEnabled.remove(id);
            return false;
        } else {
            hudEnabled.add(id);
            return true;
        }
    }

    public CustomBiome resolveCustomBiomeAt(Location loc) {
        World w = loc.getWorld();
        if (w == null) return null;
        int x = loc.getBlockX();
        int z = loc.getBlockZ();
        if (w.getEnvironment() == World.Environment.NETHER) {
            return BiomeSampler.sampleNether(w.getSeed(), x, z);
        }
        if (w.getEnvironment() == World.Environment.THE_END) {
            return BiomeSampler.sampleEnd(w.getSeed(), x, z);
        }
        if (plugin.getPluginConfig().isExoticBiomesEnabled()) {
            return BiomeSampler.sampleOverworldSafe(
                    w.getSeed(), x, z,
                    plugin.getPluginConfig().getSeaLevel(),
                    plugin.getPluginConfig().getBaseHeight(),
                    plugin.getPluginConfig().getMountainBoost(),
                    plugin.getPluginConfig().getDeepOceanDepth(),
                    plugin.getPluginConfig().isRiversEnabled(),
                    plugin.getPluginConfig().isClassicBiomesMerged(),
                    true,
                    plugin.getPluginConfig().getExoticBiomeRarity()
            );
        }
        return null;
    }

    private void tickHud() {
        boolean vi = plugin.getPluginConfig().isVietnamese();
        for (UUID id : hudEnabled) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || !p.isOnline()) continue;
            Location loc = p.getLocation();
            World w = p.getWorld();
            Biome biome = w.getBiome(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            String biomeName = CompatUtils.biomeKey(biome);

            CustomBiome custom = resolveCustomBiomeAt(loc);
            String actionText;
            Particle particle;

            if (custom != null) {
                actionText = custom.getDisplayName(vi)
                        + ChatColor.DARK_GRAY + " | "
                        + ChatColor.GRAY + "XYZ: " + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ();
                particle = custom.getParticle();
            } else {
                String exotic = plugin.getClassicBiomeCatalog().describeExoticTag(biome, 0.0, 0.0, loc.getY());
                actionText = ChatColor.AQUA + biomeName
                        + ChatColor.DARK_GRAY + " | "
                        + ChatColor.GOLD + exotic
                        + ChatColor.DARK_GRAY + " | "
                        + ChatColor.GRAY + "XYZ: " + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ();
                particle = switch (w.getEnvironment()) {
                    case NETHER -> Particle.FLAME;
                    case THE_END -> Particle.PORTAL;
                    default -> (biomeName.contains("OCEAN")) ? Particle.BUBBLE
                            : (biomeName.contains("SNOWY") ? Particle.SNOWFLAKE : Particle.HAPPY_VILLAGER);
                };
            }

            p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(actionText));
            try {
                w.spawnParticle(particle, loc.clone().add(0, 1.3, 0), 4, 1.8, 0.8, 1.8, 0.02);
            } catch (Exception ignored) {
            }
        }
    }
}
