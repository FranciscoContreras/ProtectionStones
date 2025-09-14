package com.example.protectionstones.ui;

import com.example.protectionstones.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class FlagsMenu {
	public Inventory build(Player p) {
		Inventory inv = Bukkit.createInventory(p, 27, ColorUtil.WARNING + "⚑ Region Flags");
		inv.setItem(10, item(Material.IRON_SWORD, ColorUtil.ERROR + "⚔ Toggle PvP", "Allow or deny player vs player combat"));
		inv.setItem(12, item(Material.FEATHER, ColorUtil.INFO + "👻 Toggle Passthrough", "Allow or deny non-members passing through"));
		inv.setItem(26, item(Material.BARRIER, ColorUtil.PRIMARY + "← Back", "Return to main menu"));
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
