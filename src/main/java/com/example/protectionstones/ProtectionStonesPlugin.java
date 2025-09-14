package com.example.protectionstones;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import com.example.protectionstones.config.ConfigService;
import com.example.protectionstones.db.Storage;
import com.example.protectionstones.service.EconomyService;
import com.example.protectionstones.service.RecipeService;
import com.example.protectionstones.service.VisualizationService;
import com.example.protectionstones.wg.WorldGuardService;
import com.example.protectionstones.listener.BlockPlaceListener;
import com.example.protectionstones.listener.BlockBreakListener;
import com.example.protectionstones.listener.InteractListener;
import com.example.protectionstones.listener.MenuClickListener;
import com.example.protectionstones.listener.PlayerJoinListener;
import com.example.protectionstones.command.PsCommand;
import com.example.protectionstones.ui.MainMenu;
import java.sql.SQLException;

public class ProtectionStonesPlugin extends JavaPlugin {
	private ConfigService configService;
	private Storage storage;
	private WorldGuardService wg;
	private EconomyService economy;
	private VisualizationService viz;
	private RecipeService recipes;
	
	@Override
	public void onEnable() {
		getLogger().info("ProtectionStones enabling...");
		saveDefaultConfig();
		initializePlugin();
	}

	private void initializePlugin() {
		this.configService = new ConfigService(getConfig());

		// Storage setup
		try {
			if (configService.getStorageType() == com.example.protectionstones.config.ConfigService.StorageType.SQLITE) {
				String url = "jdbc:sqlite:" + getDataFolder().toPath().resolve("data.db");
				this.storage = new Storage(url, null, null, true);
			} else {
				var sql = configService.getSqlConfig();
				String url = "jdbc:mysql://" + sql.host + ":" + sql.port + "/" + sql.database + "?useSSL=false&serverTimezone=UTC";
				this.storage = new Storage(url, sql.username, sql.password, false);
			}
			storage.initSchema();
		} catch (SQLException e) {
			throw new RuntimeException("Failed to initialize storage", e);
		}

		this.wg = new WorldGuardService(configService);
		this.economy = new EconomyService();
		this.viz = new VisualizationService(this);
		this.recipes = new RecipeService(this);
		configService.getBlockTypes().values().forEach(recipes::register);

		getServer().getPluginManager().registerEvents(new BlockPlaceListener(configService, storage, wg, economy, viz), this);
		getServer().getPluginManager().registerEvents(new BlockBreakListener(storage, wg, configService), this);
		MainMenu menu = new MainMenu(storage, viz);
		getServer().getPluginManager().registerEvents(new InteractListener(storage, menu), this);
		getServer().getPluginManager().registerEvents(new MenuClickListener(storage, viz), this);
		getServer().getPluginManager().registerEvents(new PlayerJoinListener(), this);

		getCommand("ps").setExecutor(new PsCommand(storage, viz, wg, this));
		
		// Store the recipe service for cleanup
		getServer().getServicesManager().register(RecipeService.class, recipes, this, org.bukkit.plugin.ServicePriority.Normal);
	}
	
	public void reloadPlugin() {
		// Clean up old recipes
		if (recipes != null) {
			recipes.unregisterAll();
		}
		
		// Reload config
		reloadConfig();
		
		// Re-initialize with new config
		ConfigService newConfig = new ConfigService(getConfig());
		this.configService = newConfig;
		
		// Update services that depend on config
		this.wg = new WorldGuardService(configService);
		this.recipes = new RecipeService(this);
		configService.getBlockTypes().values().forEach(recipes::register);
		
		// Update command executor with new services
		getCommand("ps").setExecutor(new PsCommand(storage, viz, wg, this));
		
		getLogger().info("ProtectionStones config reloaded!");
	}

	@Override
	public void onDisable() {
		// Clean up recipes
		if (recipes != null) {
			recipes.unregisterAll();
		}
		getLogger().info("ProtectionStones disabled.");
	}
	
	public ConfigService getConfigService() { return configService; }
	public Storage getStorage() { return storage; }
	public WorldGuardService getWorldGuardService() { return wg; }
	public VisualizationService getVisualizationService() { return viz; }
	public RecipeService getRecipeService() { return recipes; }
}
