package com.kwokku.terra.command;

import com.kwokku.terra.KwokkuTerraPlugin;
import com.kwokku.terra.biome.BiomeSampler;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.biome.EarthClimate;
import com.kwokku.terra.boss.MobAndBossManager;
import com.kwokku.terra.generator.EndGenerator;
import com.kwokku.terra.generator.NetherGenerator;
import com.kwokku.terra.generator.OverworldGenerator;
import com.kwokku.terra.util.CompatUtils;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Biome;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class KwokkuTerraCommand implements CommandExecutor, TabCompleter {

    private static final List<String> COMMON_VANILLA_LAND_BIOMES = List.of(
            "BADLANDS", "JAGGED_PEAKS", "STONY_PEAKS", "FROZEN_PEAKS",
            "SNOWY_SLOPES", "GROVE", "MEADOW", "CHERRY_GROVE",
            "DESERT", "SAVANNA", "JUNGLE", "SNOWY_TAIGA",
            "SNOWY_PLAINS", "TAIGA", "SWAMP", "FOREST", "BIRCH_FOREST", "PLAINS"
    );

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
                boolean vi = plugin.getPluginConfig().isVietnamese();

                if (target.equals("sanctum")) {
                    int tx = 0, tz = 0;
                    Location safe = findSafeLocation(w, tx, tz);
                    int dist = (int) Math.round(Math.hypot(loc.getX() - safe.getX(), loc.getZ() - safe.getZ()));
                    sendClickableLocateMessage(player, "Sanctum", safe.getBlockX(), safe.getBlockY(), safe.getBlockZ(), dist);
                    return true;
                }
                if (target.equals("biome")) {
                    if (args.length >= 3) {
                        String query = args[2];
                        CustomBiome wantedCustom = CustomBiome.matchById(query);
                        if (wantedCustom != null) {
                            Location found = findCustomBiome(player, wantedCustom);
                            if (found != null) {
                                int tx = found.getBlockX(), ty = found.getBlockY(), tz = found.getBlockZ();
                                int dist = (int) Math.round(Math.hypot(loc.getX() - tx, loc.getZ() - tz));
                                sendClickableLocateMessage(player, wantedCustom.getDisplayName(vi), tx, ty, tz, dist);
                            } else {
                                sender.sendMessage(ChatColor.RED + (vi
                                        ? "Không tìm thấy biome " + wantedCustom.getDisplayName(true) + ChatColor.RED + " trên đất liền trong bán kính 12,000 block."
                                        : "Could not find dry land for " + wantedCustom.getDisplayName(false) + ChatColor.RED + " within 12,000 blocks."));
                            }
                            return true;
                        }

                        Biome wantedVanilla = matchVanillaBiome(query);
                        if (wantedVanilla != null) {
                            Location found = findVanillaBiome(player, wantedVanilla);
                            if (found != null) {
                                int tx = found.getBlockX(), ty = found.getBlockY(), tz = found.getBlockZ();
                                int dist = (int) Math.round(Math.hypot(loc.getX() - tx, loc.getZ() - tz));
                                sendClickableLocateMessage(player, CompatUtils.biomeKey(wantedVanilla), tx, ty, tz, dist);
                            } else {
                                sender.sendMessage(ChatColor.RED + (vi
                                        ? "Không tìm thấy biome " + CompatUtils.biomeKey(wantedVanilla) + " trên đất liền trong bán kính 12,000 block."
                                        : "Could not find dry land for " + CompatUtils.biomeKey(wantedVanilla) + " within 12,000 blocks."));
                            }
                            return true;
                        }

                        sender.sendMessage(ChatColor.RED + (vi
                                ? "Không nhận diện được tên biome: " + query
                                : "Unknown biome name: " + query));
                        return true;
                    }

                    Location found = findDifferentBiome(player, biome);
                    int tx = found.getBlockX(), ty = found.getBlockY(), tz = found.getBlockZ();
                    int dist = (int) Math.round(Math.hypot(loc.getX() - tx, loc.getZ() - tz));
                    sendClickableLocateMessage(player, CompatUtils.biomeKey(w.getBiome(tx, Math.max(w.getMinHeight() + 5, ty - 1), tz)), tx, ty, tz, dist);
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

        if (sub.equals("tppos")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.getPluginConfig().msg("player-only"));
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /kt tppos <x> <z>");
                return true;
            }
            try {
                int tx = Integer.parseInt(args[1]);
                int tz = Integer.parseInt(args[2]);
                World targetWorld = player.getWorld();
                Location safe = findSafeLocation(targetWorld, tx, tz);
                player.teleport(safe);
                sender.sendMessage(plugin.getPluginConfig().msg("tppos-done")
                        .replace("%x%", String.valueOf(safe.getBlockX()))
                        .replace("%y%", String.valueOf(safe.getBlockY()))
                        .replace("%z%", String.valueOf(safe.getBlockZ())));
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.RED + "Invalid coordinates.");
            }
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

        if (sub.equals("spawntemple")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.getPluginConfig().msg("player-only"));
                return true;
            }
            Location loc = player.getLocation();
            int gx = loc.getBlockX();
            int gz = loc.getBlockZ();
            int gy = Math.max(plugin.getPluginConfig().getSeaLevel() + 1, player.getWorld().getHighestBlockYAt(gx, gz));
            plugin.getDesertTempleOverhaulManager().buildGrandEgyptianTemple(player.getWorld(), gx, gy, gz, new java.util.Random());
            boolean vi = plugin.getPluginConfig().isVietnamese();
            sender.sendMessage(ChatColor.GOLD + (vi
                    ? "[kwokkuTerra] Đã xây dựng Quần thể Đền Ai Cập Cổ Đại (41x41) tại vị trí của bạn!"
                    : "[kwokkuTerra] Built Grand Egyptian Temple Complex (41x41) at your location!"));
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

    /**
     * Sends a clickable chat message where clicking the green [X, Y, Z] coordinates
     * automatically teleports the player safely onto verified dry ground.
     */
    private void sendClickableLocateMessage(Player player, String targetName, int tx, int ty, int tz, int dist) {
        boolean vi = plugin.getPluginConfig().isVietnamese();
        String head = plugin.getPluginConfig().msg("locate-found").replace("%target%", targetName);

        TextComponent root = new TextComponent(TextComponent.fromLegacyText(head));

        TextComponent coordBtn = new TextComponent(ChatColor.GREEN + "" + ChatColor.BOLD + "[" + tx + ", " + ty + ", " + tz + "]");
        coordBtn.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/kt tppos " + tx + " " + tz));
        String hoverMsg = vi
                ? (ChatColor.AQUA + "Bấm để tự dịch chuyển tới " + ChatColor.YELLOW + tx + ", " + ty + ", " + tz)
                : (ChatColor.AQUA + "Click to teleport to " + ChatColor.YELLOW + tx + ", " + ty + ", " + tz);
        coordBtn.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(hoverMsg)));

        String distSuffix = vi
                ? (ChatColor.GRAY + " (cách " + dist + "m - bấm tọa độ để TP)")
                : (ChatColor.GRAY + " (" + dist + "m away - click coords to TP)");
        TextComponent tail = new TextComponent(TextComponent.fromLegacyText(distSuffix));

        root.addExtra(coordBtn);
        root.addExtra(tail);
        player.spigot().sendMessage(root);
    }

    private Biome matchVanillaBiome(String input) {
        if (input == null || input.isBlank()) return null;
        String key = input.trim().toLowerCase(Locale.ROOT).replace("-", "_").replace(" ", "_");
        return Registry.BIOME.get(NamespacedKey.minecraft(key));
    }

    private EarthClimate.Sample sampleClimate(World world, double x, double z) {
        return EarthClimate.getForSeed(world.getSeed()).sample(
                x, z,
                plugin.getPluginConfig().getSeaLevel(),
                plugin.getPluginConfig().getBaseHeight(),
                plugin.getPluginConfig().getMountainBoost(),
                plugin.getPluginConfig().getDeepOceanDepth(),
                plugin.getPluginConfig().isRiversEnabled(),
                plugin.getPluginConfig().isClassicBiomesMerged(),
                plugin.getPluginConfig().isExoticBiomesEnabled(),
                plugin.getPluginConfig().getExoticBiomeRarity()
        );
    }

    /**
     * Scans deeply for an Overworld CustomBiome interior strictly on dry continental land:
     * 1. Pre-filters with EarthClimate (continentalness >= HIGHLAND_CONTINENTALNESS, riverFactor < 0.12, height > seaLevel + 2).
     * 2. Walks inward from edge toward biome interior center (verifying neighboring points also belong to target biome).
     * 3. Verifies actual terrain block at (X, Z) has highestY > 64 and ground is NOT WATER and NOT ICE.
     */
    private Location findCustomBiome(Player player, CustomBiome target) {
        World w = player.getWorld();
        int ox = player.getLocation().getBlockX();
        int oz = player.getLocation().getBlockZ();
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        int minDryY = Math.max(64, seaLevel + 1);
        long seed = w.getSeed();

        if (target.getDimension() != CustomBiome.DimensionType.OVERWORLD) {
            for (int radius = 48; radius <= 6400; radius += 48) {
                for (int angle = 0; angle < 20; angle++) {
                    double rad = (Math.PI * 2.0 * angle) / 20.0;
                    int px = ox + (int) Math.round(Math.cos(rad) * radius);
                    int pz = oz + (int) Math.round(Math.sin(rad) * radius);
                    if (BiomeSampler.sample(target.getDimension(), seed, px, pz) == target) {
                        return findSafeLocation(w, px, pz);
                    }
                }
            }
            return null;
        }

        if (!plugin.getPluginConfig().isExoticBiomesEnabled()) {
            return null;
        }

        Location fallbackEdge = null;
        int realChecks = 0;

        for (int radius = 64; radius <= 12000; radius += 64) {
            for (int angle = 0; angle < 24; angle++) {
                double rad = (Math.PI * 2.0 * angle) / 24.0;
                int px = ox + (int) Math.round(Math.cos(rad) * radius);
                int pz = oz + (int) Math.round(Math.sin(rad) * radius);

                EarthClimate.Sample s = sampleClimate(w, px, pz);
                if (s.exoticBiome() != target) continue;
                if (s.continentalness() < EarthClimate.HIGHLAND_CONTINENTALNESS) continue;
                if (s.riverFactor() > 0.12) continue;
                if (s.height() <= minDryY + 1) continue;

                // Push scan deeper toward the interior center of the biome (away from shoreline edges)
                int[] centered = nudgeIntoCustomBiomeCenter(w, target, px, pz, minDryY);
                int cx = centered[0];
                int cz = centered[1];
                int interiorScore = centered[2];

                // Guard chunk-load cost during deep scan
                if (realChecks >= 45) continue;
                realChecks++;

                Location verified = verifyRealDrySurface(w, cx, cz, minDryY);
                if (verified == null) continue;

                if (interiorScore >= 3) {
                    return verified;
                }
                if (fallbackEdge == null) {
                    fallbackEdge = verified;
                }
            }
            if (fallbackEdge != null && radius >= 2400) {
                return fallbackEdge;
            }
        }
        return fallbackEdge;
    }

    /**
     * Scans for a vanilla biome (e.g., BADLANDS, JAGGED_PEAKS, STONY_PEAKS, DESERT) strictly
     * inside dry interior land (unless the requested biome itself is an ocean/river/beach).
     */
    private Location findVanillaBiome(Player player, Biome target) {
        World w = player.getWorld();
        int ox = player.getLocation().getBlockX();
        int oz = player.getLocation().getBlockZ();
        int seaLevel = plugin.getPluginConfig().getSeaLevel();
        int minDryY = Math.max(64, seaLevel + 1);

        String targetKey = CompatUtils.biomeKey(target);
        boolean isWaterBiome = targetKey.contains("OCEAN") || targetKey.contains("RIVER") || targetKey.contains("BEACH");
        boolean isElevated = EarthClimate.isElevatedLandBiome(target, null);

        Location fallbackEdge = null;
        int realChecks = 0;

        for (int radius = 64; radius <= 12000; radius += 64) {
            for (int angle = 0; angle < 24; angle++) {
                double rad = (Math.PI * 2.0 * angle) / 24.0;
                int px = ox + (int) Math.round(Math.cos(rad) * radius);
                int pz = oz + (int) Math.round(Math.sin(rad) * radius);

                EarthClimate.Sample s = sampleClimate(w, px, pz);
                if (s.biome() != target) continue;

                if (!isWaterBiome) {
                    double reqCont = isElevated ? EarthClimate.HIGHLAND_CONTINENTALNESS : EarthClimate.BEACH_CONTINENTALNESS;
                    if (s.continentalness() < reqCont) continue;
                    if (s.riverFactor() > 0.12) continue;
                    if (s.height() <= (isElevated ? seaLevel + 10 : minDryY + 1)) continue;

                    int[] centered = nudgeIntoVanillaBiomeCenter(w, target, px, pz, minDryY);
                    int cx = centered[0];
                    int cz = centered[1];
                    int interiorScore = centered[2];

                    if (realChecks >= 45) continue;
                    realChecks++;

                    Location verified = verifyRealDrySurface(w, cx, cz, minDryY);
                    if (verified == null) continue;

                    if (interiorScore >= 3) {
                        return verified;
                    }
                    if (fallbackEdge == null) {
                        fallbackEdge = verified;
                    }
                } else {
                    return findSafeLocation(w, px, pz);
                }
            }
            if (fallbackEdge != null && radius >= 2400) {
                return fallbackEdge;
            }
        }
        return fallbackEdge;
    }

    /**
     * Checks 4 surrounding offsets (+/- 32 blocks) to push the coordinate from a biome border
     * deeper into the heart of the biome, returning {bestX, bestZ, interiorMatchScore (0..4)}.
     */
    private int[] nudgeIntoCustomBiomeCenter(World w, CustomBiome target, int startX, int startZ, int minDryY) {
        int cx = startX, cz = startZ;
        int[][] dirs = {{32, 0}, {-32, 0}, {0, 32}, {0, -32}};
        int score = 0;

        for (int step = 0; step < 3; step++) {
            score = 0;
            int sumDx = 0, sumDz = 0;
            for (int[] d : dirs) {
                EarthClimate.Sample ns = sampleClimate(w, cx + d[0], cz + d[1]);
                if (ns.exoticBiome() == target
                        && ns.continentalness() >= EarthClimate.HIGHLAND_CONTINENTALNESS
                        && ns.riverFactor() <= 0.12
                        && ns.height() > minDryY + 1) {
                    score++;
                    sumDx += d[0];
                    sumDz += d[1];
                }
            }
            if (score >= 4 || (sumDx == 0 && sumDz == 0)) break;
            int nextX = cx + Integer.signum(sumDx) * 24;
            int nextZ = cz + Integer.signum(sumDz) * 24;
            EarthClimate.Sample test = sampleClimate(w, nextX, nextZ);
            if (test.exoticBiome() == target && test.continentalness() >= EarthClimate.HIGHLAND_CONTINENTALNESS && test.height() > minDryY + 1) {
                cx = nextX;
                cz = nextZ;
            } else {
                break;
            }
        }
        return new int[]{cx, cz, score};
    }

    private int[] nudgeIntoVanillaBiomeCenter(World w, Biome target, int startX, int startZ, int minDryY) {
        int cx = startX, cz = startZ;
        int[][] dirs = {{32, 0}, {-32, 0}, {0, 32}, {0, -32}};
        int score = 0;

        for (int step = 0; step < 3; step++) {
            score = 0;
            int sumDx = 0, sumDz = 0;
            for (int[] d : dirs) {
                EarthClimate.Sample ns = sampleClimate(w, cx + d[0], cz + d[1]);
                if (ns.biome() == target
                        && ns.continentalness() >= EarthClimate.BEACH_CONTINENTALNESS
                        && ns.riverFactor() <= 0.12
                        && ns.height() > minDryY + 1) {
                    score++;
                    sumDx += d[0];
                    sumDz += d[1];
                }
            }
            if (score >= 4 || (sumDx == 0 && sumDz == 0)) break;
            int nextX = cx + Integer.signum(sumDx) * 24;
            int nextZ = cz + Integer.signum(sumDz) * 24;
            EarthClimate.Sample test = sampleClimate(w, nextX, nextZ);
            if (test.biome() == target && test.continentalness() >= EarthClimate.BEACH_CONTINENTALNESS && test.height() > minDryY + 1) {
                cx = nextX;
                cz = nextZ;
            } else {
                break;
            }
        }
        return new int[]{cx, cz, score};
    }

    /**
     * Real-world check at (x, z): loads the chunk and confirms that surface height > 64 (above sea level)
     * and the standing block is solid dry ground (NOT WATER, NOT ICE, NOT LAVA).
     */
    private Location verifyRealDrySurface(World world, int x, int z, int minDryY) {
        world.getChunkAt(x >> 4, z >> 4);
        int[][] localOffsets = {{0, 0}, {4, 0}, {-4, 0}, {0, 4}, {0, -4}, {6, 6}, {-6, -6}};
        for (int[] off : localOffsets) {
            int cx = x + off[0];
            int cz = z + off[1];
            if ((cx >> 4) != (x >> 4) || (cz >> 4) != (z >> 4)) {
                world.getChunkAt(cx >> 4, cz >> 4);
            }
            int highestY = world.getHighestBlockYAt(cx, cz);
            if (highestY <= minDryY) continue;

            Material ground = world.getBlockAt(cx, highestY, cz).getType();
            if (!isDryStandingBlock(ground)) continue;

            Material head1 = world.getBlockAt(cx, highestY + 1, cz).getType();
            Material head2 = world.getBlockAt(cx, highestY + 2, cz).getType();
            if (head1 == Material.WATER || head1 == Material.LAVA || head2 == Material.WATER || head2 == Material.LAVA) {
                continue;
            }
            return new Location(world, cx + 0.5, highestY + 1.0, cz + 0.5);
        }
        return null;
    }

    private boolean isDryStandingBlock(Material mat) {
        if (mat == null || !mat.isSolid()) return false;
        return mat != Material.WATER
                && mat != Material.ICE
                && mat != Material.LAVA
                && mat != Material.MAGMA_BLOCK
                && mat != Material.POWDER_SNOW;
    }

    private Location findDifferentBiome(Player player, Biome current) {
        World w = player.getWorld();
        int ox = player.getLocation().getBlockX();
        int oz = player.getLocation().getBlockZ();
        int minDryY = Math.max(64, plugin.getPluginConfig().getSeaLevel() + 1);

        for (int radius = 64; radius <= 2400; radius += 64) {
            int[][] probes = {
                    {ox + radius, oz}, {ox - radius, oz}, {ox, oz + radius}, {ox, oz - radius},
                    {ox + radius, oz + radius}, {ox - radius, oz - radius}, {ox + radius, oz - radius}, {ox - radius, oz + radius}
            };
            for (int[] p : probes) {
                EarthClimate.Sample s = sampleClimate(w, p[0], p[1]);
                if (s.biome() == current) continue;
                String bKey = CompatUtils.biomeKey(s.biome());
                if (bKey.contains("OCEAN") || bKey.contains("RIVER")) continue;
                Location dry = verifyRealDrySurface(w, p[0], p[1], minDryY);
                if (dry != null) {
                    return dry;
                }
            }
        }
        return player.getLocation();
    }

    private Location findSafeLocation(World world, int x, int z) {
        world.getChunkAt(x >> 4, z >> 4);
        int y;
        if (world.getEnvironment() == World.Environment.NETHER) {
            y = 70;
            for (int cy = 40; cy < 110; cy++) {
                if (world.getBlockAt(x, cy, z).getType().isSolid()
                        && world.getBlockAt(x, cy + 1, z).getType().isAir()
                        && world.getBlockAt(x, cy + 2, z).getType().isAir()) {
                    y = cy;
                    break;
                }
            }
            return new Location(world, x + 0.5, y + 1.0, z + 0.5);
        }

        // First try to land on real dry ground (Y > 64, not WATER/ICE) at or near (x, z)
        int minDryY = Math.max(64, plugin.getPluginConfig().getSeaLevel() + 1);
        Location verified = verifyRealDrySurface(world, x, z, minDryY);
        if (verified != null) {
            return verified;
        }

        // Expand slightly in case player clicked right next to a pond/cliff edge
        for (int r = 8; r <= 24; r += 8) {
            int[][] ring = {{r, 0}, {-r, 0}, {0, r}, {0, -r}, {r, r}, {-r, -r}, {r, -r}, {-r, r}};
            for (int[] d : ring) {
                Location near = verifyRealDrySurface(world, x + d[0], z + d[1], minDryY);
                if (near != null) {
                    return near;
                }
            }
        }

        // Fallback only if player explicitly ran /kt tppos into open ocean or void
        y = world.getHighestBlockYAt(x, z);
        if (y <= world.getMinHeight() + 2) {
            y = 70;
        }
        Material feet = world.getBlockAt(x, y, z).getType();
        if (feet == Material.WATER || feet == Material.LAVA || feet.isAir()) {
            world.getBlockAt(x, y, z).setType(Material.COBBLESTONE, false);
        }
        return new Location(world, x + 0.5, y + 1.0, z + 0.5);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("info", "biome", "locate", "hud", "create", "tp", "tppos", "lang", "reload", "rebuildend", "spawnboss", "spawntemple");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("locate")) {
            return List.of("sanctum", "biome");
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("locate") && args[1].equalsIgnoreCase("biome")) {
            List<String> suggestions = new ArrayList<>();
            Arrays.stream(CustomBiome.values()).map(Enum::name).forEach(suggestions::add);
            suggestions.addAll(COMMON_VANILLA_LAND_BIOMES);
            String prefix = args[2].toUpperCase(Locale.ROOT);
            return suggestions.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("lang")) {
            return List.of("en", "vi");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("tp")) {
            return Bukkit.getWorlds().stream().map(World::getName).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("create")) {
            return List.of("earth_v571");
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
