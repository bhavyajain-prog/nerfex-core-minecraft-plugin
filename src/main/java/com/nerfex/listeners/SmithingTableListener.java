package com.nerfex.listeners;

import com.nerfex.NerfexCore;
import com.nerfex.managers.ArmoredElytraManager;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class SmithingTableListener implements Listener {

    private final NerfexCore plugin;
    private final ArmoredElytraManager manager;

    public SmithingTableListener(NerfexCore plugin, ArmoredElytraManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK)
            return;

        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.SMITHING_TABLE)
            return;

        Player player = event.getPlayer();
        Location tableLoc = block.getLocation();

        // Check if forging is already in progress
        if (manager.isForging(tableLoc)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "⚒ This smithing table is currently forging an Armored Elytra!");
            player.sendMessage(ChatColor.GRAY + "Please wait for the process to complete.");
            return;
        }

        // Check for nearby dropped items
        checkNearbyItems(tableLoc);
    }

    @EventHandler
    public void onItemDrop(PlayerDropItemEvent event) {
        Item item = event.getItemDrop();
        Location loc = item.getLocation();

        // Check if near smithing table
        new BukkitRunnable() {
            @Override
            public void run() {
                Block block = loc.getBlock();
                for (int x = -2; x <= 2; x++) {
                    for (int y = -2; y <= 2; y++) {
                        for (int z = -2; z <= 2; z++) {
                            Block nearby = block.getRelative(x, y, z);
                            if (nearby.getType() == Material.SMITHING_TABLE) {
                                checkNearbyItems(nearby.getLocation());
                                return;
                            }
                        }
                    }
                }
            }
        }.runTaskLater(plugin, 2L);
    }

    private void checkNearbyItems(Location tableLoc) {
        World world = tableLoc.getWorld();
        if (world == null)
            return;

        // Check if already forging at this location
        if (manager.isForging(tableLoc)) {
            return; // Don't process items if forging is active
        }

        // Find items ONLY on top of the smithing table (Y+1, within 1 block
        // horizontally)
        Location topCenter = tableLoc.clone().add(0.5, 1.0, 0.5);
        Collection<Item> nearbyItems = world.getNearbyEntities(topCenter, 1.0, 0.5, 1.0).stream()
                .filter(e -> e instanceof Item)
                .filter(e -> {
                    // Only accept items that are above the smithing table
                    Location itemLoc = e.getLocation();
                    int tableY = tableLoc.getBlockY();
                    int itemY = itemLoc.getBlockY();
                    // Item must be at table level +1 (on top surface)
                    return itemY == tableY + 1;
                })
                .map(e -> (Item) e)
                .collect(java.util.stream.Collectors.toList());

        // Early exit if not enough items
        if (nearbyItems.size() < 3) {
            return;
        }

        ItemStack elytra = null;
        ItemStack chestplate = null;
        ItemStack diamondBlock = null;

        Item elytraItem = null;
        Item chestplateItem = null;
        Item diamondBlockItem = null;

        // Check for required items
        for (Item item : nearbyItems) {
            ItemStack stack = item.getItemStack();

            if (stack.getType() == Material.ELYTRA && elytra == null) {
                // Skip if this is already an armored elytra
                if (!manager.isArmoredElytra(stack)) {
                    elytra = stack;
                    elytraItem = item;
                }
            } else if (stack.getType() == Material.NETHERITE_CHESTPLATE && chestplate == null) {
                chestplate = stack;
                chestplateItem = item;
            } else if (stack.getType() == Material.DIAMOND_BLOCK && diamondBlock == null) {
                diamondBlock = stack;
                diamondBlockItem = item;
            }
        }

        // If all three items are present, start forging
        if (elytra != null && chestplate != null && diamondBlock != null &&
                elytraItem != null && chestplateItem != null && diamondBlockItem != null) {
            // Remove the items
            elytraItem.remove();
            chestplateItem.remove();
            diamondBlockItem.remove();

            // Start the forging process
            Location smithingLoc = tableLoc.getBlock().getLocation();
            boolean success = manager.startForging(smithingLoc, elytra, chestplate, diamondBlock);

            if (success) {
                // Notify nearby players
                world.playSound(smithingLoc, Sound.BLOCK_ANVIL_USE, 1.0f, 0.5f);
                world.spawnParticle(Particle.FLAME, smithingLoc.clone().add(0.5, 1.2, 0.5), 20, 0.3, 0.3, 0.3, 0.05);

                long forgingTimeTicks = manager.getForgingTimeTicks();
                int forgingTimeSeconds = (int) (forgingTimeTicks / 20);

                World logWorld = smithingLoc.getWorld();
                if (logWorld != null) {
                    plugin.getLogger().info(() -> "Armored Elytra forging started at " +
                            logWorld.getName() + " " + smithingLoc.getBlockX() + "," +
                            smithingLoc.getBlockY() + "," + smithingLoc.getBlockZ() +
                            " (Duration: " + forgingTimeSeconds + "s)");
                }

                for (Player player : world.getPlayers()) {
                    Location playerLoc = player.getLocation();
                    if (playerLoc != null && playerLoc.distance(smithingLoc) < 50) {
                        player.sendMessage("");
                        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "⚒ FORGING INITIATED ⚒");
                        player.sendMessage(ChatColor.YELLOW + "An Armored Elytra is being forged!");
                        player.sendMessage(
                                ChatColor.GRAY + "Time required: " + ChatColor.AQUA + forgingTimeSeconds + " seconds");
                        player.sendMessage(ChatColor.GRAY + "This smithing table cannot be used until complete.");
                        player.sendMessage("");
                    }
                }
            }
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.SMITHING_TABLE)
            return;

        Location loc = block.getLocation();
        if (manager.isForging(loc)) {
            event.setCancelled(true);
            event.getPlayer()
                    .sendMessage(ChatColor.RED + "⚠ You cannot break a smithing table that is currently forging!");
        }
    }
}
