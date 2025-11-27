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

            // Page 1: Cover
            meta.addPage(
                    """



                            """ + ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "NERFEX\n" +
                            "  " + ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "CODEX\n\n" +
                            ChatColor.DARK_GRAY + "   Ancient Smiths\n\n\n" +
                            ChatColor.GRAY + "" + ChatColor.ITALIC + "   Legendary Items\n" +
                            ChatColor.GRAY + "" + ChatColor.ITALIC + "   & Recipes");

            // Page 2: Armored Elytra
            long forgingTimeTicks = plugin.getConfig().getLong("armored-elytra.forging-time-ticks", 100);
            int forgingTimeSeconds = (int) (forgingTimeTicks / 20);

            meta.addPage(
                    ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Armored Elytra\n\n" +
                            ChatColor.BLACK + "Materials:\n" +
                            ChatColor.DARK_GRAY + "→ Elytra\n" +
                            ChatColor.DARK_GRAY + "→ Netherite Chestplate\n" +
                            ChatColor.DARK_GRAY + "→ Diamond Block\n\n" +
                            ChatColor.BLACK + "Method:\n" +
                            ChatColor.DARK_GRAY + "Drop all items on a Smithing Table\n\n" +
                            ChatColor.BLACK + "Time: " + ChatColor.DARK_GRAY + forgingTimeSeconds + "s\n\n" +
                            ChatColor.DARK_GREEN + "Stats:\n" +
                            ChatColor.DARK_GRAY + "+8 Armor\n" +
                            ChatColor.DARK_GRAY + "+3 Toughness\n" +
                            ChatColor.DARK_GRAY + "+1 Knockback Resist");

            // Page 3: Notes
            meta.addPage(
                    ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Notes\n\n" +
                            ChatColor.BLACK + "• " + ChatColor.DARK_GRAY + "Retains flight\n" +
                            ChatColor.BLACK + "• " + ChatColor.DARK_GRAY + "Merges enchantments\n" +
                            ChatColor.BLACK + "• " + ChatColor.DARK_GRAY + "Permanent fusion\n" +
                            ChatColor.BLACK + "• " + ChatColor.DARK_GRAY + "Curse of Vanishing\n\n\n" +
                            ChatColor.GRAY + "" + ChatColor.ITALIC + "More recipes coming soon...");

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
