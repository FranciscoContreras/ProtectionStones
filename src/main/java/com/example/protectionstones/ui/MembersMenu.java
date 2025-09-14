package com.example.protectionstones.ui;

import com.example.protectionstones.db.Storage;
import com.example.protectionstones.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class MembersMenu {
	private final Storage storage;
	private String regionId;

	public MembersMenu(Storage storage) { this.storage = storage; }

	public Inventory build(Player p, String regionId) {
		this.regionId = regionId;
		Inventory inv = Bukkit.createInventory(p, 54, ColorUtil.SUCCESS + "✚ Region Members");
		inv.setItem(45, button(Material.LIME_DYE, ColorUtil.SUCCESS + "✚ Add Member", "Click and type a player name"));
		inv.setItem(53, button(Material.BARRIER, ColorUtil.PRIMARY + "← Back", "Return to main menu"));
		storage.listMembersAsync(regionId).thenAccept(list -> {
			int slot = 10;
			for (String uuid : list) {
				OfflinePlayer off = Bukkit.getOfflinePlayer(UUID.fromString(uuid));
				ItemStack head = new ItemStack(Material.PLAYER_HEAD);
				ItemMeta meta = head.getItemMeta();
				if (meta != null) {
					meta.setDisplayName(ColorUtil.HIGHLIGHT + "👤 " + (off.getName() != null ? off.getName() : uuid));
					meta.setLore(Arrays.asList(ColorUtil.DESCRIPTION + "Click to remove from region"));
					head.setItemMeta(meta);
				}
				int finalSlot = slot;
				Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> inv.setItem(finalSlot, head));
				slot++;
			}
		});
		return inv;
	}

	private ItemStack button(Material mat, String name, String lore) {
		ItemStack i = new ItemStack(mat);
		ItemMeta m = i.getItemMeta();
		if (m != null) {
			m.setDisplayName(name);
			m.setLore(Arrays.asList(ColorUtil.DESCRIPTION + lore));
			i.setItemMeta(m);
		}
		return i;
	}

	public String getRegionId() { return regionId; }
}
