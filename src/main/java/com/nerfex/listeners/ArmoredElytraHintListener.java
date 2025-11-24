package com.nerfex.listeners;

import com.nerfex.NerfexCore;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ArmoredElytraHintListener implements Listener {

    private final NerfexCore plugin;
    private final Map<UUID, Long> lastHintTime = new HashMap<>();
    private static final long HINT_COOLDOWN = 300000; // 5 minutes in milliseconds

    public ArmoredElytraHintListener(NerfexCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player))
            return;

        Player player = (Player) event.getWhoClicked();
        new BukkitRunnable() {
            @Override
            public void run() {
                checkInventoryAndNotify(player);
            }
        }.runTaskLater(plugin, 2L);
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        new BukkitRunnable() {
            @Override
            public void run() {
                checkInventoryAndNotify(player);
            }
        }.runTaskLater(plugin, 2L);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        new BukkitRunnable() {
            @Override
            public void run() {
                checkInventoryAndNotify(player);
            }
        }.runTaskLater(plugin, 40L); // Delay 2 seconds after join
    }

    private void checkInventoryAndNotify(Player player) {
        if (!plugin.getConfig().getBoolean("armored-elytra.hints.enabled", true))
            return;

        // Check cooldown
        UUID uuid = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if (lastHintTime.containsKey(uuid)) {
            long timeSinceLastHint = currentTime - lastHintTime.get(uuid);
            if (timeSinceLastHint < HINT_COOLDOWN) {
                return; // Still in cooldown
            }
        }

        boolean hasElytra = false;
        boolean hasChestplate = false;
        boolean hasDiamondBlock = false;

        // Check inventory for required items (exclude armor slots)
        // Slots 0-35 are main inventory and hotbar (armor slots are 36-39)
        for (int i = 0; i < 36; i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item == null)
                continue;

            Material type = item.getType();
            switch (type) {
                case ELYTRA -> {
                    // Only count regular elytra, not armored elytra
                    if (!plugin.getArmoredElytraManager().isArmoredElytra(item)) {
                        hasElytra = true;
                    }
                }
                case NETHERITE_CHESTPLATE -> hasChestplate = true;
                case DIAMOND_BLOCK -> hasDiamondBlock = true;
                default -> {
                }
            }
        }

        // Count how many items they have
        int itemCount = (hasElytra ? 1 : 0) + (hasChestplate ? 1 : 0) + (hasDiamondBlock ? 1 : 0);

        if (itemCount == 0)
            return; // No relevant items

        // Send appropriate message
        if (itemCount == 3) {
            sendFullRecipeMessage(player);
        } else {
            sendPartialRecipeMessage(player, hasElytra, hasChestplate, hasDiamondBlock);
        }

        // Update last hint time
        lastHintTime.put(uuid, currentTime);
    }

    private void sendPartialRecipeMessage(Player player, boolean hasElytra, boolean hasChestplate,
            boolean hasDiamondBlock) {
        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "⚒ Armored Elytra Recipe ⚒");
        player.sendMessage(ChatColor.GRAY + "Combine elytra with armor for flight protection!");
        player.sendMessage("");
        player.sendMessage(getItemStatus(hasElytra, "Elytra"));
        player.sendMessage(getItemStatus(hasChestplate, "Netherite Chestplate"));
        player.sendMessage(getItemStatus(hasDiamondBlock, "Diamond Block"));
        player.sendMessage("");
        player.sendMessage(ChatColor.YELLOW + "Collect all items to see crafting instructions.");
        player.sendMessage("");
    }

    private void sendFullRecipeMessage(Player player) {
        long forgingTimeTicks = plugin.getConfig().getLong("armored-elytra.forging-time-ticks", 100);
        int forgingTimeSeconds = (int) (forgingTimeTicks / 20);

        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "⚒ ARMORED ELYTRA - READY TO CRAFT ⚒");
        player.sendMessage("");
        player.sendMessage(ChatColor.GREEN + "✓ You have all required items!");
        player.sendMessage("");
        player.sendMessage(ChatColor.AQUA + "" + ChatColor.BOLD + "How to Craft:");
        player.sendMessage(ChatColor.GRAY + "1. Find a " + ChatColor.WHITE + "Smithing Table");
        player.sendMessage(ChatColor.GRAY + "2. Drop all 3 items near it:");
        player.sendMessage(ChatColor.YELLOW + "   • Elytra");
        player.sendMessage(ChatColor.YELLOW + "   • Netherite Chestplate");
        player.sendMessage(ChatColor.YELLOW + "   • Diamond Block");
        player.sendMessage(ChatColor.GRAY + "3. Forging takes " + ChatColor.AQUA + forgingTimeSeconds + " seconds");
        player.sendMessage(ChatColor.GRAY + "4. The Armored Elytra will drop when ready!");
        player.sendMessage("");
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Features:");
        player.sendMessage(ChatColor.GREEN + "✓ Combined enchantments from both items");
        player.sendMessage(ChatColor.GREEN + "✓ Elytra flight + Chestplate protection");
        player.sendMessage("");
        player.sendMessage(ChatColor.RED + "" + ChatColor.BOLD + "⚠ Permanent Effects:");
        player.sendMessage(ChatColor.RED + "• Curse of Vanishing (cannot remove)");
        player.sendMessage(ChatColor.RED + "• Cannot add more enchantments");
        player.sendMessage(ChatColor.RED + "• Cannot undo the fusion");
        player.sendMessage("");
    }

    private String getItemStatus(boolean has, String itemName) {
        if (has) {
            return ChatColor.GREEN + "✓ " + ChatColor.WHITE + itemName;
        } else {
            return ChatColor.RED + "✗ " + ChatColor.GRAY + itemName;
        }
    }
}
