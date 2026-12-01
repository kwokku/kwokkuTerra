package com.kwokku.terra;

import com.kwokku.terra.boss.MobAndBossManager;
import com.kwokku.terra.command.KwokkuTerraCommand;
import com.kwokku.terra.config.PluginConfig;
import com.kwokku.terra.generator.EndGenerator;
import com.kwokku.terra.generator.NetherGenerator;
import com.kwokku.terra.generator.OverworldGenerator;
import com.kwokku.terra.structure.ChunkStructureListener;
import com.kwokku.terra.structure.LootHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Locale;

public class KwokkuTerraPlugin extends JavaPlugin {

    private PluginConfig pluginConfig;
    private LootHelper lootHelper;
    private MobAndBossManager mobAndBossManager;
    private ChunkStructureListener structureListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResourceIfMissing("messages_en.yml");
        saveResourceIfMissing("messages_vi.yml");

        this.pluginConfig = new PluginConfig(this);
        this.pluginConfig.reload();
        this.lootHelper = new LootHelper(this);
        this.mobAndBossManager = new MobAndBossManager(this);
        this.structureListener = new ChunkStructureListener(this, lootHelper, mobAndBossManager);

        Bukkit.getPluginManager().registerEvents(structureListener, this);
        Bukkit.getPluginManager().registerEvents(mobAndBossManager, this);
        this.mobAndBossManager.startTask();

        PluginCommand cmd = getCommand("kwokkuterra");
        if (cmd != null) {
            KwokkuTerraCommand executor = new KwokkuTerraCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        getLogger().info("kwokkuTerra v3.0.0 enabled - Earth Overworld, Horror Nether, End Overhaul, Upgraded Structures & 3-World Bosses.");
    }

    @Override
    public void onDisable() {
        if (mobAndBossManager != null) {
            mobAndBossManager.shutdown();
        }
    }

    private void saveResourceIfMissing(String name) {
        if (!new File(getDataFolder(), name).exists()) {
            saveResource(name, false);
        }
    }

    public PluginConfig getPluginConfig() {
        return pluginConfig;
    }

    public LootHelper getLootHelper() {
        return lootHelper;
    }

    public MobAndBossManager getMobAndBossManager() {
        return mobAndBossManager;
    }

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
