package com.kwokku.terra.atmosphere;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.config.PluginConfig;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class AtmosphereManager {

    private final KwokkuTerraPlugin plugin;
    private final Set<UUID> disabledPlayers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, CustomBiome> lastBiome = new ConcurrentHashMap<>();
    private BukkitTask task;

    public AtmosphereManager(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        if (!plugin.getPluginConfig().isAtmosphereEnabled()) return;
        int interval = plugin.getPluginConfig().getAtmosphereInterval();
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, interval);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public boolean toggleHud(UUID uuid) {
        if (disabledPlayers.contains(uuid)) {
            disabledPlayers.remove(uuid);
            return true;
        } else {
            disabledPlayers.add(uuid);
            return false;
        }
    }

    public boolean isEnabled(UUID uuid) {
        return !disabledPlayers.contains(uuid);
    }

    private void tick() {
        PluginConfig cfg = plugin.getPluginConfig();
        ThreadLocalRandom rand = ThreadLocalRandom.current();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (disabledPlayers.contains(player.getUniqueId())) continue;
            World world = player.getWorld();
            CustomBiome.DimensionType dim = plugin.getKwokkuDimension(world);
            if (dim == null) continue;

            Location loc = player.getLocation();
            CustomBiome current = BiomeSampler.sample(dim, world.getSeed(), loc.getBlockX(), loc.getBlockZ());

            CustomBiome previous = lastBiome.put(player.getUniqueId(), current);
            if (cfg.isBiomeToast() && previous != current) {
                String title = PluginConfig.color("&7✦ " + current.getDisplayName(cfg.isVi()) + " &7✦");
                try {
                    player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(title));
                } catch (Throwable ignored) {
                }
            }

            Particle particle = current.getParticle();
            int count = (loc.getBlockY() < 25 && dim == CustomBiome.DimensionType.OVERWORLD) ? 6 : 10;
            for (int i = 0; i < count; i++) {
                double px = loc.getX() + (rand.nextDouble() - 0.5) * 22.0;
                double py = loc.getY() + (rand.nextDouble() - 0.25) * 10.0;
                double pz = loc.getZ() + (rand.nextDouble() - 0.5) * 22.0;
                try {
                    player.spawnParticle(particle, px, py, pz, 1, 0.0, 0.02, 0.0, 0.01);
                } catch (Throwable ignored) {
                }
            }

            if (cfg.isAmbientSounds() && rand.nextInt(18) == 0) {
                try {
                    String soundKey = (loc.getBlockY() < 15 && dim == CustomBiome.DimensionType.OVERWORLD)
                            ? "ambient.cave" : current.getAmbientSoundKey();
                    player.playSound(loc, soundKey, SoundCategory.AMBIENT, 0.35f, 0.95f + rand.nextFloat() * 0.15f);
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
