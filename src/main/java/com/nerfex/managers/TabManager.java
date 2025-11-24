package com.nerfex.managers;

import java.lang.reflect.InvocationTargetException;

import com.nerfex.NerfexCore;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.stream.Collectors;

public class TabManager {

    private final NerfexCore plugin;
    private BukkitTask updateTask;
    private int animationFrame = 0;

    public TabManager(NerfexCore plugin) {
        this.plugin = plugin;
    }

    public void startUpdateTask() {
        int interval = plugin.getConfig().getInt("tab.update-interval", 40);

        plugin.getLogger().info(() -> "Tab menu system started (Update interval: " + interval + " ticks)");

        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                updateTabList(player);
            }

            // Increment animation frame
            if (plugin.getConfig().getBoolean("tab.animations.enabled", true)) {
                List<String> frames = plugin.getConfig().getStringList("tab.animations.frames");
                if (!frames.isEmpty()) {
                    animationFrame = (animationFrame + 1) % frames.size();
                }
            }
        }, 20L, interval);
    }

    public void stopUpdateTask() {
        if (updateTask != null) {
            updateTask.cancel();
        }
    }

    public void updateTabList(Player player) {
        String header = buildHeader(player);
        String footer = buildFooter(player);

        player.setPlayerListHeader(header);
        player.setPlayerListFooter(footer);

        // Update player list name if enabled
        if (plugin.getConfig().getBoolean("tab.player-format.enabled", true)) {
            updatePlayerListName(player);
        }
    }

    private String buildHeader(Player player) {
        List<String> headerLines = plugin.getConfig().getStringList("tab.header");
        return headerLines.stream()
                .map(line -> replacePlaceholders(line, player))
                .map(this::colorize)
                .collect(Collectors.joining("\n"));
    }

    private String buildFooter(Player player) {
        List<String> footerLines = plugin.getConfig().getStringList("tab.footer");
        return footerLines.stream()
                .map(line -> replacePlaceholders(line, player))
                .map(this::colorize)
                .collect(Collectors.joining("\n"));
    }

    private void updatePlayerListName(Player player) {
        String format = plugin.getConfig().getString("tab.player-format.format", "&f%player%");
        String displayName = replacePlaceholders(format, player);
        player.setPlayerListName(colorize(displayName));
    }

    private String replacePlaceholders(String text, Player player) {
        // Get current animation frame
        String animationSymbol = "";
        if (plugin.getConfig().getBoolean("tab.animations.enabled", true)) {
            List<String> frames = plugin.getConfig().getStringList("tab.animations.frames");
            if (!frames.isEmpty()) {
                animationSymbol = frames.get(animationFrame);
            }
        }

        // Replace placeholders
        text = text.replace("%player%", player.getName());
        text = text.replace("%ping%", String.valueOf(getPing(player)));
        text = text.replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()));
        text = text.replace("%max%", String.valueOf(Bukkit.getMaxPlayers()));
        text = text.replace("%world%", player.getWorld().getName());
        text = text.replace("%tps%", String.format("%.1f", getTPS()));
        text = text.replace("%animation%", animationSymbol);

        return text;
    }

    private String colorize(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private int getPing(Player player) {
        try {
            Object entityPlayer = player.getClass().getMethod("getHandle").invoke(player);
            return (int) entityPlayer.getClass().getField("ping").get(entityPlayer);
        } catch (IllegalAccessException | IllegalArgumentException | NoSuchFieldException | NoSuchMethodException
                | InvocationTargetException e) {
            return 0;
        }
    }

    private double getTPS() {
        try {
            Object server = Bukkit.getServer().getClass().getMethod("getServer").invoke(Bukkit.getServer());
            double[] recentTps = (double[]) server.getClass().getField("recentTps").get(server);
            return Math.min(recentTps[0], 20.0);
        } catch (IllegalAccessException | IllegalArgumentException | NoSuchFieldException | NoSuchMethodException
                | InvocationTargetException e) {
            return 20.0;
        }
    }

    public void reload() {
        stopUpdateTask();
        startUpdateTask();

        // Update all players immediately
        for (Player player : Bukkit.getOnlinePlayers()) {
            updateTabList(player);
        }
    }
}