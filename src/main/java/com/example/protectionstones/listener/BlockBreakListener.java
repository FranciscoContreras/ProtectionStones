package com.example.protectionstones.listener;

import com.example.protectionstones.config.BlockType;
import com.example.protectionstones.config.ConfigService;
import com.example.protectionstones.db.Storage;
import com.example.protectionstones.util.ColorUtil;
import com.example.protectionstones.wg.WorldGuardService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class BlockBreakListener implements Listener {
	private final Storage storage;
	private final WorldGuardService wg;
	private final ConfigService configService;

	public BlockBreakListener(Storage storage, WorldGuardService wg, ConfigService configService) {
		this.storage = storage;
		this.wg = wg;
		this.configService = configService;
	}

	@EventHandler(ignoreCancelled = true)
	public void onBreak(BlockBreakEvent event) {
		Block block = event.getBlock();
		Player player = event.getPlayer();
		
		storage.findRegionByBlockAsync(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()).thenAccept(opt -> {
			opt.ifPresent(region -> {
				if (!player.getUniqueId().toString().equals(region.ownerUuid) && !player.hasPermission("protectionstones.admin")) {
					Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
						player.sendMessage(ColorUtil.error("You cannot break someone else's protection block!"));
						event.setCancelled(true);
					});
					return;
				}
				
				// Find the block type for this protection stone
				BlockType blockType = null;
				for (BlockType type : configService.getBlockTypes().values()) {
					if (type.getKey().equals(region.blockKey)) {
						blockType = type;
						break;
					}
				}
				
				if (blockType != null) {
					final BlockType finalBlockType = blockType;
					Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
						// Cancel the event to prevent normal drops (like diamonds from diamond ore)
						event.setCancelled(true);
						
						// Remove the block manually
						block.setType(Material.AIR);
						
						// Create the custom protection stone item
						ItemStack protectionStone = createProtectionStoneItem(finalBlockType);
						
						// Drop the custom item at the block location
						block.getWorld().dropItemNaturally(block.getLocation(), protectionStone);
						
						// Remove region and database entry
						wg.removeRegion(block.getWorld(), region.id);
						storage.deleteRegionByIdAsync(region.id);
						
						player.sendMessage(ColorUtil.success("✓ Protection region removed."));
					});
				}
			});
		});
	}
	
	private ItemStack createProtectionStoneItem(BlockType type) {
		ItemStack item = new ItemStack(type.getMaterial());
		ItemMeta meta = item.getItemMeta();
		if (meta != null) {
			if (type.getDisplayName() != null) {
				meta.setDisplayName(ColorUtil.TITLE + type.getDisplayName());
			}
			// Add lore to make it clear this is a protection stone
			meta.setLore(Arrays.asList(
				ColorUtil.DESCRIPTION + "Protection Stone",
				ColorUtil.SECONDARY + "Place to create a protected region",
				ColorUtil.HIGHLIGHT + "Right-click to manage"
			));
			item.setItemMeta(meta);
		}
		return item;
	}
}
