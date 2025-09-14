package com.example.protectionstones.listener;

import com.example.protectionstones.config.BlockType;
import com.example.protectionstones.config.ConfigService;
import com.example.protectionstones.db.Storage;
import com.example.protectionstones.db.Storage.RegionRecord;
import com.example.protectionstones.service.EconomyService;
import com.example.protectionstones.service.VisualizationService;
import com.example.protectionstones.util.ColorUtil;
import com.example.protectionstones.util.RegionIdUtil;
import com.example.protectionstones.wg.WorldGuardService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class BlockPlaceListener implements Listener {
	private final ConfigService configService;
	private final Storage storage;
	private final WorldGuardService wg;
	private final EconomyService economy;
	private final VisualizationService viz;

	public BlockPlaceListener(ConfigService configService, Storage storage, WorldGuardService wg, EconomyService economy, VisualizationService viz) {
		this.configService = configService;
		this.storage = storage;
		this.wg = wg;
		this.economy = economy;
		this.viz = viz;
	}

	@EventHandler(ignoreCancelled = true)
	public void onPlace(BlockPlaceEvent event) {
		Player player = event.getPlayer();
		Block block = event.getBlockPlaced();
		Material placed = block.getType();

		// Check if this is actually a protection stone item (not just any block of this material)
		BlockType match = null;
		for (BlockType t : configService.getBlockTypes().values()) {
			if (t.getMaterial() == placed) {
				// Check if the item in hand is a protection stone (has the custom name/lore)
				if (isProtectionStoneItem(event.getItemInHand(), t)) {
					match = t;
					break;
				}
			}
		}
		if (match == null) return;

		String perm = "protectionstones.place." + match.getKey();
		if (!player.hasPermission("protectionstones.place.*") && !player.hasPermission(perm)) {
			player.sendMessage(ColorUtil.error("You don't have permission to place this protection block."));
			event.setCancelled(true);
			return;
		}

		UUID uuid = player.getUniqueId();
		int max = match.getMaxPerPlayer();
		if (!player.hasPermission("protectionstones.bypass.limit") && max > 0) {
			final BlockPlaceEvent finalEvent = event;
			final Block finalBlock = block;
			final Player finalPlayer = player;
			final BlockType finalMatch = match;
			storage.countRegionsByOwnerAndKeyAsync(uuid.toString(), match.getKey()).thenAccept(count -> {
				if (count >= max) {
					finalPlayer.sendMessage(ColorUtil.error("You've reached the maximum limit of " + max + " " + finalMatch.getDisplayName() + "(s)."));
					Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
						finalEvent.setCancelled(true);
						finalBlock.setType(Material.AIR);
					});
				}
			});
		}

		double price = match.getPrice();
		if (price > 0 && !economy.withdraw(player, price)) {
			player.sendMessage(ColorUtil.error("Insufficient funds! " + match.getDisplayName() + " costs $" + String.format("%.2f", price)));
			event.setCancelled(true);
			return;
		}

		int rx = match.getRadiusX();
		int ry = match.getRadiusY();
		int rz = match.getRadiusZ();
		World world = block.getWorld();
		int x = block.getX();
		int y = block.getY();
		int z = block.getZ();

		int minY, maxY;
		if (configService.isVerticalWorld()) {
			minY = world.getMinHeight();
			maxY = world.getMaxHeight() - 1;
		} else {
			minY = Math.max(world.getMinHeight(), y - ry);
			maxY = Math.min(world.getMaxHeight() - 1, y + ry);
		}
		int minX = x - rx, maxX = x + rx, minZ = z - rz, maxZ = z + rz;

		if (wg.overlapsExisting(world, minX, minY, minZ, maxX, maxY, maxZ)) {
			player.sendMessage(ColorUtil.error("Cannot place here - this area overlaps with an existing protected region."));
			event.setCancelled(true);
			return;
		}

		String regionId = RegionIdUtil.generateRegionId(uuid, match.getKey(), x, y, z);
		if (wg.createRegion(world, regionId, uuid, minX, minY, minZ, maxX, maxY, maxZ).isEmpty()) {
			player.sendMessage(ColorUtil.error("Failed to create protected region. Check server configuration."));
			event.setCancelled(true);
			return;
		}

		RegionRecord rec = new RegionRecord();
		rec.id = regionId;
		rec.ownerUuid = uuid.toString();
		rec.world = world.getName();
		rec.x = x; rec.y = y; rec.z = z;
		rec.blockKey = match.getKey();
		rec.minX = minX; rec.minY = minY; rec.minZ = minZ; rec.maxX = maxX; rec.maxY = maxY; rec.maxZ = maxZ;
		rec.createdAt = System.currentTimeMillis();
		storage.insertRegionAsync(rec);

		if (configService.isShowOutlineOnPlace()) {
			viz.showCuboid(player, world, minX, minY, minZ, maxX, maxY, maxZ, configService.getOutlineSeconds());
		}

		player.sendMessage(ColorUtil.success("✓ Protection region created!"));
		player.sendMessage(ColorUtil.brand("◈ " + match.getDisplayName() + " ◈ ") + ColorUtil.DESCRIPTION + "Right-click to manage");
	}
	
	private boolean isProtectionStoneItem(org.bukkit.inventory.ItemStack item, BlockType type) {
		if (item == null || item.getType() != type.getMaterial()) return false;
		
		// Check if it has custom meta (name or lore indicating it's a protection stone)
		if (!item.hasItemMeta()) return false;
		
		org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
		if (meta == null) return false;
		
		// Check if it has the protection stone display name
		if (meta.hasDisplayName()) {
			String displayName = org.bukkit.ChatColor.stripColor(meta.getDisplayName());
			if (displayName.equals(type.getDisplayName())) {
				return true;
			}
		}
		
		// Check if it has protection stone lore
		if (meta.hasLore()) {
			java.util.List<String> lore = meta.getLore();
			if (lore != null) {
				for (String line : lore) {
					String stripped = org.bukkit.ChatColor.stripColor(line);
					if (stripped.contains("Protection Stone")) {
						return true;
					}
				}
			}
		}
		
		return false;
	}
}
