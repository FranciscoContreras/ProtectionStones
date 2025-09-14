package com.example.protectionstones.listener;

import com.example.protectionstones.db.Storage;
import com.example.protectionstones.ui.MainMenu;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public class InteractListener implements Listener {
	private final Storage storage;
	private final MainMenu menu;

	public InteractListener(Storage storage, MainMenu menu) {
		this.storage = storage;
		this.menu = menu;
	}

	@EventHandler(ignoreCancelled = true)
	public void onInteract(PlayerInteractEvent e) {
		if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
		if (e.getClickedBlock() == null) return;
		var b = e.getClickedBlock();
		Player p = e.getPlayer();
		storage.findRegionByBlockAsync(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()).thenAccept(opt -> {
			opt.ifPresent(r -> {
				if (!p.getUniqueId().toString().equals(r.ownerUuid) && !p.hasPermission("protectionstones.admin")) return;
				Bukkit.getScheduler().runTask(Bukkit.getPluginManager().getPlugin("ProtectionStones"), () -> {
					p.openInventory(menu.build(p));
				});
			});
		});
	}
}
