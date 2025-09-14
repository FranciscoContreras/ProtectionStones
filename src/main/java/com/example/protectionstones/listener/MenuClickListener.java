package com.example.protectionstones.listener;

import com.example.protectionstones.db.Storage;
import com.example.protectionstones.service.VisualizationService;
import com.example.protectionstones.ui.MembersMenu;
import com.example.protectionstones.ui.FlagsMenu;
import com.example.protectionstones.util.ColorUtil;
import com.example.protectionstones.wg.WorldGuardService;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.EventPriority;
import java.util.UUID;

public class MenuClickListener implements Listener {
	private final Storage storage;
	private final VisualizationService viz;
	private final MembersMenu membersMenu;
	private final FlagsMenu flagsMenu;
	private final java.util.Map<UUID, String> awaitingNameForRegion = new java.util.concurrent.ConcurrentHashMap<>();
	private final java.util.Map<UUID, String> playerToRegionId = new java.util.concurrent.ConcurrentHashMap<>();
	private final WorldGuardService wg;

	public MenuClickListener(Storage storage, VisualizationService viz) {
		this.storage = storage;
		this.viz = viz;
		this.membersMenu = new MembersMenu(storage);
		this.flagsMenu = new FlagsMenu();
		this.wg = new WorldGuardService(new com.example.protectionstones.config.ConfigService(Bukkit.getPluginManager().getPlugin("ProtectionStones").getConfig()));
	}

