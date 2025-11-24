package com.nerfex;

import com.nerfex.commands.GiveArmoredElytraCommand;
import com.nerfex.commands.GiveRecipeBookCommand;
import com.nerfex.commands.TabMenuCommand;
import com.nerfex.listeners.ArmoredElytraHintListener;
import com.nerfex.listeners.PlayerListener;
import com.nerfex.listeners.SmithingTableListener;
import com.nerfex.managers.ArmoredElytraManager;
import com.nerfex.managers.RecipeBookManager;
import com.nerfex.managers.TabManager;
import org.bukkit.plugin.java.JavaPlugin;

public class NerfexCore extends JavaPlugin {

    private static NerfexCore instance;
    private TabManager tabManager;
    private ArmoredElytraManager armoredElytraManager;
    private RecipeBookManager recipeBookManager;

    @Override
    public void onEnable() {
        instance = this;

        // Save default config
        saveDefaultConfig();

        // Initialize managers
        tabManager = new TabManager(this);
        armoredElytraManager = new ArmoredElytraManager(this);
        recipeBookManager = new RecipeBookManager(this);

        // Register listeners
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);

        // Register Armored Elytra listeners if enabled
        if (getConfig().getBoolean("armored-elytra.enabled", true)) {
            getServer().getPluginManager().registerEvents(new SmithingTableListener(this, armoredElytraManager), this);
            getServer().getPluginManager().registerEvents(new ArmoredElytraHintListener(this), this);
            getLogger().info("Armored Elytra system is enabled!");
        }

        // Register commands
        var tabMenuCommand = getCommand("tabmenu");
        if (tabMenuCommand != null) {
            tabMenuCommand.setExecutor(new TabMenuCommand(this));
        }
        var giveArmoredElytraCommand = getCommand("givearmoredelytra");
        if (giveArmoredElytraCommand != null) {
            giveArmoredElytraCommand.setExecutor(new GiveArmoredElytraCommand(this, armoredElytraManager));
        }
        var giveRecipeBookCommand = getCommand("giverecipebook");
        if (giveRecipeBookCommand != null) {
            giveRecipeBookCommand.setExecutor(new GiveRecipeBookCommand(this));
        }

        // Start tab update task
        tabManager.startUpdateTask();

        getLogger().info("NerfexCore has been enabled!");
        getLogger().info("Custom tab menu is now active.");
    }

    @Override
    public void onDisable() {
        // Stop update task
        if (tabManager != null) {
            tabManager.stopUpdateTask();
        }

        // Save forging data
        if (armoredElytraManager != null) {
            armoredElytraManager.shutdown();
        }

        // Unregister recipes
        if (recipeBookManager != null) {
            recipeBookManager.unregisterRecipe();
        }

        getLogger().info("NerfexCore has been disabled!");
    }

    public static NerfexCore getInstance() {
        return instance;
    }

    public TabManager getTabManager() {
        return tabManager;
    }

    public ArmoredElytraManager getArmoredElytraManager() {
        return armoredElytraManager;
    }

    public RecipeBookManager getRecipeBookManager() {
        return recipeBookManager;
    }

    public void reloadPlugin() {
        reloadConfig();
        tabManager.reload();
        getLogger().info("Configuration reloaded!");
    }
}