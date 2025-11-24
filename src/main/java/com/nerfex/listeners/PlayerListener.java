package com.nerfex.listeners;

import com.nerfex.NerfexCore;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class PlayerListener implements Listener {

    private final NerfexCore plugin;

    public PlayerListener(NerfexCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Give starter kit to first-time players
        if (!player.hasPlayedBefore() && plugin.getConfig().getBoolean("starter-kit.enabled", true)) {
            giveStarterKit(player);
        }

        // Custom join message
        if (plugin.getConfig().getBoolean("messages.join.enabled", true)) {
            String message;

            // Check if it's first join
            if (!player.hasPlayedBefore() &&
                    plugin.getConfig().getBoolean("messages.join.first-join.enabled", true)) {
                message = plugin.getConfig().getString("messages.join.first-join.format",
                        "&8[&a★&8] &6Welcome &b%player% &6to &fNerfex World &6for the first time! &e✨");
            } else {
                message = plugin.getConfig().getString("messages.join.format",
                        "&8[&a+&8] &b%player% &7joined &fNerfex World");
            }

            message = replacePlaceholders(message, player);
            event.setJoinMessage(colorize(message));
        }

        // Update tab list for the joining player immediately
        plugin.getTabManager().updateTabList(player);

        // Update tab list for all other players (to reflect new player count)
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            plugin.getServer().getOnlinePlayers().forEach(
                    p -> plugin.getTabManager().updateTabList(p));
        }, 5L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // Custom quit message
        if (plugin.getConfig().getBoolean("messages.quit.enabled", true)) {
            String message = plugin.getConfig().getString("messages.quit.format",
                    "&8[&c-&8] &b%player% &7left &fNerfex World");
            message = replacePlaceholders(message, player);
            event.setQuitMessage(colorize(message));
        }

        // Update tab list for all remaining players (to reflect updated player count)
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            plugin.getServer().getOnlinePlayers().forEach(
                    p -> plugin.getTabManager().updateTabList(p));
        }, 5L);
    }

    private String replacePlaceholders(String text, Player player) {
        text = text.replace("%player%", player.getName());
        text = text.replace("%online%", String.valueOf(plugin.getServer().getOnlinePlayers().size()));
        text = text.replace("%max%", String.valueOf(plugin.getServer().getMaxPlayers()));
        return text;
    }

    private String colorize(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private void giveStarterKit(Player player) {
        List<String> items = plugin.getConfig().getStringList("starter-kit.items");

        for (String itemString : items) {
            String[] parts = itemString.split(":");
            if (parts.length != 2)
                continue;

            try {
                Material material = Material.valueOf(parts[0]);
                int amount = Integer.parseInt(parts[1]);

                ItemStack item = new ItemStack(material, amount);
                player.getInventory().addItem(item);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning(() -> "Invalid starter kit item: " + itemString);
            }
        }

        // Send welcome message
        if (plugin.getConfig().getBoolean("starter-kit.message.enabled", true)) {
            String message = plugin.getConfig().getString("starter-kit.message.text",
                    "&a&l[STARTER KIT] &7You received basic tools and food to begin your adventure!");
            player.sendMessage(colorize(message));
        }
    }
}