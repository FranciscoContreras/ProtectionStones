package com.example.protectionstones.listener;

import com.example.protectionstones.service.RecipeService;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinListener implements Listener {

	@EventHandler
	public void onPlayerJoin(PlayerJoinEvent e) {
		// Discover all protection stone recipes for the player
		Bukkit.getScheduler().runTaskLater(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
			RecipeService recipes = Bukkit.getServicesManager().load(RecipeService.class);
			if (recipes != null) {
				recipes.discoverAllRecipesForPlayer(e.getPlayer());
			}
		}, 20L); // Wait 1 second after join
	}
}
