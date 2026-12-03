package com.kwokku.terra;

import com.kwokku.terra.biome.ClassicBiomeCatalog;
import com.kwokku.terra.boss.MobAndBossManager;
import com.kwokku.terra.command.KwokkuTerraCommand;
import com.kwokku.terra.config.PluginConfig;
import com.kwokku.terra.end.EndArenaUpgrader;
import com.kwokku.terra.generator.EndGenerator;
import com.kwokku.terra.generator.NetherGenerator;
import com.kwokku.terra.generator.OverworldGenerator;
import com.kwokku.terra.hud.BiomeHudManager;
import com.kwokku.terra.structure.BlueprintLoader;
import com.kwokku.terra.structure.ChunkStructureListener;
import com.kwokku.terra.structure.LootHelper;
import com.kwokku.terra.structure.MineshaftOverhaulManager;
import com.kwokku.terra.structure.DesertTempleOverhaulManager;
import com.kwokku.terra.structure.RuinedPortalOverhaulManager;
import com.kwokku.terra.tree.SaplingGrowthListener;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Locale;

public class KwokkuTerraPlugin extends JavaPlugin {

    private PluginConfig pluginConfig;
    private ClassicBiomeCatalog classicBiomeCatalog;
    private BlueprintLoader blueprintLoader;
    private LootHelper lootHelper;
    private MobAndBossManager mobAndBossManager;
    private EndArenaUpgrader endArenaUpgrader;
    private BiomeHudManager biomeHudManager;
    private ChunkStructureListener structureListener;
    private SaplingGrowthListener saplingGrowthListener;
    private MineshaftOverhaulManager mineshaftOverhaulManager;
    private RuinedPortalOverhaulManager ruinedPortalOverhaulManager;
    private DesertTempleOverhaulManager desertTempleOverhaulManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResourceIfMissing("messages_en.yml");
        saveResourceIfMissing("messages_vi.yml");

        this.pluginConfig = new PluginConfig(this);
        this.pluginConfig.reload();

        this.classicBiomeCatalog = new ClassicBiomeCatalog();
        this.blueprintLoader = new BlueprintLoader(this);
        this.blueprintLoader.loadAll();

        this.lootHelper = new LootHelper(this);
        this.mobAndBossManager = new MobAndBossManager(this);
        this.endArenaUpgrader = new EndArenaUpgrader(this, lootHelper);
        this.biomeHudManager = new BiomeHudManager(this);
        this.mineshaftOverhaulManager = new MineshaftOverhaulManager(this, blueprintLoader, lootHelper, mobAndBossManager);
        this.ruinedPortalOverhaulManager = new RuinedPortalOverhaulManager(this, lootHelper);
        this.desertTempleOverhaulManager = new DesertTempleOverhaulManager(this, lootHelper, mobAndBossManager);
        this.structureListener = new ChunkStructureListener(this, blueprintLoader, lootHelper, mobAndBossManager, endArenaUpgrader, mineshaftOverhaulManager, ruinedPortalOverhaulManager, desertTempleOverhaulManager);
        this.saplingGrowthListener = new SaplingGrowthListener(this);

        Bukkit.getPluginManager().registerEvents(structureListener, this);
        Bukkit.getPluginManager().registerEvents(mobAndBossManager, this);
        Bukkit.getPluginManager().registerEvents(endArenaUpgrader, this);
        Bukkit.getPluginManager().registerEvents(biomeHudManager, this);
        Bukkit.getPluginManager().registerEvents(saplingGrowthListener, this);
        Bukkit.getPluginManager().registerEvents(mineshaftOverhaulManager, this);

        this.mobAndBossManager.startTask();
        this.biomeHudManager.startTask();

        for (World w : Bukkit.getWorlds()) {
            if (w.getEnvironment() == World.Environment.THE_END) {
                Bukkit.getScheduler().runTaskLater(this, () -> endArenaUpgrader.upgradeMainArena(w, false), 40L);
            }
        }

        PluginCommand cmd = getCommand("kwokkuterra");
        if (cmd != null) {
            KwokkuTerraCommand executor = new KwokkuTerraCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        getLogger().info("kwokkuTerra v5.7.1 enabled - Majestic Terralith-style 3D mountains & high-risk rich abandoned mineshaft overhaul.");
    }

    @Override
    public void onDisable() {
        if (mobAndBossManager != null) mobAndBossManager.shutdown();
        if (biomeHudManager != null) biomeHudManager.shutdown();
    }

    private void saveResourceIfMissing(String name) {
        if (!new File(getDataFolder(), name).exists()) {
            saveResource(name, false);
        }
    }

    public PluginConfig getPluginConfig() { return pluginConfig; }
    public ClassicBiomeCatalog getClassicBiomeCatalog() { return classicBiomeCatalog; }
    public BlueprintLoader getBlueprintLoader() { return blueprintLoader; }
    public LootHelper getLootHelper() { return lootHelper; }
    public MobAndBossManager getMobAndBossManager() { return mobAndBossManager; }
    public EndArenaUpgrader getEndArenaUpgrader() { return endArenaUpgrader; }
    public BiomeHudManager getBiomeHudManager() { return biomeHudManager; }
    public DesertTempleOverhaulManager getDesertTempleOverhaulManager() { return desertTempleOverhaulManager; }

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        String key = (id == null ? "overworld" : id).trim().toLowerCase(Locale.ROOT);
        return switch (key) {
            case "nether", "the_nether" -> new NetherGenerator(this);
            case "end", "the_end" -> new EndGenerator(this);
            default -> new OverworldGenerator(this);
        };
    }
}
