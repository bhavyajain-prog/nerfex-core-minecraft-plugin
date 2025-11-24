# NerfexCore Copilot Instructions

## Project Overview

NerfexCore is a Spigot/Paper Minecraft plugin (1.21+, Java 21) providing:

- **Custom Tab Menu**: Animated headers/footers with live player stats (TPS, ping, player count)
- **Armored Elytra System**: Physical smithing table crafting mechanic with time-based forging animations
- **Player Experience**: Starter kits, custom join/quit messages, smart recipe hints

## Architecture

### Plugin Structure

- **Main Plugin**: `NerfexCore.java` - Singleton pattern, manager initialization, conditional feature loading
- **Managers**: Core business logic and state management
  - `TabManager`: Scheduled tab list updates (configurable interval, default 40 ticks)
  - `ArmoredElytraManager`: Forging process state, persistent data storage (`forging_data.yml`)
- **Listeners**: Event-driven mechanics (player join, smithing table interaction, item drops)
- **Commands**: Admin tools with permission gates (`nerfexcore.reload`, `nerfexcore.give.armored_elytra`)

### Key Design Patterns

1. **Manager Pattern**: Separate concerns - TabManager for UI, ArmoredElytraManager for item crafting
2. **Event-Driven**: Listeners react to Bukkit events (e.g., `SmithingTableListener` monitors dropped items near tables)
3. **Persistent State**: YAML-based data storage for resuming multi-day forging processes across server restarts
4. **Reflection for Internals**: `TabManager` uses reflection to access NMS ping/TPS (see `getPing()` and `getTPS()`)

## Critical Implementation Details

### Armored Elytra Forging Mechanics

- **Trigger**: Drop netherite chestplate + elytra + diamond block on smithing table (within 1 block horizontally, Y+1 above table)
- **Validation**: `ArmoredElytraManager.isArmoredElytra()` prevents using already-crafted armored elytra in recipes
- **Process**: Time-based forging (configurable `forging-time-ticks` in config, default 100 ticks = 5 seconds)
- **Persistence**: `ForgingProcess` inner class tracks state; saved to `forging_data.yml` for crash recovery
- **Animation**: Golden ratio spiral particles running on scheduled tasks (runs every 2 ticks)
  - Main spiral: `Particle.FLAME`, `SOUL_FIRE_FLAME`
  - Effects: `Particle.ENCHANT`, `PARTICLE.END_ROD`, `Particle.FIREWORK`, `Particle.TOTEM_OF_UNDYING`
- **Completion Effects**: 4-stage animation (5 ticks between stages) with proper cancellation via `default` case
- **Result**: Elytra with netherite chestplate attributes (+8 armor, +3 toughness, +1 knockback resistance), combined enchantments, permanent Curse of Vanishing
- **Hints**: `ArmoredElytraHintListener` detects recipe items in inventory (excludes armored elytra), 5-minute cooldown

**Important**: Detection logic in `SmithingTableListener.checkNearbyItems()` filters items strictly on table's top surface (Y coordinate check) and includes early exit if fewer than 3 items found.

### Tab List System

- **Update Cycle**: `BukkitScheduler.runTaskTimer()` with interval from `tab.update-interval`
- **Placeholders**: `%player%`, `%ping%`, `%online%`, `%max%`, `%world%`, `%tps%`, `%animation%`
- **Animation**: Frame cycling via modulo operator (`animationFrame = (animationFrame + 1) % frames.size()`)
- **Reflection Gotcha**: TPS retrieval accesses `MinecraftServer.recentTps` field; may break across major version updates

### Configuration-Driven Features

All features toggle via `config.yml`:

- `armored-elytra.enabled`: Conditional listener registration in `NerfexCore.onEnable()`
- `starter-kit.enabled`: First-join item grants in `PlayerListener`
- `tab.animations.enabled`: Animation frame processing guard

## Development Workflow

### Building

```bash
mvn clean package
# Output: target/NerfexCore-1.1.0.jar
# Maven filtering enabled for version substitution in plugin.yml
```

**Note**: Maven Guice warnings about `sun.misc.Unsafe` are system-level (from Maven itself, not project code) and can be safely ignored.

## Minecraft 1.21 API Changes

### Particle System

When working with particles, use the 1.21 renamed/fixed enums:

