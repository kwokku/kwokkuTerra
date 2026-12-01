package com.kwokku.terra;

import com.kwokku.terra.atmosphere.AtmosphereManager;
import com.kwokku.terra.biome.CustomBiome;
import com.kwokku.terra.biome.KwokkuBiomeProvider;
import com.kwokku.terra.command.KwokkuTerraCommand;
import com.kwokku.terra.config.PluginConfig;
import com.kwokku.terra.generator.EndGenerator;
import com.kwokku.terra.generator.NetherGenerator;
import com.kwokku.terra.generator.OverworldGenerator;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.PluginCommand;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.Map;

public class KwokkuTerraPlugin extends JavaPlugin {

    private PluginConfig pluginConfig;
    private AtmosphereManager atmosphereManager;

    private KwokkuBiomeProvider overworldBiomes;
    private KwokkuBiomeProvider netherBiomes;
    private KwokkuBiomeProvider endBiomes;

    private OverworldGenerator overworldGenerator;
    private NetherGenerator netherGenerator;
    private EndGenerator endGenerator;

    @Override
    public void onLoad() {
        this.pluginConfig = new PluginConfig(this);
        this.overworldBiomes = new KwokkuBiomeProvider(CustomBiome.DimensionType.OVERWORLD);
        this.netherBiomes = new KwokkuBiomeProvider(CustomBiome.DimensionType.NETHER);
        this.endBiomes = new KwokkuBiomeProvider(CustomBiome.DimensionType.END);

        this.overworldGenerator = new OverworldGenerator(this, overworldBiomes);
        this.netherGenerator = new NetherGenerator(this, netherBiomes);
        this.endGenerator = new EndGenerator(this, endBiomes);
    }

    @Override
    public void onEnable() {
        if (this.pluginConfig == null) {
            onLoad();
        }

        this.atmosphereManager = new AtmosphereManager(this);
        this.atmosphereManager.start();

        KwokkuTerraCommand cmdExecutor = new KwokkuTerraCommand(this);
        PluginCommand cmd = getCommand("kt");
        if (cmd != null) {
            cmd.setExecutor(cmdExecutor);
            cmd.setTabCompleter(cmdExecutor);
        }

        Bukkit.getScheduler().runTaskLater(this, this::loadManagedWorlds, 1L);

        getLogger().info("kwokkuTerra v" + getDescription().getVersion()
                + " enabled! Custom generators ready for Overworld, Nether, and The End (1.19 - 26.x).");
    }

    @Override
    public void onDisable() {
        if (atmosphereManager != null) {
            atmosphereManager.stop();
        }
    }

    private void loadManagedWorlds() {
        for (Map.Entry<String, String> entry : pluginConfig.getManagedWorlds().entrySet()) {
            String name = entry.getKey();
            String dim = entry.getValue().toLowerCase(Locale.ROOT);
            if (Bukkit.getWorld(name) != null) continue;

            World.Environment env = switch (dim) {
                case "nether" -> World.Environment.NETHER;
                case "end", "the_end" -> World.Environment.THE_END;
                default -> World.Environment.NORMAL;
            };
            WorldCreator creator = new WorldCreator(name);
            creator.environment(env);
            creator.generator(getDefaultWorldGenerator(name, dim));
            creator.biomeProvider(getDefaultBiomeProvider(name, dim));
            creator.createWorld();
            getLogger().info("Loaded managed kwokkuTerra world: " + name + " (" + dim + ")");
        }
    }

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        if (this.pluginConfig == null) {
            onLoad();
        }
        CustomBiome.DimensionType dim = resolveDimension(worldName, id);
        return switch (dim) {
            case NETHER -> pluginConfig.isNetherEnabled() ? netherGenerator : null;
            case END -> pluginConfig.isEndEnabled() ? endGenerator : null;
            default -> pluginConfig.isOverworldEnabled() ? overworldGenerator : null;
        };
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(String worldName, String id) {
        if (this.pluginConfig == null) {
            onLoad();
        }
        CustomBiome.DimensionType dim = resolveDimension(worldName, id);
        return switch (dim) {
            case NETHER -> pluginConfig.isNetherEnabled() ? netherBiomes : null;
            case END -> pluginConfig.isEndEnabled() ? endBiomes : null;
            default -> pluginConfig.isOverworldEnabled() ? overworldBiomes : null;
        };
    }

    public CustomBiome.DimensionType resolveDimension(String worldName, String id) {
        if (id != null && !id.isEmpty()) {
            String lower = id.toLowerCase(Locale.ROOT);
            if (lower.contains("nether")) return CustomBiome.DimensionType.NETHER;
            if (lower.contains("end")) return CustomBiome.DimensionType.END;
            if (lower.contains("overworld") || lower.contains("normal")) return CustomBiome.DimensionType.OVERWORLD;
        }
        if (worldName != null) {
            String lower = worldName.toLowerCase(Locale.ROOT);
            if (lower.endsWith("_nether") || lower.contains("nether")) return CustomBiome.DimensionType.NETHER;
            if (lower.endsWith("_the_end") || lower.endsWith("_end")) return CustomBiome.DimensionType.END;
        }
        return CustomBiome.DimensionType.OVERWORLD;
    }

    public CustomBiome.DimensionType getKwokkuDimension(World world) {
        if (world == null) return null;
        ChunkGenerator gen = world.getGenerator();
        if (gen instanceof OverworldGenerator) return CustomBiome.DimensionType.OVERWORLD;
        if (gen instanceof NetherGenerator) return CustomBiome.DimensionType.NETHER;
        if (gen instanceof EndGenerator) return CustomBiome.DimensionType.END;
        return null;
    }

    public PluginConfig getPluginConfig() { return pluginConfig; }
    public AtmosphereManager getAtmosphereManager() { return atmosphereManager; }
}
