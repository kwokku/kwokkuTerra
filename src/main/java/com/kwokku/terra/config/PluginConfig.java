package com.kwokku.terra.config;

import com.kwokku.terra.KwokkuTerraPlugin;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public class PluginConfig {

    private final KwokkuTerraPlugin plugin;
    private FileConfiguration messages;

    public PluginConfig(KwokkuTerraPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        plugin.reloadConfig();
        String lang = plugin.getConfig().getString("language", "vi");
        File langFile = new File(plugin.getDataFolder(), "messages_" + lang + ".yml");
        if (!langFile.exists()) {
            langFile = new File(plugin.getDataFolder(), "messages_en.yml");
        }
        this.messages = YamlConfiguration.loadConfiguration(langFile);
    }

    public void setLanguage(String langCode) {
        String normalized = "en".equalsIgnoreCase(langCode) ? "en" : "vi";
        plugin.getConfig().set("language", normalized);
        plugin.saveConfig();
        reload();
    }

    public String msg(String key) {
        String prefix = messages.getString("prefix", "&8[&bkwokkuTerra&8] &r");
        String body = messages.getString(key, key);
        return ChatColor.translateAlternateColorCodes('&', prefix + body);
    }

    public int getSeaLevel() { return plugin.getConfig().getInt("overworld.sea-level", 63); }
    public int getBaseHeight() { return plugin.getConfig().getInt("overworld.base-height", 66); }
    public int getMountainBoost() { return plugin.getConfig().getInt("overworld.mountain-boost", 140); }
    public int getDeepOceanDepth() { return Math.max(18, Math.min(46, plugin.getConfig().getInt("overworld.deep-ocean-depth", 34))); }
    public boolean isRiversEnabled() { return plugin.getConfig().getBoolean("overworld.rivers", true); }
    public boolean isLuminousOceansEnabled() { return plugin.getConfig().getBoolean("overworld.luminous-oceans", true); }
    public boolean isMountainOverhangsEnabled() { return plugin.getConfig().getBoolean("overworld.mountain-overhangs", true); }
    public boolean isMountainWaterfallsEnabled() { return plugin.getConfig().getBoolean("overworld.mountain-waterfalls", true); }
    public boolean isDenseFractalTreesEnabled() { return plugin.getConfig().getBoolean("overworld.dense-fractal-trees", true); }
    public int getFractalTreeDensity() { return Math.max(1, Math.min(8, plugin.getConfig().getInt("overworld.fractal-tree-density", 4))); }
    public double getPlainsTreeChance() { return Math.max(0.0, Math.min(1.0, plugin.getConfig().getDouble("overworld.plains-tree-chance", 0.08))); }
    public double getSavannaTreeChance() { return Math.max(0.0, Math.min(1.0, plugin.getConfig().getDouble("overworld.savanna-tree-chance", 0.22))); }
    public double getSnowyTreeChance() { return Math.max(0.0, Math.min(1.0, plugin.getConfig().getDouble("overworld.snowy-tree-chance", 0.30))); }
    public double getPalmTreeChance() { return Math.max(0.0, Math.min(1.0, plugin.getConfig().getDouble("overworld.palm-tree-chance", 0.35))); }
    public boolean isChristmasModeEnabled() { return plugin.getConfig().getBoolean("overworld.christmas-mode", true); }
    public boolean isCustomSaplingGrowthEnabled() { return plugin.getConfig().getBoolean("overworld.custom-sapling-growth", true); }
    public boolean isClassicBiomesMerged() { return plugin.getConfig().getBoolean("overworld.classic-biomes-merged", true); }
    public boolean isExoticBiomesEnabled() { return plugin.getConfig().getBoolean("overworld.exotic-biomes-enabled", true); }
    public double getExoticBiomeRarity() { return Math.max(0.0, Math.min(1.0, plugin.getConfig().getDouble("overworld.exotic-biome-rarity", 0.30))); }
    public boolean isVietnamese() { return !"en".equalsIgnoreCase(plugin.getConfig().getString("language", "vi")); }
    public boolean isRichOresEnabled() { return plugin.getConfig().getBoolean("overworld.rich-ores", true); }
    public boolean isNaturalCavesEnabled() { return plugin.getConfig().getBoolean("overworld.natural-caves", true); }
    public boolean isCaveDecorationsEnabled() { return plugin.getConfig().getBoolean("overworld.cave-decorations", true); }
    public boolean isOverhaulMineshaftsEnabled() { return plugin.getConfig().getBoolean("overworld.overhaul-mineshafts", true); }
    public boolean isMineshaftHazardsEnabled() { return plugin.getConfig().getBoolean("overworld.mineshaft-hazards", true); }
    public boolean isMineshaftVaultsEnabled() { return plugin.getConfig().getBoolean("overworld.mineshaft-vaults", true); }
    public boolean isOverhaulRuinedPortalsEnabled() { return plugin.getConfig().getBoolean("overworld.overhaul-ruined-portals", true); }
    public boolean isOverhaulDesertTemplesEnabled() { return plugin.getConfig().getBoolean("overworld.overhaul-desert-temples", true); }
    public double getDesertTempleChance() { return Math.max(0.0, Math.min(0.05, plugin.getConfig().getDouble("overworld.desert-temple-chance", 0.0014))); }
    public double getOceanRuinChance() { return Math.max(0.0, Math.min(0.05, plugin.getConfig().getDouble("overworld.ocean-ruin-chance", 0.0045))); }
    public double getVillageClusterChance() { return Math.max(0.0, Math.min(0.10, plugin.getConfig().getDouble("overworld.village-cluster-chance", 0.0032))); }
    public double getOutpostComplexChance() { return Math.max(0.0, Math.min(0.10, plugin.getConfig().getDouble("overworld.outpost-complex-chance", 0.0022))); }
    public boolean isOverworldStructuresEnabled() { return plugin.getConfig().getBoolean("overworld.custom-structures", true); }
    public double getRuinSpawnChance() { return Math.max(0.001, Math.min(0.25, plugin.getConfig().getDouble("overworld.ruin-spawn-chance", 0.006))); }
    public boolean isBiomeShiftingStructuresEnabled() { return plugin.getConfig().getBoolean("overworld.biome-shifting-structures", false); }
    public int getBiomeShiftRadius() { return Math.max(4, Math.min(16, plugin.getConfig().getInt("overworld.biome-shift-radius", 7))); }
    public boolean isUpgradeVanillaOverworld() { return plugin.getConfig().getBoolean("overworld.upgrade-vanilla-structures", false); }
    public boolean isNetherStructuresEnabled() { return plugin.getConfig().getBoolean("nether.custom-structures", true); }
    public double getNetherRuinSpawnChance() { return Math.max(0.001, Math.min(0.25, plugin.getConfig().getDouble("nether.ruin-spawn-chance", 0.008))); }
    public boolean isUpgradeVanillaNether() { return plugin.getConfig().getBoolean("nether.upgrade-vanilla-structures", false); }
    public boolean isEndArenaOverhaul() { return plugin.getConfig().getBoolean("end.arena-overhaul", true); }
    public boolean isEndFortifiedCrystals() { return plugin.getConfig().getBoolean("end.fortified-crystals", true); }
    public boolean isEndDragonSupplyChests() { return plugin.getConfig().getBoolean("end.dragon-supply-chests", true); }
    public boolean isBetterEndIslands() { return plugin.getConfig().getBoolean("end.better-end-islands", true); }
    public boolean isEndStructuresEnabled() { return plugin.getConfig().getBoolean("end.custom-structures", true); }
    public double getEndRuinSpawnChance() { return Math.max(0.001, Math.min(0.25, plugin.getConfig().getDouble("end.ruin-spawn-chance", 0.009))); }
    public boolean isUpgradeVanillaEnd() { return plugin.getConfig().getBoolean("end.upgrade-vanilla-structures", false); }
    public boolean isStrengthenMobs() { return plugin.getConfig().getBoolean("mobs.strengthen-mobs", true); }
    public double getOverworldHpMult() { return plugin.getConfig().getDouble("mobs.overworld-hp-multiplier", 1.35); }
    public double getNetherHpMult() { return plugin.getConfig().getDouble("mobs.nether-hp-multiplier", 1.65); }
    public double getEndHpMult() { return plugin.getConfig().getDouble("mobs.end-hp-multiplier", 1.80); }
    public boolean isBossesEnabled() { return plugin.getConfig().getBoolean("mobs.bosses-enabled", true); }
    public boolean isBossNaturalSpawn() { return plugin.getConfig().getBoolean("mobs.boss-natural-spawn", true); }
}