- ✅ `Particle.ENCHANT` (was `ENCHANTMENT_TABLE`)
- ✅ `Particle.FIREWORK` (was `FIREWORKS_SPARK`)
- ✅ `Particle.TOTEM_OF_UNDYING` (was `TOTEM`)
- ✅ `Particle.EXPLOSION` (replaces `EXPLOSION_EMITTER` which requires Color in 1.21.10+)
- ⚠️ Avoid `Particle.FLASH` and `Particle.EXPLOSION_EMITTER` - both require `Color` parameter in 1.21.10+

### AttributeModifier Constructor

Use `NamespacedKey` and `EquipmentSlotGroup` instead of UUID and EquipmentSlot:

```java
// ✅ Correct (1.21+)
AttributeModifier mod = new AttributeModifier(
    NamespacedKey.minecraft("armor"),
    8.0,
    AttributeModifier.Operation.ADD_NUMBER,
    EquipmentSlotGroup.CHEST
);

// ❌ Deprecated (pre-1.21)
AttributeModifier mod = new AttributeModifier(
    UUID.randomUUID(),
    "generic.armor",
    8.0,
    AttributeModifier.Operation.ADD_NUMBER,
    EquipmentSlot.CHEST
);
```

### Testing

- No unit tests currently; manual testing on Paper/Spigot 1.21+ server
- Test armored elytra: `/givearmoredelytra <player>` or drop items on smithing table
- Verify tab updates: Join server, check `/tabmenu reload` after config changes

### Best Practices & Conventions

- **Java Version**: Requires Java 21 (configured in `pom.xml`)
- **API Compatibility**: Target Spigot/Paper 1.21+ API
- **Version Updates**: When updating Minecraft versions, check for particle/attribute API changes
- **Commit Messages**: Follow conventional commits format (`feat:`, `fix:`, `refactor:`, etc.)
- **Code Style**: Use Java 17+ features (records, pattern matching, text blocks where appropriate)
- **Logging**: Use lambda suppliers for INFO logs to avoid string concatenation overhead
- **Null Safety**: Always check `Player.getLocation()`, `ItemStack.getItemMeta()`, `World.getWorld()` for null
- **Task Cancellation**: Use `default` case in switch statements for scheduled task cleanup

### Common Tasks

1. **Add new placeholder**: Extend `TabManager.replacePlaceholders()`, document in config comments
2. **New command**: Implement `CommandExecutor`, register in `plugin.yml` and `NerfexCore.onEnable()`
3. **Modify forging time**: Edit `armored-elytra.forging-time-ticks` (20 ticks = 1 second)
4. **Add particles**: Verify particle doesn't require extra data (Color, DustOptions, etc.) in current MC version

### Common Tasks

1. **Add new placeholder**: Extend `TabManager.replacePlaceholders()`, document in config comments
2. **New command**: Implement `CommandExecutor`, register in `plugin.yml` and `NerfexCore.onEnable()`
3. **Modify forging time**: Edit `armored-elytra.forging-time-ticks` (20 ticks = 1 second, 24000 = 1 MC day)

## Code Conventions

### Null Safety

Always check nulls for:

- `Player.getWorld()` (can be null in edge cases)
- `ItemStack.getItemMeta()` (null for items like AIR)
- `getCommand()` returns (null if not defined in plugin.yml)

Example: `NerfexCore.onEnable()` wraps command registration in null checks.

### Reflection Patterns

When accessing NMS/CraftBukkit internals:

```java
try {
    Object handle = player.getClass().getMethod("getHandle").invoke(player);
    return (int) handle.getClass().getField("ping").get(handle);
} catch (Exception e) {
    return 0; // Graceful degradation
}
```

### Color Codes

Use `&` codes (e.g., `&b`, `&7`), translate with `ChatColor.translateAlternateColorCodes('&', text)`.

## File References

- **Forging logic**: `ArmoredElytraManager.startForging()`, `SmithingTableListener.checkNearbyItems()`
- **Particle effects**: `ArmoredElytraManager.startForgingAnimation()` - golden ratio spiral math
- **Data persistence**: `ArmoredElytraManager.saveForgingData()` / `loadForgingData()`
- **Optimization notes**: See `OPTIMIZATION_GUIDE.md` for detailed architecture documentation
