package com.nerfex.listeners;

import com.nerfex.NerfexCore;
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

        // Update last hint time (no messages sent, just cooldown tracking)
        lastHintTime.put(uuid, currentTime);
    }
}
