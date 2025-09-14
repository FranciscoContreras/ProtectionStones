package com.example.protectionstones.service;

import com.example.protectionstones.config.BlockType;
import com.example.protectionstones.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class RecipeService {
	private final Plugin plugin;
	private final List<NamespacedKey> registeredRecipes = new ArrayList<>();

	public RecipeService(Plugin plugin) { this.plugin = plugin; }

	public void register(BlockType type) {
		BlockType.RecipeDefinition r = type.getRecipe();
		if (r == null || !r.enabled) return;
		
		// Create the result item with custom name and lore
		ItemStack result = new ItemStack(type.getMaterial());
		ItemMeta meta = result.getItemMeta();
		if (meta != null) {
			if (type.getDisplayName() != null) {
				meta.setDisplayName(ColorUtil.TITLE + type.getDisplayName());
			}
			// Add lore to make it clear this is a protection stone
			List<String> lore = Arrays.asList(
				ColorUtil.DESCRIPTION + "Protection Stone",
				ColorUtil.SECONDARY + "Place to create a protected region",
				ColorUtil.HIGHLIGHT + "Right-click to manage"
			);
			meta.setLore(lore);
			result.setItemMeta(meta);
		}
		
		// Create the shaped recipe
		NamespacedKey key = new NamespacedKey(plugin, "ps_" + type.getKey());
		ShapedRecipe recipe = new ShapedRecipe(key, result);
		
		// Set the shape (ensure we have at least one row)
		if (r.shape.length >= 1) {
			recipe.shape(r.shape);
		}
		
		// Set ingredients
		for (Map.Entry<Character, Material> e : r.ingredients.entrySet()) {
			recipe.setIngredient(e.getKey(), e.getValue());
		}
		
		// Set recipe group for organization in recipe book
		recipe.setGroup("protectionstones");
		
		// Add the recipe to the server
		Bukkit.addRecipe(recipe);
		registeredRecipes.add(key);
		
		plugin.getLogger().info("Registered recipe for " + type.getDisplayName() + " (" + type.getKey() + ")");
	}
	
	public void unregisterAll() {
		for (NamespacedKey key : registeredRecipes) {
			Bukkit.removeRecipe(key);
		}
		registeredRecipes.clear();
	}
	
	public void discoverRecipeForPlayer(Player player, BlockType type) {
		NamespacedKey key = new NamespacedKey(plugin, "ps_" + type.getKey());
		player.discoverRecipe(key);
		player.sendMessage(ColorUtil.success("✓ Discovered recipe: " + type.getDisplayName()));
	}
	
	public void discoverAllRecipesForPlayer(Player player) {
		for (NamespacedKey key : registeredRecipes) {
			player.discoverRecipe(key);
		}
		// Message removed - recipes are discovered silently on join
	}
}
