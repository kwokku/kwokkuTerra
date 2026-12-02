package com.kwokku.terra.command;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.boss.MobAndBossManager;
import org.bukkit.ChatColor;
import com.kwokku.terra.generator.EndGenerator;
import com.kwokku.terra.generator.NetherGenerator;
import com.kwokku.terra.generator.OverworldGenerator;
import com.kwokku.terra.util.CompatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Biome;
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
        String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("info") || sub.equals("biome") || sub.equals("locate") || sub.equals("hud")) {
            if (!sender.hasPermission("kwokkuterra.use") && !sender.hasPermission("kwokkuterra.admin")) {
                sender.sendMessage(plugin.getPluginConfig().msg("no-permission"));
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.getPluginConfig().msg("player-only"));
                return true;
            }
            Location loc = player.getLocation();
            World w = player.getWorld();
            Biome biome = w.getBiome(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            String biomeName = CompatUtils.biomeKey(biome);
            String exotic = plugin.getClassicBiomeCatalog().describeExoticTag(biome, 0.0, 0.0, loc.getY());

            if (sub.equals("info")) {
                sender.sendMessage(plugin.getPluginConfig().msg("info")
                        .replace("%world%", w.getName())
                        .replace("%x%", String.valueOf(loc.getBlockX()))
                        .replace("%y%", String.valueOf(loc.getBlockY()))
                        .replace("%z%", String.valueOf(loc.getBlockZ()))
                        .replace("%biome%", biomeName));
                return true;
            }
            if (sub.equals("biome")) {
                CustomBiome custom = plugin.getBiomeHudManager().resolveCustomBiomeAt(loc);
                if (custom != null) {
                    boolean vi = plugin.getPluginConfig().isVietnamese();
                    sender.sendMessage(custom.getDisplayName(vi) + ChatColor.GRAY + " (" + custom.name() + "): " + ChatColor.WHITE + custom.getDescription(vi));
                } else {
                    sender.sendMessage(plugin.getPluginConfig().msg("biome-desc")
                            .replace("%biome%", biomeName)
                            .replace("%exotic%", exotic));
                }
                return true;
            }
            if (sub.equals("hud")) {
                boolean now = plugin.getBiomeHudManager().toggle(player);
                sender.sendMessage(plugin.getPluginConfig().msg("hud-toggled")
                        .replace("%state%", now ? "ON" : "OFF"));
                return true;
            }
            if (sub.equals("locate")) {
                if (args.length < 2) {
                    sender.sendMessage(plugin.getPluginConfig().msg("locate-usage"));
                    return true;
                }
                String target = args[1].toLowerCase(Locale.ROOT);
                if (target.equals("sanctum")) {
                    int tx = 0, tz = 0;
                    int ty = w.getHighestBlockYAt(tx, tz) + 1;
                    int dist = (int) Math.round(Math.hypot(loc.getX() - tx, loc.getZ() - tz));
                    sender.sendMessage(plugin.getPluginConfig().msg("locate-found")
                            .replace("%target%", "Sanctum (0, ~, 0)")
                            .replace("%x%", String.valueOf(tx))
                            .replace("%y%", String.valueOf(ty))
                            .replace("%z%", String.valueOf(tz))
                            .replace("%dist%", String.valueOf(dist)));
                    return true;
                }
                if (target.equals("biome")) {
                    if (args.length >= 3) {
                        CustomBiome wanted = CustomBiome.matchById(args[2]);
                        if (wanted != null) {
                            Location found = findCustomBiome(player, wanted);
                            if (found != null) {
                                int tx = found.getBlockX(), ty = found.getBlockY(), tz = found.getBlockZ();
                                int dist = (int) Math.round(Math.hypot(loc.getX() - tx, loc.getZ() - tz));
                                boolean vi = plugin.getPluginConfig().isVietnamese();
                                sender.sendMessage(plugin.getPluginConfig().msg("locate-found")
                                        .replace("%target%", wanted.getDisplayName(vi))
                                        .replace("%x%", String.valueOf(tx))
                                        .replace("%y%", String.valueOf(ty))
                                        .replace("%z%", String.valueOf(tz))
                                        .replace("%dist%", String.valueOf(dist)));
                                return true;
                            }
                        }
                    }
                    Location found = findDifferentBiome(player, biome);
                    int tx = found.getBlockX(), ty = found.getBlockY(), tz = found.getBlockZ();
                    int dist = (int) Math.round(loc.distance(found));
                    sender.sendMessage(plugin.getPluginConfig().msg("locate-found")
                            .replace("%target%", CompatUtils.biomeKey(w.getBiome(tx, ty, tz)))
                            .replace("%x%", String.valueOf(tx))
                            .replace("%y%", String.valueOf(ty))
                            .replace("%z%", String.valueOf(tz))
                            .replace("%dist%", String.valueOf(dist)));
                    return true;
                }
                sender.sendMessage(plugin.getPluginConfig().msg("locate-usage"));
                return true;
            }
        }

        if (!sender.hasPermission("kwokkuterra.admin")) {
            sender.sendMessage(plugin.getPluginConfig().msg("no-permission"));
            return true;
        }

        if (sub.equals("reload")) {
            plugin.getPluginConfig().reload();
            plugin.getBlueprintLoader().loadAll();
            sender.sendMessage(plugin.getPluginConfig().msg("reloaded"));
            return true;
        }

        if (sub.equals("lang")) {
            if (args.length < 2) {
                sender.sendMessage(plugin.getPluginConfig().msg("lang-usage"));
                return true;
            }
            String code = args[1].toLowerCase(Locale.ROOT);
            if (!code.equals("en") && !code.equals("vi")) {
                sender.sendMessage(plugin.getPluginConfig().msg("lang-usage"));
                return true;
            }
            plugin.getPluginConfig().setLanguage(code);
            sender.sendMessage(plugin.getPluginConfig().msg("lang-changed").replace("%lang%", code));
            return true;
        }

        if (sub.equals("tp")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.getPluginConfig().msg("player-only"));
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(plugin.getPluginConfig().msg("tp-usage"));
                return true;
            }
            World targetWorld = Bukkit.getWorld(args[1]);
            if (targetWorld == null) {
                sender.sendMessage(plugin.getPluginConfig().msg("tp-missing").replace("%world%", args[1]));
                return true;
            }
            Location safe = findSafeLocation(targetWorld, 0, 0);
            player.teleport(safe);
            sender.sendMessage(plugin.getPluginConfig().msg("tp-done").replace("%world%", targetWorld.getName()));
            return true;
        }

        if (sub.equals("create")) {
            if (args.length < 3) {
                sender.sendMessage(plugin.getPluginConfig().msg("create-usage"));
                return true;
            }
            String worldName = args[1];
            String envType = args[2].toLowerCase(Locale.ROOT);
            if (Bukkit.getWorld(worldName) != null) {
                sender.sendMessage(plugin.getPluginConfig().msg("create-exists").replace("%world%", worldName));
                return true;
            }

            WorldCreator creator = new WorldCreator(worldName);
            if (args.length >= 4) {
                try {
                    creator.seed(Long.parseLong(args[3]));
                } catch (NumberFormatException ignored) {
                    creator.seed(args[3].hashCode());
                }
            }

            switch (envType) {
                case "nether", "the_nether" -> {
                    creator.environment(World.Environment.NETHER);
                    creator.generator(new NetherGenerator(plugin));
                }
                case "end", "the_end" -> {
                    creator.environment(World.Environment.THE_END);
                    creator.generator(new EndGenerator(plugin));
                }
                default -> {
                    creator.environment(World.Environment.NORMAL);
                    creator.generator(new OverworldGenerator(plugin));
                }
            }

            sender.sendMessage(plugin.getPluginConfig().msg("create-started")
                    .replace("%world%", worldName)
                    .replace("%type%", envType));
            World created = Bukkit.createWorld(creator);
            if (created != null) {
                sender.sendMessage(plugin.getPluginConfig().msg("create-done").replace("%world%", created.getName()));
            }
            return true;
        }

        if (sub.equals("rebuildend")) {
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

        if (sub.equals("spawnboss")) {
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
                case "mine", "mineshaft" -> MobAndBossManager.BossType.MINE_OVERSEER;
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

        if (sender instanceof Player player) {
            Location loc = player.getLocation();
            Biome biome = player.getWorld().getBiome(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            sender.sendMessage(plugin.getPluginConfig().msg("info")
                    .replace("%world%", player.getWorld().getName())
                    .replace("%x%", String.valueOf(loc.getBlockX()))
                    .replace("%y%", String.valueOf(loc.getBlockY()))
                    .replace("%z%", String.valueOf(loc.getBlockZ()))
                    .replace("%biome%", CompatUtils.biomeKey(biome)));
        } else {
            sender.sendMessage(plugin.getPluginConfig().msg("reloaded"));
        }
        return true;
    }

    private Location findCustomBiome(Player player, CustomBiome target) {
        World w = player.getWorld();
        int ox = player.getLocation().getBlockX();
        int oz = player.getLocation().getBlockZ();
        double rarity = plugin.getPluginConfig().getExoticBiomeRarity();
        long seed = w.getSeed();

        for (int radius = 48; radius <= 4800; radius += 48) {
            for (int angle = 0; angle < 16; angle++) {
                double rad = (Math.PI * 2.0 * angle) / 16.0;
                int px = ox + (int) Math.round(Math.cos(rad) * radius);
                int pz = oz + (int) Math.round(Math.sin(rad) * radius);
                if (target.getDimension() == CustomBiome.DimensionType.OVERWORLD) {
                    if (!BiomeSampler.isExoticZone(seed, px, pz, rarity)) continue;
                    if (BiomeSampler.sampleOverworld(seed, px, pz) == target) {
                        return new Location(w, px + 0.5, 100.0, pz + 0.5);
                    }
                } else if (BiomeSampler.sample(target.getDimension(), seed, px, pz) == target) {
                    return new Location(w, px + 0.5, 75.0, pz + 0.5);
                }
            }
        }
        return null;
    }

    private Location findDifferentBiome(Player player, Biome current) {
        World w = player.getWorld();
        int ox = player.getLocation().getBlockX();
        int oz = player.getLocation().getBlockZ();
        for (int radius = 32; radius <= 1200; radius += 32) {
            int[][] probes = {
                    {ox + radius, oz}, {ox - radius, oz}, {ox, oz + radius}, {ox, oz - radius},
                    {ox + radius, oz + radius}, {ox - radius, oz - radius}, {ox + radius, oz - radius}, {ox - radius, oz + radius}
            };
            for (int[] p : probes) {
                int y = Math.max(w.getMinHeight() + 5, w.getHighestBlockYAt(p[0], p[1]));
                if (w.getBiome(p[0], y, p[1]) != current) {
                    return new Location(w, p[0] + 0.5, y + 1.0, p[1] + 0.5);
                }
            }
        }
        return player.getLocation();
    }

    private Location findSafeLocation(World world, int x, int z) {
        int y = world.getHighestBlockYAt(x, z);
        if (y <= world.getMinHeight() + 2) {
            y = 65;
        }
        for (int dy = -1; dy <= 1; dy++) {
            if (world.getBlockAt(x, y + dy, z).getType() == Material.WATER || world.getBlockAt(x, y + dy, z).getType() == Material.LAVA) {
                world.getBlockAt(x, y + dy, z).setType(Material.COBBLESTONE, false);
                break;
            }
        }
        return new Location(world, x + 0.5, y + 1.0, z + 0.5);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("info", "biome", "locate", "hud", "create", "tp", "lang", "reload", "rebuildend", "spawnboss");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("locate")) {
            return List.of("sanctum", "biome");
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("locate") && args[1].equalsIgnoreCase("biome")) {
            return java.util.Arrays.stream(CustomBiome.values()).map(Enum::name).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("lang")) {
            return List.of("en", "vi");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("tp")) {
            return Bukkit.getWorlds().stream().map(World::getName).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("create")) {
            return List.of("earth_v569");
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("create")) {
            return List.of("overworld", "nether", "end");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("spawnboss")) {
            return List.of("overworld", "nether", "end", "mine");
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("spawnboss")) {
            return List.of("weak", "strong");
        }
        return List.of();
    }
}
