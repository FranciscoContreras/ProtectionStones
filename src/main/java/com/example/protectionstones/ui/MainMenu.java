package com.example.protectionstones.ui;

import com.example.protectionstones.db.Storage;
import com.example.protectionstones.service.VisualizationService;
import com.example.protectionstones.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class MainMenu {
	private final Storage storage;
	private final VisualizationService viz;

	public MainMenu(Storage storage, VisualizationService viz) {
		this.storage = storage;
		this.viz = viz;
	}

	public Inventory build(Player p) {
		Inventory inv = Bukkit.createInventory(p, 54, ColorUtil.TITLE + "Protection Stones");
		inv.setItem(20, item(Material.PLAYER_HEAD, ColorUtil.SUCCESS + "✚ Members", "Add or remove region members"));
		inv.setItem(24, item(Material.REDSTONE_TORCH, ColorUtil.WARNING + "⚑ Flags", "Toggle region protection flags"));
		inv.setItem(40, item(Material.GLOWSTONE_DUST, ColorUtil.HIGHLIGHT + "◈ Show Region", "Visualize the protected area"));
		return inv;
	}

	private ItemStack item(Material mat, String name, String lore) {
		ItemStack i = new ItemStack(mat);
		ItemMeta m = i.getItemMeta();
		if (m != null) {
			m.setDisplayName(name);
			m.setLore(Arrays.asList(ColorUtil.DESCRIPTION + lore));
			i.setItemMeta(m);
		}
		return i;
	}
}
