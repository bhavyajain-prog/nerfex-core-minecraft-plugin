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
            // Set name - Light Purple (Mythic rarity color in Minecraft)
            meta.setDisplayName(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Armored Elytra");

            // Set lore - Clean and minimal
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.DARK_PURPLE + "Armored Elytra");
            lore.add(ChatColor.DARK_GRAY + "A legendary fusion of freedom and protection");
            meta.setLore(lore);

            // Add custom model data for resource pack support
            meta.setCustomModelData(1);

            // Hide all attribute modifiers and enchantments in lore (we'll show them via
            // tooltip flags)
            meta.addItemFlags(
                    org.bukkit.inventory.ItemFlag.HIDE_UNBREAKABLE,
                    org.bukkit.inventory.ItemFlag.HIDE_DESTROYS,
                    org.bukkit.inventory.ItemFlag.HIDE_PLACED_ON);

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
                    0.1,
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

        World world = loc.getWorld();
        if (world == null)
            return;

        Location center = loc.clone().add(0.5, 1.2, 0.5);

        // Initial forging start sound and effect
        world.playSound(center, Sound.BLOCK_ANVIL_PLACE, 1.0f, 0.8f);
        world.playSound(center, Sound.ITEM_FIRECHARGE_USE, 0.7f, 0.5f);
        world.spawnParticle(Particle.EXPLOSION, center, 1);
        world.spawnParticle(Particle.SMOKE, center, 20, 0.3, 0.3, 0.3, 0.05);

        // Epic multi-stage forging animation
        BukkitTask particleTask = new BukkitRunnable() {
            int ticks = 0;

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

                double progress = elapsedTicks > 0 ? Math.min(1.0, (double) (ticks + elapsedTicks) / forgingTime)
                        : (double) ticks / forgingTime;

                // === STAGE 1: Diamond Foundation (0-25%) - Cyan/Blue/White ===
                if (progress < 0.25) {
                    stageDiamondFoundation(world, center, ticks);
                }
                // === STAGE 2: Elytra Integration (25-50%) - Purple/White/Light Blue ===
                else if (progress < 0.50) {
                    stageElytraIntegration(world, center, ticks);
                }
                // === STAGE 3: Netherite Fusion (50-75%) - Dark Red/Gray/Black ===
                else if (progress < 0.75) {
                    stageNetheriteFusion(world, center, ticks);
                }
                // === STAGE 4: Final Convergence (75-100%) - Gold/Rainbow/Epic ===
                else {
                    stageFinalConvergence(world, center, ticks, progress);
                }

                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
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

    // === STAGE 1: Diamond Foundation (0-25%) ===
    private void stageDiamondFoundation(World world, Location center, int ticks) {
        // Diamond crystallization - geometric patterns
        for (int i = 0; i < 4; i++) {
            double angle = (ticks * 0.1 + i * Math.PI / 2) % (2 * Math.PI);
            double radius = 0.8;
            double x = center.getX() + radius * Math.cos(angle);
            double z = center.getZ() + radius * Math.sin(angle);
            double y = center.getY() + Math.sin(ticks * 0.05) * 0.2;

            // Cyan diamond particles (main)
            world.spawnParticle(Particle.END_ROD, x, y, z, 1, 0, 0, 0, 0);
            world.spawnParticle(Particle.WAX_OFF, x, y, z, 2, 0.1, 0.1, 0.1, 0);
        }

        // Central diamond core pulse
        if (ticks % 8 == 0) {
            world.spawnParticle(Particle.END_ROD, center, 12, 0.4, 0.4, 0.4, 0.02);
            world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.4f, 1.8f);
        }

        // Crystallization sound effect
        if (ticks % 30 == 0) {
            world.playSound(center, Sound.BLOCK_GLASS_BREAK, 0.3f, 1.5f);
        }
    }

    // === STAGE 2: Elytra Integration (25-50%) ===
    private void stageElytraIntegration(World world, Location center, int ticks) {
        // Wing-like particle formations
        for (int wing = 0; wing < 2; wing++) {
            double wingOffset = (wing == 0) ? -1 : 1;
            for (int point = 0; point < 3; point++) {
                double wingAngle = Math.sin(ticks * 0.08) * 0.3;
                double x = center.getX() + wingOffset * (0.6 + point * 0.2) * Math.cos(wingAngle);
                double z = center.getZ() + (point * 0.3) * Math.sin(wingAngle);
                double y = center.getY() + Math.cos(ticks * 0.06 + point) * 0.15;

                // Purple/magenta particles for elytra wings
                world.spawnParticle(Particle.DRAGON_BREATH, x, y, z, 1, 0, 0, 0, 0);
                world.spawnParticle(Particle.GLOW, x, y, z, 1, 0, 0, 0, 0);
            }
        }

        // Feather particles floating up
        if (ticks % 5 == 0) {
            double rx = center.getX() + (Math.random() - 0.5) * 1.2;
            double rz = center.getZ() + (Math.random() - 0.5) * 1.2;
            world.spawnParticle(Particle.GLOW_SQUID_INK, rx, center.getY(), rz, 1, 0, 0.3, 0, 0.01);
        }

        // Wing flap sounds
        if (ticks % 25 == 0) {
            world.playSound(center, Sound.ENTITY_PHANTOM_FLAP, 0.5f, 1.2f);
            world.playSound(center, Sound.ENTITY_VEX_AMBIENT, 0.3f, 1.8f);
        }

        // Enchantment swirls
        if (ticks % 3 == 0) {
            world.spawnParticle(Particle.ENCHANT, center, 3, 0.6, 0.3, 0.6, 1);
        }
    }

    // === STAGE 3: Netherite Fusion (50-75%) ===
    private void stageNetheriteFusion(World world, Location center, int ticks) {
        // Intense forging effects - anvil hammering simulation
        double hammerPhase = Math.sin(ticks * 0.3);

        // Netherite colors: dark gray, black, crimson
        if (hammerPhase > 0.7) {
            // "Hammer strike" moment
            world.spawnParticle(Particle.LAVA, center, 8, 0.3, 0.1, 0.3, 0);
            world.spawnParticle(Particle.LARGE_SMOKE, center, 15, 0.4, 0.2, 0.4, 0.05);
            world.spawnParticle(Particle.SOUL_FIRE_FLAME, center, 6, 0.25, 0.25, 0.25, 0.02);

            if (ticks % 15 == 0) {
                world.playSound(center, Sound.BLOCK_ANVIL_USE, 0.8f, 0.7f + (float) Math.random() * 0.3f);
                world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 0.3f, 0.5f);
            }
        }

        // Molten metal drips
        if (ticks % 4 == 0) {
            double rx = center.getX() + (Math.random() - 0.5) * 0.6;
            double rz = center.getZ() + (Math.random() - 0.5) * 0.6;
            world.spawnParticle(Particle.DRIPPING_LAVA, rx, center.getY() + 0.5, rz, 1, 0, 0, 0, 0);
        }

        // Ancient debris particles (blackish-brown)
        for (int i = 0; i < 2; i++) {
            double angle = (ticks * 0.2 + i * Math.PI) % (2 * Math.PI);
            double x = center.getX() + 0.5 * Math.cos(angle);
            double z = center.getZ() + 0.5 * Math.sin(angle);
            world.spawnParticle(Particle.ASH, x, center.getY(), z, 2, 0.1, 0.1, 0.1, 0);
            world.spawnParticle(Particle.CRIMSON_SPORE, x, center.getY() + 0.3, z, 1, 0, 0, 0, 0);
        }

        // Forging heat ambience
        if (ticks % 20 == 0) {
            world.playSound(center, Sound.BLOCK_FIRE_AMBIENT, 0.6f, 0.6f);
            world.playSound(center, Sound.BLOCK_LAVA_POP, 0.4f, 0.8f);
        }
    }

    // === STAGE 4: Final Convergence (75-100%) ===
    private void stageFinalConvergence(World world, Location center, int ticks, double progress) {
        // All three materials merging into one - spectacular finale building up
        double intensity = (progress - 0.75) / 0.25; // 0 to 1 within this stage

        // Triple helix representing three materials
        for (int helix = 0; helix < 3; helix++) {
            double angle = (ticks * 0.15 + helix * 2 * Math.PI / 3) % (2 * Math.PI);
            double radius = 0.7 - (intensity * 0.2);
            double x = center.getX() + radius * Math.cos(angle);
            double z = center.getZ() + radius * Math.sin(angle);
            double y = center.getY() + Math.sin(angle * 2) * 0.3;

            // Each helix has its material color
            switch (helix) {
                case 0 -> // Diamond - cyan/white
                    world.spawnParticle(Particle.END_ROD, x, y, z, 1, 0, 0, 0, 0);
                case 1 -> // Elytra - purple
                    world.spawnParticle(Particle.DRAGON_BREATH, x, y, z, 1, 0, 0, 0, 0);
                default -> // Netherite - dark crimson
                    world.spawnParticle(Particle.SOUL_FIRE_FLAME, x, y, z, 1, 0, 0, 0, 0);
            }
        }

        // Central convergence point - intensifying energy
        world.spawnParticle(Particle.END_ROD, center, (int) (3 + intensity * 10), 0.2, 0.2, 0.2, 0.05);
        world.spawnParticle(Particle.GLOW, center, (int) (2 + intensity * 8), 0.15, 0.15, 0.15, 0);

        // Gold sparkles for legendary status
        if (ticks % 3 == 0) {
            world.spawnParticle(Particle.WAX_ON, center, 3, 0.4, 0.4, 0.4, 0);
        }

        // Enchantment magic
        if (ticks % 2 == 0) {
            world.spawnParticle(Particle.ENCHANT, center, 5, 0.5 * intensity, 0.5 * intensity, 0.5 * intensity, 2);
        }

        // Building tension sounds
        if (ticks % 20 == 0) {
            float pitch = 0.8f + (float) intensity * 0.8f;
            world.playSound(center, Sound.BLOCK_BEACON_AMBIENT, 0.5f * (float) intensity, pitch);
            world.playSound(center, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.6f, pitch);
        }

        // Near completion warning
        if (progress > 0.95 && ticks % 10 == 0) {
            world.spawnParticle(Particle.TOTEM_OF_UNDYING, center, 5, 0.3, 0.3, 0.3, 0.1);
            world.playSound(center, Sound.BLOCK_BELL_USE, 0.7f, 1.5f);
        }
    }

    private void completeForging(Location loc) {
        ForgingProcess process = activeForges.remove(loc);
        cancelTasks(loc);

        if (process == null)
            return;

        World world = loc.getWorld();
        if (world == null)
            return;

        Location dropLoc = loc.clone().add(0.5, 1.2, 0.5);

        // Epic completion sequence with proper sound design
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
                        // Convergence climax - all materials unite
                        world.spawnParticle(Particle.EXPLOSION, dropLoc, 3);
                        world.spawnParticle(Particle.WAX_ON, dropLoc, 30, 0.4, 0.4, 0.4, 0.15);
                        world.spawnParticle(Particle.END_ROD, dropLoc, 40, 0.5, 0.5, 0.5, 0.3);
                        world.spawnParticle(Particle.DRAGON_BREATH, dropLoc, 40, 0.5, 0.5, 0.5, 0.2);
                        world.spawnParticle(Particle.SOUL_FIRE_FLAME, dropLoc, 40, 0.5, 0.5, 0.5, 0.2);

                        // Completion sound - the final hammer strike
                        world.playSound(dropLoc, Sound.BLOCK_ANVIL_USE, 1.2f, 0.8f);
                        world.playSound(dropLoc, Sound.ENTITY_GENERIC_EXPLODE, 0.7f, 1.2f);
                        world.playSound(dropLoc, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.4f, 1.5f);
                    }
                    case 1 -> {
                        // Divine transformation
                        world.spawnParticle(Particle.TOTEM_OF_UNDYING, dropLoc, 80, 0.8, 0.8, 0.8, 0.3);
                        world.spawnParticle(Particle.END_ROD, dropLoc, 50, 0.6, 0.6, 0.6, 0.2);
                        world.spawnParticle(Particle.GLOW, dropLoc, 30, 0.5, 0.5, 0.5, 0.1);

                        // Mystical sounds
                        world.playSound(dropLoc, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.8f);
                        world.playSound(dropLoc, Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.3f);
                    }
                    case 2 -> {
                        // Create and drop the legendary item
                        ItemStack armoredElytra = createArmoredElytra(process.getElytra(), process.getChestplate());
                        world.dropItem(dropLoc, armoredElytra);

                        // Legendary reveal
                        world.spawnParticle(Particle.END_ROD, dropLoc, 60, 0.8, 0.8, 0.8, 0.25);
                        world.spawnParticle(Particle.WAX_ON, dropLoc, 40, 0.6, 0.6, 0.6, 0.1);
                        world.spawnParticle(Particle.ENCHANT, dropLoc, 30, 0.7, 0.7, 0.7, 2);

                        // Victory fanfare
                        world.playSound(dropLoc, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                        world.playSound(dropLoc, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
                        world.playSound(dropLoc, Sound.BLOCK_BELL_USE, 1.0f, 1.2f);
                    }
                    case 3 -> {
                        // Lingering aura - showing it's special
                        world.spawnParticle(Particle.END_ROD, dropLoc, 25, 0.5, 0.5, 0.5, 0.08);
                        world.spawnParticle(Particle.GLOW, dropLoc, 20, 0.4, 0.4, 0.4, 0.05);
                        world.spawnParticle(Particle.ENCHANT, dropLoc, 15, 0.6, 0.6, 0.6, 1.5);

                        world.playSound(dropLoc, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.8f, 1.3f);
                        world.playSound(dropLoc, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.5f);
                    }
                    case 4 -> {
                        // Final whisper - ambient ending
                        world.spawnParticle(Particle.GLOW, dropLoc, 15, 0.4, 0.4, 0.4, 0.02);
                        world.spawnParticle(Particle.ENCHANT, dropLoc, 10, 0.5, 0.5, 0.5, 1);

                        world.playSound(dropLoc, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 0.8f);
                    }
                    default -> {
                        cancel();
                        return;
                    }
                }

                stage++;
            }
        }.runTaskTimer(plugin, 0L, 8L);

        // Notify nearby players with clean message
        for (org.bukkit.entity.Player player : world.getPlayers()) {
            Location playerLoc = player.getLocation();
            if (playerLoc != null && playerLoc.distance(dropLoc) < 50) {
                player.sendMessage("");
                player.sendMessage(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "⚔ LEGENDARY CRAFT " +
                        ChatColor.GOLD + ChatColor.BOLD + "COMPLETE" + ChatColor.LIGHT_PURPLE + ChatColor.BOLD + " ⚔");
                player.sendMessage(ChatColor.GRAY + "An " + ChatColor.GOLD + "Armored Elytra" +
                        ChatColor.GRAY + " has been forged nearby!");
                player.sendMessage("");

                // Extra sound for nearby players
                player.playSound(playerLoc, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.0f);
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
