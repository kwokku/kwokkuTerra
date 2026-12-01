# kwokkuTerra

**Ultra-lightweight (~100 KB JAR) procedural custom terrain generator** for Minecraft SMP servers, built with pure Bukkit/Spigot WorldGen API (zero NMS) for seamless compatibility across **1.19.x – 1.21.x – 26.x** on **Bukkit, Spigot, Paper, and Purpur** (100% GeyserMC / Bedrock friendly).

## Setup on Your Server

### Option A: Replace Default Worlds (`bukkit.yml`)
```yaml
worlds:
  world:
    generator: kwokkuTerra:overworld
  world_nether:
    generator: kwokkuTerra:nether
  world_the_end:
    generator: kwokkuTerra:end
```

### Option B: Create Extra Custom Worlds In-Game
```text
/kt create smp_world overworld
/kt create smp_nether nether
/kt create smp_end end
/kt tp smp_world
```

## Commands & Permissions

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/kt info` | View current world, coordinates, and exotic biome | `kwokkuterra.use` |
| `/kt biome` | View detailed description of current biome | `kwokkuterra.use` |
| `/kt locate <sanctum\|biome>` | Find nearest End Rift Sanctum or custom biome | `kwokkuterra.use` |
| `/kt hud` | Toggle biome discovery HUD & ambient particles | `kwokkuterra.use` |
| `/kt create <name> <overworld\|nether\|end> [seed]` | Create a new kwokkuTerra world | `kwokkuterra.admin` |
| `/kt tp <world>` | Safely teleport to a world | `kwokkuterra.admin` |
| `/kt lang <en\|vi>` | Switch plugin language (English / Vietnamese) | `kwokkuterra.admin` |
| `/kt reload` | Reload `config.yml` and messages | `kwokkuterra.admin` |
