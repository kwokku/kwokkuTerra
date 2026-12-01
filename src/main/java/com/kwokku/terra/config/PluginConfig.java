package com.kwokku.terra.config;

import com.kwokku.terra.KwokkuTerraPlugin;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PluginConfig {

    private final KwokkuTerraPlugin plugin;
    private String language;
    private boolean vanillaStructures;
    private boolean vanillaMobs;
    private int seaLevel;
    private double terrainScale;
    private boolean floatingIslands;
    private boolean realisticCaves;
    private double structureFrequency;
    private boolean overworldEnabled;
    private boolean netherEnabled;
    private boolean endEnabled;
    private boolean atmosphereEnabled;
    private int atmosphereInterval;
    private boolean biomeToast;
    private boolean ambientSounds;

    private FileConfiguration messages;

    public PluginConfig(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        this.language = cfg.getString("language", "vi").toLowerCase();
        if (!language.equals("en") && !language.equals("vi")) {
            this.language = "vi";
        }
        this.vanillaStructures = cfg.getBoolean("world.vanilla-structures", false);
        this.vanillaMobs = cfg.getBoolean("world.vanilla-mobs", true);
        this.seaLevel = cfg.getInt("world.sea-level", 62);
        this.terrainScale = Math.max(0.5, Math.min(1.6, cfg.getDouble("world.terrain-scale", 1.0)));
        this.floatingIslands = cfg.getBoolean("world.floating-islands", true);
        this.realisticCaves = cfg.getBoolean("world.realistic-caves", true);
        this.structureFrequency = Math.max(0.0, Math.min(3.0, cfg.getDouble("world.structure-frequency", 1.0)));
        this.overworldEnabled = cfg.getBoolean("world.dimensions.overworld", true);
        this.netherEnabled = cfg.getBoolean("world.dimensions.nether", true);
        this.endEnabled = cfg.getBoolean("world.dimensions.end", true);

        this.atmosphereEnabled = cfg.getBoolean("atmosphere.enabled", true);
        this.atmosphereInterval = Math.max(5, cfg.getInt("atmosphere.interval-ticks", 16));
        this.biomeToast = cfg.getBoolean("atmosphere.biome-toast", true);
        this.ambientSounds = cfg.getBoolean("atmosphere.ambient-sounds", true);

        saveResourceIfMissing("messages_en.yml");
        saveResourceIfMissing("messages_vi.yml");
        loadMessages();
    }

    private void saveResourceIfMissing(String name) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            plugin.saveResource(name, false);
        }
    }

    private void loadMessages() {
        String fileName = "messages_" + language + ".yml";
        File file = new File(plugin.getDataFolder(), fileName);
        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        InputStream defStream = plugin.getResource(fileName);
        if (defStream != null) {
            loaded.setDefaults(YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defStream, StandardCharsets.UTF_8)));
        }
        this.messages = loaded;
    }

    public void setLanguage(String lang) {
        this.language = lang.toLowerCase();
        plugin.getConfig().set("language", this.language);
        plugin.saveConfig();
        loadMessages();
    }

    public String msg(String key) {
        String prefix = messages.getString("prefix", "&8[&bkwokkuTerra&8] &r");
        String body = messages.getString(key, key);
        return color(prefix + body);
    }

    public String raw(String key) {
        return color(messages.getString(key, key));
    }

    public List<String> msgList(String key) {
        List<String> list = messages.getStringList(key);
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> colored = new ArrayList<>(list.size());
        for (String line : list) {
            colored.add(color(line));
        }
        return colored;
    }

    public static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    public Map<String, String> getManagedWorlds() {
        Map<String, String> result = new HashMap<>();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("managed-worlds");
        if (sec != null) {
            for (String worldName : sec.getKeys(false)) {
                result.put(worldName, sec.getString(worldName, "overworld"));
            }
        }
        return result;
    }

    public void registerManagedWorld(String name, String dimension) {
        plugin.getConfig().set("managed-worlds." + name, dimension);
        plugin.saveConfig();
    }

    public String getLanguage() { return language; }
    public boolean isVi() { return "vi".equals(language); }
    public boolean isVanillaStructures() { return vanillaStructures; }
    public boolean isVanillaMobs() { return vanillaMobs; }
    public int getSeaLevel() { return seaLevel; }
    public double getTerrainScale() { return terrainScale; }
    public boolean isFloatingIslands() { return floatingIslands; }
    public boolean isRealisticCaves() { return realisticCaves; }
    public double getStructureFrequency() { return structureFrequency; }
    public boolean isOverworldEnabled() { return overworldEnabled; }
    public boolean isNetherEnabled() { return netherEnabled; }
    public boolean isEndEnabled() { return endEnabled; }
    public boolean isAtmosphereEnabled() { return atmosphereEnabled; }
    public int getAtmosphereInterval() { return atmosphereInterval; }
    public boolean isBiomeToast() { return biomeToast; }
    public boolean isAmbientSounds() { return ambientSounds; }
}
