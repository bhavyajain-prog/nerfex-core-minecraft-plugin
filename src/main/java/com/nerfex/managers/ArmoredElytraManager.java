package com.nerfex.managers;

import com.nerfex.NerfexCore;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ArmoredElytraManager {

    private final NerfexCore plugin;
    private final Map<Location, ForgingProcess> activeForges = new HashMap<>();
    private final Map<Location, BukkitTask> particleTasks = new HashMap<>();
    private final Map<Location, BukkitTask> completionTasks = new HashMap<>();
    private final File dataFile;

    public ArmoredElytraManager(NerfexCore plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "forging_data.yml");
        loadForgingData();
    }

    public boolean isArmoredElytra(ItemStack item) {
        if (item == null || item.getType() != Material.ELYTRA)
            return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasLore())
            return false;
        List<String> lore = meta.getLore();
        return lore != null && lore.contains(ChatColor.DARK_PURPLE + "Armored Elytra");
    }

    public ItemStack createArmoredElytra(ItemStack elytra, ItemStack chestplate) {
        ItemStack armoredElytra = new ItemStack(Material.ELYTRA);
        ItemMeta meta = armoredElytra.getItemMeta();

        if (meta != null) {
            // Set name
            meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + "Armored Elytra");

            // Set lore
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.DARK_PURPLE + "Armored Elytra");
            lore.add(ChatColor.GRAY + "A fusion of protection and flight");
            lore.add("");
            lore.add(ChatColor.BLUE + "✦ Elytra + Netherite Protection");
            lore.add(ChatColor.RED + "⚠ Curse of Vanishing (Permanent)");
            lore.add(ChatColor.RED + "⚠ Cannot be further enchanted");
            meta.setLore(lore);

            // Add custom model data for resource pack support
            meta.setCustomModelData(1);

            // Combine enchantments from both items
            Map<Enchantment, Integer> combinedEnchants = new HashMap<>();

            // Add elytra enchantments
            ItemMeta elytraMeta = elytra.getItemMeta();
            if (elytraMeta != null) {
                combinedEnchants.putAll(elytraMeta.getEnchants());
            }

            // Add chestplate enchantments
            ItemMeta chestplateMeta = chestplate.getItemMeta();
            if (chestplateMeta != null) {
                Map<Enchantment, Integer> chestplateEnchants = chestplateMeta.getEnchants();
                for (Map.Entry<Enchantment, Integer> entry : chestplateEnchants.entrySet()) {
                    Enchantment ench = entry.getKey();
                    int level = entry.getValue();

                    // If enchantment exists, take higher level
                    if (combinedEnchants.containsKey(ench)) {
                        level = Math.max(level, combinedEnchants.get(ench));
                    }
                    combinedEnchants.put(ench, level);
                }
            }

            // Apply all enchantments
            for (Map.Entry<Enchantment, Integer> entry : combinedEnchants.entrySet()) {
                meta.addEnchant(entry.getKey(), entry.getValue(), true);
            }

            // Add permanent Curse of Vanishing
            meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);

            // Add armor attributes (same as Netherite Chestplate)
            // +8 Armor
            AttributeModifier armorModifier = new AttributeModifier(
                    NamespacedKey.minecraft("armor"),
                    8.0,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlotGroup.CHEST);
            meta.addAttributeModifier(Attribute.GENERIC_ARMOR, armorModifier);

            // +3 Armor Toughness
            AttributeModifier toughnessModifier = new AttributeModifier(
                    NamespacedKey.minecraft("armor_toughness"),
                    3.0,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlotGroup.CHEST);
            meta.addAttributeModifier(Attribute.GENERIC_ARMOR_TOUGHNESS, toughnessModifier);

            // +1 Knockback Resistance
            AttributeModifier knockbackModifier = new AttributeModifier(
                    NamespacedKey.minecraft("knockback_resistance"),
                    1.0,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlotGroup.CHEST);
            meta.addAttributeModifier(Attribute.GENERIC_KNOCKBACK_RESISTANCE, knockbackModifier);

            armoredElytra.setItemMeta(meta);
        }

        return armoredElytra;
    }

    public boolean startForging(Location smithingTable, ItemStack elytra, ItemStack chestplate,
            ItemStack diamondBlock) {
        if (activeForges.containsKey(smithingTable)) {
            return false; // Already forging at this location
        }

        long currentTime = System.currentTimeMillis();
        ForgingProcess process = new ForgingProcess(smithingTable, elytra, chestplate, diamondBlock, currentTime);
        activeForges.put(smithingTable, process);

        // Start animation and countdown
        startForgingAnimation(process);

        // Save immediately
        saveForgingData();

        return true;
    }

    private void startForgingAnimation(ForgingProcess process) {
        Location loc = process.getLocation();
        long forgingTime = getForgingTimeTicks();

        // Calculate remaining time if this is a resumed process
        long elapsedMillis = System.currentTimeMillis() - process.getStartTime();
        long elapsedTicks = elapsedMillis / 50; // 50ms per tick
        long remainingTicks = Math.max(0, forgingTime - elapsedTicks);

        // Cancel existing tasks if any
        cancelTasks(loc);

        // Enhanced particle animation task
        BukkitTask particleTask = new BukkitRunnable() {
            int ticks = 0;
            final double goldenRatio = 1.618033988749;

            @Override
            public void run() {
                if (!activeForges.containsKey(loc)) {
                    cancel();
                    return;
                }

                World world = loc.getWorld();
                if (world == null) {
                    cancel();
                    return;
                }

                Location center = loc.clone().add(0.5, 1.2, 0.5);
                double progress = elapsedTicks > 0 ? Math.min(1.0, (double) (ticks + elapsedTicks) / forgingTime) : 0.0;

                // Multi-layer spiral effect using golden ratio
                for (int layer = 0; layer < 2; layer++) {
                    double angle = (ticks * 0.15 * goldenRatio + layer * Math.PI) % (2 * Math.PI);
                    double radius = 0.6 - (layer * 0.2);
                    double x = center.getX() + radius * Math.cos(angle);
                    double z = center.getZ() + radius * Math.sin(angle);
                    double y = center.getY() + (Math.sin(ticks * 0.08) * 0.25);

                    // Main spiral particles
                    world.spawnParticle(Particle.FLAME, x, y, z, 1, 0, 0, 0, 0);
                    world.spawnParticle(Particle.SOUL_FIRE_FLAME, x, y + 0.1, z, 1, 0, 0, 0, 0);
                }

                // Enchantment effect
                world.spawnParticle(Particle.ENCHANT, center, 4, 0.35, 0.35, 0.35, 1);

                // Floating sparkles
                if (ticks % 3 == 0) {
                    double sparkleX = center.getX() + (Math.random() - 0.5) * 0.8;
                    double sparkleZ = center.getZ() + (Math.random() - 0.5) * 0.8;
                    double sparkleY = center.getY() + Math.random() * 0.6;
                    world.spawnParticle(Particle.END_ROD, sparkleX, sparkleY, sparkleZ, 1, 0, 0.05, 0, 0);
                }

                // Progress-based effects (every 25% completion)
                int progressPercentage = (int) (progress * 100);
                if (progressPercentage > 0 && progressPercentage % 25 == 0 && ticks % 10 == 0) {
                    world.spawnParticle(Particle.FIREWORK, center, 15, 0.4, 0.4, 0.4, 0.1);
                }

                // Near completion effect (last 20%)
                if (progress > 0.8) {
                    world.spawnParticle(Particle.TOTEM_OF_UNDYING, center, 2, 0.3, 0.3, 0.3, 0.05);
                    if (ticks % 20 == 0) {
                        world.playSound(center, Sound.BLOCK_ANVIL_USE, 0.3f, 1.5f + (float) progress * 0.5f);
                    }
                }

                // Periodic sound for immersion
                if (ticks % 40 == 0) {
                    world.playSound(center, Sound.BLOCK_FIRE_AMBIENT, 0.4f, 0.8f);
                }

                ticks += 2; // Run every 2 ticks for smoother animation
            }
        }.runTaskTimer(plugin, 0L, 2L);
        particleTasks.put(loc, particleTask);

        // Completion task
        BukkitTask completionTask = new BukkitRunnable() {
            @Override
            public void run() {
                completeForging(loc);
            }
        }.runTaskLater(plugin, remainingTicks);
        completionTasks.put(loc, completionTask);
    }

    private void completeForging(Location loc) {
        ForgingProcess process = activeForges.remove(loc);
        cancelTasks(loc);

        if (process == null)
            return;

        World world = loc.getWorld();
        if (world == null)
            return;

        // Create the armored elytra
        ItemStack armoredElytra = createArmoredElytra(process.getElytra(), process.getChestplate());

        // Drop at the smithing table location
        Location dropLoc = loc.clone().add(0.5, 1.2, 0.5);
        world.dropItem(dropLoc, armoredElytra);

        // Enhanced success effects with multi-stage animation
        new BukkitRunnable() {
            int stage = 0;

            @Override
            public void run() {
                if (world == null) {
                    cancel();
                    return;
                }

                switch (stage) {
                    case 0 -> {
                        // Initial explosion burst
                        world.spawnParticle(Particle.EXPLOSION, dropLoc, 1);
                        world.spawnParticle(Particle.SOUL_FIRE_FLAME, dropLoc, 20, 0.3, 0.3, 0.3, 0.05);
                        world.playSound(dropLoc, Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.5f);
                    }
                    case 1 -> {
                        // Totem burst
                        world.spawnParticle(Particle.TOTEM_OF_UNDYING, dropLoc, 60, 0.6, 0.6, 0.6, 0.25);
                        world.spawnParticle(Particle.END_ROD, dropLoc, 30, 0.5, 0.5, 0.5, 0.15);
                        world.playSound(dropLoc, Sound.BLOCK_ANVIL_USE, 1.0f, 1.0f);
                    }
                    case 2 -> {
                        // Success sound and sparkles
                        world.spawnParticle(Particle.FIREWORK, dropLoc, 40, 0.7, 0.7, 0.7, 0.2);
                        world.playSound(dropLoc, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                    }
                    case 3 -> {
                        // Final ambient effect
                        world.spawnParticle(Particle.ENCHANT, dropLoc, 20, 0.5, 0.5, 0.5, 2);
                        world.playSound(dropLoc, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.7f, 1.2f);
                    }
                    default -> {
                        cancel();
                        return;
                    }
                }

                stage++;
            }
        }.runTaskTimer(plugin, 0L, 5L);

        // Notify nearby players
        for (org.bukkit.entity.Player player : world.getPlayers()) {
            Location playerLoc = player.getLocation();
            if (playerLoc != null && playerLoc.distance(dropLoc) < 50) {
                player.sendMessage("");
                player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "⚒ " +
                        ChatColor.YELLOW + "An Armored Elytra has been forged!");
                player.sendMessage(ChatColor.GRAY + "The fusion is complete!");
                player.sendMessage("");
            }
        }

        // Save data after completion
        saveForgingData();
    }

    public boolean isForging(Location loc) {
        return activeForges.containsKey(loc);
    }

    public long getForgingTimeTicks() {
        return plugin.getConfig().getLong("armored-elytra.forging-time-ticks", 100);
    }

    public void cancelForging(Location loc) {
        activeForges.remove(loc);
        cancelTasks(loc);
        saveForgingData();
    }

    private void cancelTasks(Location loc) {
        BukkitTask particleTask = particleTasks.remove(loc);
        if (particleTask != null) {
            particleTask.cancel();
        }

        BukkitTask completionTask = completionTasks.remove(loc);
        if (completionTask != null) {
            completionTask.cancel();
        }
    }

    public void saveForgingData() {
        FileConfiguration config = new YamlConfiguration();

        int index = 0;
        for (Map.Entry<Location, ForgingProcess> entry : activeForges.entrySet()) {
            Location loc = entry.getKey();
            ForgingProcess process = entry.getValue();

            String path = "forges." + index;
            World world = loc.getWorld();
            if (world == null) {
                continue;
            }
            config.set(path + ".world", world.getName());
            config.set(path + ".x", loc.getBlockX());
            config.set(path + ".y", loc.getBlockY());
            config.set(path + ".z", loc.getBlockZ());
            config.set(path + ".startTime", process.getStartTime());
            config.set(path + ".elytra", process.getElytra());
            config.set(path + ".chestplate", process.getChestplate());
            config.set(path + ".diamondBlock", process.getDiamondBlock());

            index++;
        }

        try {
            config.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe(() -> "Failed to save forging data: " + e.getMessage());
        }
    }

    private void loadForgingData() {
        if (!dataFile.exists()) {
            return;
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(dataFile);

        if (!config.contains("forges")) {
            return;
        }

        var forgesSection = config.getConfigurationSection("forges");
        if (forgesSection == null) {
            return;
        }

        for (String key : forgesSection.getKeys(false)) {
            String path = "forges." + key;

            try {
                String worldName = config.getString(path + ".world");
                int x = config.getInt(path + ".x");
                int y = config.getInt(path + ".y");
                int z = config.getInt(path + ".z");
                long startTime = config.getLong(path + ".startTime");

                World world = worldName != null ? Bukkit.getWorld(worldName) : null;
                if (world == null) {
                    plugin.getLogger().warning(() -> "World " + worldName + " not found, skipping forging process");
                    continue;
                }

                Location loc = new Location(world, x, y, z);
                ItemStack elytra = config.getItemStack(path + ".elytra");
                ItemStack chestplate = config.getItemStack(path + ".chestplate");
                ItemStack diamondBlock = config.getItemStack(path + ".diamondBlock");

                if (elytra == null || chestplate == null || diamondBlock == null) {
                    plugin.getLogger().warning("Invalid items in forging data, skipping");
                    continue;
                }

                // Check if forging should already be complete
                long forgingTime = plugin.getConfig().getLong("armored-elytra.forging-time-ticks", 24000);
                long elapsedMillis = System.currentTimeMillis() - startTime;
                long elapsedTicks = elapsedMillis / 50;

                if (elapsedTicks >= forgingTime) {
                    // Complete immediately
                    ForgingProcess process = new ForgingProcess(loc, elytra, chestplate, diamondBlock, startTime);
                    activeForges.put(loc, process);
                    completeForging(loc);
                    plugin.getLogger()
                            .info(() -> "Completed forging process at " + loc + " (was ready during downtime)");
                } else {
                    // Resume forging
                    ForgingProcess process = new ForgingProcess(loc, elytra, chestplate, diamondBlock, startTime);
                    activeForges.put(loc, process);
                    startForgingAnimation(process);
                    plugin.getLogger().info(() -> "Resumed forging process at " + loc);
                }

            } catch (Exception e) {
                plugin.getLogger().warning(() -> "Error loading forging process: " + e.getMessage());
            }
        }

        // Clear the file after loading
        dataFile.delete();
    }

    public void shutdown() {
        // Cancel all tasks
        for (Location loc : new HashSet<>(activeForges.keySet())) {
            cancelTasks(loc);
        }

        // Save data
        saveForgingData();
    }

    // Inner class to track forging process
    private static class ForgingProcess {
        private final Location location;
        private final ItemStack elytra;
        private final ItemStack chestplate;
        private final ItemStack diamondBlock;
        private final long startTime;

        public ForgingProcess(Location location, ItemStack elytra, ItemStack chestplate, ItemStack diamondBlock,
                long startTime) {
            this.location = location;
            this.elytra = elytra.clone();
            this.chestplate = chestplate.clone();
            this.diamondBlock = diamondBlock.clone();
            this.startTime = startTime;
        }

        public Location getLocation() {
            return location;
        }

        public ItemStack getElytra() {
            return elytra;
        }

        public ItemStack getChestplate() {
            return chestplate;
        }

        public ItemStack getDiamondBlock() {
            return diamondBlock;
        }

        public long getStartTime() {
            return startTime;
        }
    }
}
