package com.nerfex.managers;

import java.util.logging.Level;

import com.nerfex.NerfexCore;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.BookMeta;

public class RecipeBookManager {

    private final NerfexCore plugin;
    private final NamespacedKey recipeKey;

    public RecipeBookManager(NerfexCore plugin) {
        this.plugin = plugin;
        this.recipeKey = new NamespacedKey(plugin, "nerfex_recipe_book");
        registerRecipe();
    }

    public ItemStack createRecipeBook() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();

        if (meta != null) {
            // Book metadata
            meta.setTitle(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Nerfex Codex");
            meta.setAuthor(ChatColor.DARK_PURPLE + "Ancient Smiths");
            meta.setGeneration(BookMeta.Generation.ORIGINAL);

            // Page 1: Introduction
            meta.addPage(
                    "   " + ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "NERFEX CODEX\n\n" +
                            ChatColor.DARK_GRAY + "Guarded by the " + ChatColor.GOLD + "Ancient Smiths" +
                            ChatColor.DARK_GRAY + ", this tome reveals secrets of item fusion and arcane forging.");

            // Page 2: Table of Contents
            meta.addPage(
                    "  " + ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "TABLE OF CONTENTS\n" +
                            ChatColor.DARK_GRAY + "=====================\n" +
                            ChatColor.BLACK + "I. " + ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Armored Elytra");

            // Page 3: Armored Elytra - Overview
            long forgingTimeTicks = plugin.getConfig().getLong("armored-elytra.forging-time-ticks", 100);
            int forgingTimeSeconds = (int) (forgingTimeTicks / 20);

            meta.addPage(
                    ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "ARMORED ELYTRA\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "━━━━━━━━━━━━━━━\n\n" +
                            ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "\"Where freedom meets fortress\"\n\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "Required Items:\n" +
                            ChatColor.DARK_BLUE + "• " + ChatColor.BLACK + "Elytra\n" +
                            ChatColor.DARK_BLUE + "• " + ChatColor.BLACK + "Netherite Chestplate\n" +
                            ChatColor.DARK_BLUE + "• " + ChatColor.BLACK + "Diamond Block\n\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "Location:\n" +
                            ChatColor.BLACK + "Smithing Table\n\n" +
                            ChatColor.DARK_RED + "" + ChatColor.BOLD + "Forging Time:\n" +
                            ChatColor.BLACK + forgingTimeSeconds + " seconds");

            // Page 4: Armored Elytra - Crafting Process
            meta.addPage(
                    ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "FORGING PROCESS\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "━━━━━━━━━━━━━━━\n\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "Step 1:\n" +
                            ChatColor.DARK_GRAY + "Locate a Smithing Table\n\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "Step 2:\n" +
                            ChatColor.DARK_GRAY + "Drop all 3 items near the table (within 1 block)\n\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "Step 3:\n" +
                            ChatColor.DARK_GRAY + "Wait for the forging animation to complete\n\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "Step 4:\n" +
                            ChatColor.DARK_GRAY + "Collect your Armored Elytra!");

            // Page 5: Armored Elytra - Properties
            meta.addPage(
                    ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "PROPERTIES\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "━━━━━━━━━━━━━━━\n\n" +
                            ChatColor.DARK_GREEN + "" + ChatColor.BOLD + "Abilities:\n" +
                            ChatColor.DARK_GRAY + "• Flight capability\n" +
                            ChatColor.DARK_GRAY + "• +8 Armor points\n" +
                            ChatColor.DARK_GRAY + "• +3 Armor Toughness\n" +
                            ChatColor.DARK_GRAY + "• +1 Knockback Resist\n" +
                            ChatColor.DARK_GRAY + "• Combined enchants\n\n" +
                            ChatColor.DARK_RED + "" + ChatColor.BOLD + "Permanent Curses:\n" +
                            ChatColor.DARK_GRAY + "• Curse of Vanishing\n" +
                            ChatColor.DARK_GRAY + "• Cannot add enchants\n" +
                            ChatColor.DARK_GRAY + "• Fusion is permanent");

            // Page 6: Future Content
            meta.addPage(
                    ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "MORE TO COME\n" +
                            ChatColor.BLACK + "" + ChatColor.BOLD + "━━━━━━━━━━━━━━━\n\n" +
                            ChatColor.DARK_GRAY + "" + ChatColor.ITALIC
                            + "The Ancient Smiths continue their research...\n\n" +
                            ChatColor.BLACK + "Future additions:\n\n" +
                            ChatColor.DARK_BLUE + "• " + ChatColor.DARK_GRAY + "New legendary items\n" +
                            ChatColor.DARK_BLUE + "• " + ChatColor.DARK_GRAY + "Advanced recipes\n" +
                            ChatColor.DARK_BLUE + "• " + ChatColor.DARK_GRAY + "Special crafting mechanics\n\n" +
                            ChatColor.GRAY + "" + ChatColor.ITALIC + "Stay tuned for updates!");

            book.setItemMeta(meta);
        }

        return book;
    }

    public boolean isRecipeBook(ItemStack item) {
        if (item == null || item.getType() != Material.WRITTEN_BOOK)
            return false;

        BookMeta meta = (BookMeta) item.getItemMeta();
        if (meta == null)
            return false;

        String title = meta.getTitle();
        return title != null && title.contains("Nerfex Codex");
    }

    private void registerRecipe() {
        // Create the recipe book item
        ItemStack recipeBook = createRecipeBook();

        // Create shaped recipe
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, recipeBook);

        // Pattern:
        // R . R (R = Redstone Block)
        // D B D (D = Diamond Block, B = Book and Quill)
        // N D N (N = Netherite Ingot)
        recipe.shape("R R", "DBD", "NDN");

        recipe.setIngredient('R', Material.REDSTONE_BLOCK);
        recipe.setIngredient('D', Material.DIAMOND_BLOCK);
        recipe.setIngredient('B', Material.WRITABLE_BOOK);
        recipe.setIngredient('N', Material.NETHERITE_INGOT);

        // Register recipe
        try {
            plugin.getServer().addRecipe(recipe);
            plugin.getLogger().info("Registered Nerfex Codex recipe");
        } catch (IllegalStateException e) {
            plugin.getLogger().log(Level.WARNING, "Recipe already registered: {0}", e.getMessage());
        }
    }

    public void unregisterRecipe() {
        plugin.getServer().removeRecipe(recipeKey);
    }
}
