package com.kwokku.terra.command;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class KwokkuTerraCommand implements CommandExecutor, TabCompleter {

    private final KwokkuTerraPlugin plugin;

    public KwokkuTerraCommand(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("kwokkuterra.admin")) {
            sender.sendMessage(plugin.getPluginConfig().msg("no-permission"));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            plugin.getPluginConfig().reload();
            sender.sendMessage(plugin.getPluginConfig().msg("reloaded"));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("rebuildend")) {
            World endWorld = null;
            if (sender instanceof Player p && p.getWorld().getEnvironment() == World.Environment.THE_END) {
                endWorld = p.getWorld();
            } else {
                for (World w : Bukkit.getWorlds()) {
                    if (w.getEnvironment() == World.Environment.THE_END) {
                        endWorld = w;
                        break;
                    }
                }
            }
            if (endWorld == null) {
                sender.sendMessage(plugin.getPluginConfig().msg("not-end"));
                return true;
            }
            plugin.getEndArenaUpgrader().upgradeMainArena(endWorld, true);
            sender.sendMessage(plugin.getPluginConfig().msg("end-rebuilt"));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("spawnboss")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.getPluginConfig().msg("player-only"));
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(plugin.getPluginConfig().msg("boss-usage"));
                return true;
            }
            String worldKey = args[1].toLowerCase(Locale.ROOT);
            boolean weak = args.length >= 3 && args[2].equalsIgnoreCase("weak");

            MobAndBossManager.BossType type = switch (worldKey) {
                case "overworld", "earth" -> weak ? MobAndBossManager.BossType.WEAK_OVERWORLD : MobAndBossManager.BossType.STRONG_OVERWORLD;
                case "nether", "hell" -> weak ? MobAndBossManager.BossType.WEAK_NETHER : MobAndBossManager.BossType.STRONG_NETHER;
                case "end", "void" -> weak ? MobAndBossManager.BossType.WEAK_END : MobAndBossManager.BossType.STRONG_END;
                default -> null;
            };
            if (type == null) {
                sender.sendMessage(plugin.getPluginConfig().msg("boss-usage"));
                return true;
            }
            plugin.getMobAndBossManager().spawnBoss(player.getLocation().add(2, 0, 2), type);
            sender.sendMessage(plugin.getPluginConfig().msg("boss-spawned").replace("%boss%", type.displayName));
            return true;
        }
        sender.sendMessage(plugin.getPluginConfig().msg("info"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("info", "reload", "rebuildend", "spawnboss");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("spawnboss")) {
            return List.of("overworld", "nether", "end");
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("spawnboss")) {
            return List.of("weak", "strong");
        }
        return List.of();
    }
}
