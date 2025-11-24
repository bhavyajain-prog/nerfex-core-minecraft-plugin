package com.nerfex.commands;

import com.nerfex.NerfexCore;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class TabMenuCommand implements CommandExecutor {

    private final NerfexCore plugin;

    public TabMenuCommand(NerfexCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(colorize("&8&m━━━━━━━━━━━━━━━━━━━━━━━━━━"));
            sender.sendMessage(colorize("&b&lNerfexCore SMP"));
            sender.sendMessage(colorize("&7Version: &f" + plugin.getDescription().getVersion()));
            sender.sendMessage(colorize("&7Command: &f/tabmenu reload"));
            sender.sendMessage(colorize("&8&m━━━━━━━━━━━━━━━━━━━━━━━━━━"));
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("nerfexcore.reload")) {
                sender.sendMessage(colorize("&cYou don't have permission to use this command!"));
                return true;
            }

            try {
                plugin.reloadPlugin();
                sender.sendMessage(colorize("&a✔ &7Tab menu configuration has been reloaded!"));
            } catch (Exception e) {
                sender.sendMessage(colorize("&c✘ &7Error reloading configuration: " + e.getMessage()));
            }
            return true;
        }

        sender.sendMessage(colorize("&cUsage: /tabmenu reload"));
        return true;
    }

    private String colorize(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}