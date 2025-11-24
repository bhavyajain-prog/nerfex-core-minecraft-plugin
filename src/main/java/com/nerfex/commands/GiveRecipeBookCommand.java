package com.nerfex.commands;

import com.nerfex.NerfexCore;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class GiveRecipeBookCommand implements CommandExecutor {

    private final NerfexCore plugin;

    public GiveRecipeBookCommand(NerfexCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender == null) {
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }

        if (!player.hasPermission("nerfexcore.give.recipebook")) {
            player.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }

        // Determine target player
        Player target = player;
        if (args.length > 0) {
            target = plugin.getServer().getPlayer(args[0]);
            if (target == null) {
                player.sendMessage(ChatColor.RED + "Player not found: " + args[0]);
                return true;
            }
        }

        // Give recipe book
        ItemStack recipeBook = plugin.getRecipeBookManager().createRecipeBook();
        target.getInventory().addItem(recipeBook);

        // Send messages
        if (target.equals(player)) {
            player.sendMessage(ChatColor.GREEN + "You received the " + ChatColor.LIGHT_PURPLE + "Nerfex Codex"
                    + ChatColor.GREEN + "!");
        } else {
            player.sendMessage(ChatColor.GREEN + "Gave " + ChatColor.LIGHT_PURPLE + "Nerfex Codex" + ChatColor.GREEN
                    + " to " + target.getName());
            target.sendMessage(ChatColor.GREEN + "You received the " + ChatColor.LIGHT_PURPLE + "Nerfex Codex"
                    + ChatColor.GREEN + "!");
        }

        return true;
    }
}
