package com.example.protectionstones.config;

import org.bukkit.Material;
import java.util.Map;

public class BlockType {
	private final String key;
	private final Material material;
	private final int radiusX;
	private final int radiusY;
	private final int radiusZ;
	private final double price;
	private final int maxPerPlayer;
	private final String displayName;
	private final RecipeDefinition recipe;

	public BlockType(String key, Material material, int radiusX, int radiusY, int radiusZ, double price, int maxPerPlayer, String displayName, RecipeDefinition recipe) {
		this.key = key;
		this.material = material;
		this.radiusX = radiusX;
		this.radiusY = radiusY;
		this.radiusZ = radiusZ;
		this.price = price;
		this.maxPerPlayer = maxPerPlayer;
		this.displayName = displayName;
		this.recipe = recipe;
	}

	public String getKey() { return key; }
	public Material getMaterial() { return material; }
	public int getRadiusX() { return radiusX; }
	public int getRadiusY() { return radiusY; }
	public int getRadiusZ() { return radiusZ; }
	public double getPrice() { return price; }
	public int getMaxPerPlayer() { return maxPerPlayer; }
	public String getDisplayName() { return displayName; }
	public RecipeDefinition getRecipe() { return recipe; }

	public static class RecipeDefinition {
		public final boolean enabled;
		public final String[] shape;
		public final Map<Character, Material> ingredients;

		public RecipeDefinition(boolean enabled, String[] shape, Map<Character, Material> ingredients) {
			this.enabled = enabled;
			this.shape = shape;
			this.ingredients = ingredients;
		}
	}
}
