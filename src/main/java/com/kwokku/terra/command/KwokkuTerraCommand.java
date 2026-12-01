package com.kwokku.terra.command;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.config.PluginConfig;
import com.kwokku.terra.structure.CustomStructureBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class KwokkuTerraCommand implements CommandExecutor, TabCompleter {

    private final KwokkuTerraPlugin plugin;

    public KwokkuTerraCommand(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        PluginConfig cfg = plugin.getPluginConfig();

        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            for (String line : cfg.msgList("help")) {
                sender.sendMessage(line);
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "info", "biome" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(cfg.msg("player-only"));
                    return true;
                }
                if (!player.hasPermission("kwokkuterra.use")) {
                    player.sendMessage(cfg.msg("no-permission"));
                    return true;
                }
                World world = player.getWorld();
                CustomBiome.DimensionType dim = plugin.getKwokkuDimension(world);
                if (dim == null) {
                    player.sendMessage(cfg.msg("not-kwokku-world").replace("%world%", world.getName()));
                    return true;
                }
                Location loc = player.getLocation();
                CustomBiome biome = BiomeSampler.sample(dim, world.getSeed(), loc.getBlockX(), loc.getBlockZ());
                player.sendMessage(cfg.raw("info-header").replace("%version%", plugin.getDescription().getVersion()));
                player.sendMessage(cfg.raw("info-world")
                        .replace("%world%", world.getName())
                        .replace("%dimension%", dim.name()));
                player.sendMessage(cfg.raw("info-biome")
                        .replace("%biome%", PluginConfig.color(biome.getDisplayName(cfg.isVi()))));
                player.sendMessage(cfg.raw("biome-detail")
                        .replace("%desc%", biome.getDescription(cfg.isVi())));
                if (sub.equals("info")) {
                    player.sendMessage(cfg.raw("info-coords")
                            .replace("%x%", String.valueOf(loc.getBlockX()))
                            .replace("%y%", String.valueOf(loc.getBlockY()))
                            .replace("%z%", String.valueOf(loc.getBlockZ())));
                }
                return true;
            }
            case "hud" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(cfg.msg("player-only"));
                    return true;
                }
                if (!player.hasPermission("kwokkuterra.use")) {
                    player.sendMessage(cfg.msg("no-permission"));
                    return true;
                }
                boolean nowOn = plugin.getAtmosphereManager().toggleHud(player.getUniqueId());
                player.sendMessage(cfg.msg(nowOn ? "hud-on" : "hud-off"));
                return true;
            }
            case "lang" -> {
                if (!sender.hasPermission("kwokkuterra.admin")) {
                    sender.sendMessage(cfg.msg("no-permission"));
                    return true;
                }
                if (args.length < 2 || (!args[1].equalsIgnoreCase("en") && !args[1].equalsIgnoreCase("vi"))) {
                    sender.sendMessage(cfg.msg("invalid-lang"));
                    return true;
                }
                cfg.setLanguage(args[1]);
                sender.sendMessage(cfg.msg("lang-changed"));
                return true;
            }
            case "reload" -> {
                if (!sender.hasPermission("kwokkuterra.admin")) {
                    sender.sendMessage(cfg.msg("no-permission"));
                    return true;
                }
                cfg.reload();
                plugin.getAtmosphereManager().start();
                sender.sendMessage(cfg.msg("reloaded"));
                return true;
            }
            case "create" -> {
                if (!sender.hasPermission("kwokkuterra.admin")) {
                    sender.sendMessage(cfg.msg("no-permission"));
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage(cfg.msg("invalid-dimension"));
                    return true;
                }
                String worldName = args[1];
                String dimArg = args[2].toLowerCase(Locale.ROOT);
                if (Bukkit.getWorld(worldName) != null) {
                    sender.sendMessage(cfg.msg("world-exists").replace("%world%", worldName));
                    return true;
                }
                World.Environment env;
                String genId;
                switch (dimArg) {
                    case "overworld", "normal" -> { env = World.Environment.NORMAL; genId = "overworld"; }
                    case "nether" -> { env = World.Environment.NETHER; genId = "nether"; }
                    case "end", "the_end" -> { env = World.Environment.THE_END; genId = "end"; }
                    default -> {
                        sender.sendMessage(cfg.msg("invalid-dimension"));
                        return true;
                    }
                }
                sender.sendMessage(cfg.msg("creating-world")
                        .replace("%world%", worldName)
                        .replace("%dimension%", genId.toUpperCase(Locale.ROOT)));

                WorldCreator creator = new WorldCreator(worldName);
                creator.environment(env);
                creator.generator(plugin.getDefaultWorldGenerator(worldName, genId));
                creator.biomeProvider(plugin.getDefaultBiomeProvider(worldName, genId));
                if (args.length >= 4) {
                    try {
                        creator.seed(Long.parseLong(args[3]));
                    } catch (NumberFormatException e) {
                        creator.seed(args[3].hashCode());
                    }
                }
                creator.createWorld();
                cfg.registerManagedWorld(worldName, genId);
                sender.sendMessage(cfg.msg("world-created").replace("%world%", worldName));
                return true;
            }
            case "tp" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(cfg.msg("player-only"));
                    return true;
                }
                if (!player.hasPermission("kwokkuterra.admin")) {
                    player.sendMessage(cfg.msg("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(cfg.msg("world-not-found").replace("%world%", ""));
                    return true;
                }
                World target = Bukkit.getWorld(args[1]);
                if (target == null) {
                    sender.sendMessage(cfg.msg("world-not-found").replace("%world%", args[1]));
                    return true;
                }
                Location dest = findSafeTeleport(target);
                player.teleport(dest);
                player.sendMessage(cfg.msg("teleported").replace("%world%", target.getName()));
                return true;
            }
            case "locate" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(cfg.msg("player-only"));
                    return true;
                }
                if (!player.hasPermission("kwokkuterra.use")) {
                    player.sendMessage(cfg.msg("no-permission"));
                    return true;
                }
                World world = player.getWorld();
                CustomBiome.DimensionType dim = plugin.getKwokkuDimension(world);
                if (dim == null) {
                    player.sendMessage(cfg.msg("not-kwokku-world").replace("%world%", world.getName()));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(cfg.msg("locate-not-found").replace("%target%", "sanctum / biome"));
                    return true;
                }
                String targetArg = args[1].toLowerCase(Locale.ROOT);
                Location loc = player.getLocation();

                if (targetArg.equals("sanctum") || targetArg.equals("stronghold") || targetArg.equals("endportal")) {
                    int[] res = CustomStructureBuilder.findNearestSanctum(world.getSeed(), loc.getBlockX(), loc.getBlockZ());
                    player.sendMessage(cfg.msg("locate-found")
                            .replace("%target%", "Ancient End Rift Sanctum")
                            .replace("%x%", String.valueOf(res[0]))
                            .replace("%z%", String.valueOf(res[1]))
                            .replace("%dist%", String.valueOf(res[2])));
                    return true;
                }

                CustomBiome wanted = CustomBiome.matchById(targetArg);
                if (wanted == null || wanted.getDimension() != dim) {
                    player.sendMessage(cfg.msg("locate-not-found").replace("%target%", args[1]));
                    return true;
                }

                player.sendMessage(cfg.msg("locate-searching")
                        .replace("%target%", PluginConfig.color(wanted.getDisplayName(cfg.isVi()))));

                int startX = loc.getBlockX();
                int startZ = loc.getBlockZ();
                int step = 48;
                for (int radius = step; radius <= 4000; radius += step) {
                    for (int angle = 0; angle < 24; angle++) {
                        double rad = (angle / 24.0) * Math.PI * 2.0;
                        int tx = startX + (int) (Math.cos(rad) * radius);
                        int tz = startZ + (int) (Math.sin(rad) * radius);
                        if (BiomeSampler.sample(dim, world.getSeed(), tx, tz) == wanted) {
                            player.sendMessage(cfg.msg("locate-found")
                                    .replace("%target%", PluginConfig.color(wanted.getDisplayName(cfg.isVi())))
                                    .replace("%x%", String.valueOf(tx))
                                    .replace("%z%", String.valueOf(tz))
                                    .replace("%dist%", String.valueOf(radius)));
                            return true;
                        }
                    }
                }
                player.sendMessage(cfg.msg("locate-not-found")
                        .replace("%target%", PluginConfig.color(wanted.getDisplayName(cfg.isVi()))));
                return true;
            }
            default -> {
                for (String line : cfg.msgList("help")) {
                    sender.sendMessage(line);
                }
                return true;
            }
        }
    }

    private Location findSafeTeleport(World target) {
        Location spawn = target.getSpawnLocation();
        int bx = spawn.getBlockX();
        int bz = spawn.getBlockZ();
        if (target.getEnvironment() == World.Environment.NETHER) {
            for (int r = 0; r <= 64; r += 4) {
                for (int dx = -r; dx <= r; dx += Math.max(4, r == 0 ? 4 : r)) {
                    int x = bx + dx;
                    int z = bz + r;
                    for (int y = 95; y >= 33; y--) {
                        if (target.getBlockAt(x, y, z).getType().isSolid()
                                && target.getBlockAt(x, y + 1, z).getType().isAir()
                                && target.getBlockAt(x, y + 2, z).getType().isAir()) {
                            return new Location(target, x + 0.5, y + 1.2, z + 0.5);
                        }
                    }
                }
            }
            return new Location(target, bx + 0.5, 65.0, bz + 0.5);
        }
        int safeY = target.getHighestBlockYAt(bx, bz);
        return new Location(target, bx + 0.5, Math.max(safeY + 1.2, 64.0), bz + 0.5);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(args[0], Arrays.asList("help", "info", "biome", "create", "tp", "locate", "hud", "lang", "reload"));
        }
        if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "lang" -> { return filter(args[1], Arrays.asList("en", "vi")); }
                case "tp" -> {
                    List<String> worlds = new ArrayList<>();
                    for (World w : Bukkit.getWorlds()) worlds.add(w.getName());
                    return filter(args[1], worlds);
                }
                case "locate" -> {
                    List<String> targets = new ArrayList<>();
                    targets.add("sanctum");
                    for (CustomBiome b : CustomBiome.values()) {
                        targets.add(b.name().toLowerCase(Locale.ROOT));
                    }
                    return filter(args[1], targets);
                }
                default -> { return Collections.emptyList(); }
            }
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("create")) {
            return filter(args[2], Arrays.asList("overworld", "nether", "end"));
        }
        return Collections.emptyList();
    }

    private List<String> filter(String typed, List<String> options) {
        String lower = typed.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String opt : options) {
            if (opt.toLowerCase(Locale.ROOT).startsWith(lower)) {
                out.add(opt);
            }
        }
        return out;
    }
}