	@EventHandler(ignoreCancelled = true)
	public void onClick(InventoryClickEvent e) {
		if (e.getView().getTitle() == null || !ChatColor.stripColor(e.getView().getTitle()).equals("Protection Stones")) return;
		e.setCancelled(true);
		if (!(e.getWhoClicked() instanceof Player)) return;
		Player p = (Player) e.getWhoClicked();
		if (e.getCurrentItem() == null || e.getCurrentItem().getType() == Material.AIR) return;
		int slot = e.getRawSlot();
		if (slot == 20) {
			var b = p.getTargetBlockExact(6);
			if (b == null) { p.sendMessage(ColorUtil.error("Look at your protection block first.")); return; }
			storage.findRegionByBlockAsync(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()).thenAccept(opt -> {
				opt.ifPresent(r -> {
					playerToRegionId.put(p.getUniqueId(), r.id);
					Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> p.openInventory(membersMenu.build(p, r.id)));
				});
			});
		} else if (slot == 24) {
			p.openInventory(flagsMenu.build(p));
		} else if (slot == 40) {
			// Show region around the block the player is looking at
			var b = p.getTargetBlockExact(6);
			if (b == null) { p.sendMessage(ColorUtil.error("Look at your protection block first.")); return; }
			storage.findRegionByBlockAsync(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()).thenAccept(opt -> {
				opt.ifPresent(r -> {
					var w = Bukkit.getWorld(r.world);
					if (w != null) {
						Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
							viz.showCuboid(p, w, r.minX, r.minY, r.minZ, r.maxX, r.maxY, r.maxZ, 8);
							p.sendMessage(ColorUtil.success("◈ Showing protected region boundaries ◈"));
						});
					}
				});
			});
		}
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onMembersClick(InventoryClickEvent e) {
		if (!(e.getWhoClicked() instanceof Player)) return;
		Player p = (Player) e.getWhoClicked();
		String title = ChatColor.stripColor(e.getView().getTitle());
		if (title == null || !title.contains("Region Members")) return;
		e.setCancelled(true);
		int slot = e.getRawSlot();
		if (slot == 45) {
			String regionId = playerToRegionId.get(p.getUniqueId());
			if (regionId != null) {
				awaitingNameForRegion.put(p.getUniqueId(), regionId);
				p.closeInventory();
				p.sendMessage(ColorUtil.brand("✚ Type the player name to add as member:"));
			} else {
				p.sendMessage(ColorUtil.error("Region not found. Please try again."));
			}
		} else if (slot >= 10 && slot < 45 && e.getCurrentItem() != null && e.getCurrentItem().getType() == Material.PLAYER_HEAD) {
			String name = ChatColor.stripColor(e.getCurrentItem().getItemMeta() != null ? e.getCurrentItem().getItemMeta().getDisplayName() : "");
			if (name.isEmpty()) return;
			var offline = Bukkit.getOfflinePlayer(name.replace("👤 ", ""));
			String regionId = playerToRegionId.get(p.getUniqueId());
			if (regionId != null) {
				var b = p.getTargetBlockExact(6);
				if (b != null) {
					storage.removeMemberAsync(regionId, offline.getUniqueId().toString());
					wg.setMember(b.getWorld(), regionId, offline.getUniqueId(), false);
					p.sendMessage(ColorUtil.success("✓ Removed member: " + offline.getName()));
				}
				p.closeInventory();
			}
		} else if (slot == 53) {
			// Back button - reopen main menu
			var b = p.getTargetBlockExact(6);
			if (b != null) {
				storage.findRegionByBlockAsync(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()).thenAccept(opt -> {
					if (opt.isPresent()) {
						Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
							p.openInventory(new com.example.protectionstones.ui.MainMenu(storage, viz).build(p));
						});
					}
				});
			}
		}
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onFlagsClick(InventoryClickEvent e) {
		if (!(e.getWhoClicked() instanceof Player)) return;
		Player p = (Player) e.getWhoClicked();
		String title = ChatColor.stripColor(e.getView().getTitle());
		if (title == null || !title.contains("Region Flags")) return;
		e.setCancelled(true);
		int slot = e.getRawSlot();
		
		var b = p.getTargetBlockExact(6);
		if (b == null) { p.sendMessage(ColorUtil.error("Look at your protection block first.")); return; }
		
		if (slot == 10) { // PvP toggle
			storage.findRegionByBlockAsync(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()).thenAccept(opt -> {
				opt.ifPresent(r -> {
					// Toggle PvP flag
					boolean currentPvp = wg.isPvpAllowed(b.getWorld(), r.id).orElse(false);
					wg.setPvp(b.getWorld(), r.id, !currentPvp);
					Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
						p.sendMessage(ColorUtil.success("✓ PvP " + (!currentPvp ? "enabled" : "disabled") + " for this region"));
					});
				});
			});
		} else if (slot == 12) { // Passthrough toggle
			storage.findRegionByBlockAsync(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()).thenAccept(opt -> {
				opt.ifPresent(r -> {
					// Toggle Passthrough flag
					boolean currentPass = wg.isPassthroughAllowed(b.getWorld(), r.id).orElse(false);
					wg.setPassthrough(b.getWorld(), r.id, !currentPass);
					Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
						p.sendMessage(ColorUtil.success("✓ Passthrough " + (!currentPass ? "enabled" : "disabled") + " for this region"));
					});
				});
			});
		} else if (slot == 26) {
			// Back button - reopen main menu
			storage.findRegionByBlockAsync(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()).thenAccept(opt -> {
				if (opt.isPresent()) {
					Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
						p.openInventory(new com.example.protectionstones.ui.MainMenu(storage, viz).build(p));
					});
				}
			});
		}
	}

	@EventHandler
	public void onChat(AsyncPlayerChatEvent e) {
		UUID id = e.getPlayer().getUniqueId();
		if (!awaitingNameForRegion.containsKey(id)) return;
		e.setCancelled(true);
		String name = e.getMessage().trim();
		String regionId = awaitingNameForRegion.remove(id);
		var offline = Bukkit.getOfflinePlayer(name);
		storage.addMemberAsync(regionId, offline.getUniqueId().toString(), "MEMBER");
		Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
			var b = e.getPlayer().getTargetBlockExact(6);
			if (b != null) wg.setMember(b.getWorld(), regionId, offline.getUniqueId(), true);
			e.getPlayer().sendMessage(ColorUtil.success("✓ Added member: " + name));
		});
	}

	@EventHandler
	public void onPlayerQuit(PlayerQuitEvent e) {
		UUID id = e.getPlayer().getUniqueId();
		awaitingNameForRegion.remove(id);
		playerToRegionId.remove(id);
	}

	@EventHandler
	public void onInventoryClose(InventoryCloseEvent e) {
		if (!(e.getPlayer() instanceof Player)) return;
		Player p = (Player) e.getPlayer();
		String title = ChatColor.stripColor(e.getView().getTitle());
		
		// Clean up region mapping when closing non-main menus
		if (title != null && !title.equals("Protection Stones")) {
			// Keep the mapping for a bit in case they reopen quickly
			Bukkit.getScheduler().runTaskLater(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
				if (!p.getOpenInventory().getTitle().equals(e.getView().getTitle())) {
					playerToRegionId.remove(p.getUniqueId());
				}
			}, 100L); // 5 seconds
		}
	}
}
