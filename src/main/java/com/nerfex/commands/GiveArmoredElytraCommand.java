package com.nerfex.commands;

import com.nerfex.NerfexCore;
import com.nerfex.managers.ArmoredElytraManager;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class GiveArmoredElytraCommand implements CommandExecutor {

    private final NerfexCore plugin;
    private final ArmoredElytraManager manager;

    public GiveArmoredElytraCommand(NerfexCore plugin, ArmoredElytraManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("nerfexcore.give.armored_elytra")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command!");
            return true;
        }

        Player target;

        // Determine target player
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(ChatColor.RED + "Usage: /givearmoredelytra <player>");
                return true;
            }
            target = (Player) sender;
        } else {
            target = plugin.getServer().getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found: " + args[0]);
                return true;
            }
        }

        // Create a basic armored elytra (no enchantments)
        ItemStack elytra = new ItemStack(Material.ELYTRA);
        ItemStack chestplate = new ItemStack(Material.NETHERITE_CHESTPLATE);
        ItemStack armoredElytra = manager.createArmoredElytra(elytra, chestplate);

        // Give to player
        target.getInventory().addItem(armoredElytra);

        // Send messages
        target.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "⚒ " +
                ChatColor.YELLOW + "You received an Armored Elytra!");

        if (!target.equals(sender)) {
            sender.sendMessage(ChatColor.GREEN + "✓ Gave Armored Elytra to " + target.getName());
        }

        return true;
    }
}
