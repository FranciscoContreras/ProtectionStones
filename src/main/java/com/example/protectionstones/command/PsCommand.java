package com.example.protectionstones.command;

import com.example.protectionstones.db.Storage;
import com.example.protectionstones.service.RecipeService;
import com.example.protectionstones.service.VisualizationService;
import com.example.protectionstones.util.ColorUtil;
import com.example.protectionstones.wg.WorldGuardService;
import com.example.protectionstones.ProtectionStonesPlugin;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PsCommand implements CommandExecutor {
	private final Storage storage;
	private final VisualizationService viz;
	private final WorldGuardService wg;
	private final ProtectionStonesPlugin plugin;

	public PsCommand(Storage storage, VisualizationService viz, WorldGuardService wg, ProtectionStonesPlugin plugin) {
		this.storage = storage;
		this.viz = viz;
		this.wg = wg;
		this.plugin = plugin;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player)) {
			sender.sendMessage(ColorUtil.error("This command is for players only."));
			return true;
		}
		Player p = (Player) sender;
		if (args.length == 0) {
			p.sendMessage(ColorUtil.brand("◈ ProtectionStones Commands ◈"));
			p.sendMessage(ColorUtil.HIGHLIGHT + "/ps show" + ColorUtil.DESCRIPTION + " - Show region boundaries");
			p.sendMessage(ColorUtil.HIGHLIGHT + "/ps recipes" + ColorUtil.DESCRIPTION + " - Discover all recipes");
			if (p.hasPermission("protectionstones.admin")) {
				p.sendMessage(ColorUtil.HIGHLIGHT + "/ps reload" + ColorUtil.DESCRIPTION + " - Reload configuration");
			}
			return true;
		}
		if (args[0].equalsIgnoreCase("show")) {
			var b = p.getTargetBlockExact(6);
			if (b == null) { 
				p.sendMessage(ColorUtil.error("Look at your protection block first.")); 
				return true; 
			}
			storage.findRegionByBlockAsync(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()).thenAccept(opt -> {
				if (opt.isPresent()) {
					var r = opt.get();
					var w = Bukkit.getWorld(r.world);
					if (w != null) {
						viz.showCuboid(p, w, r.minX, r.minY, r.minZ, r.maxX, r.maxY, r.maxZ, 8);
						p.sendMessage(ColorUtil.success("◈ Showing protected region boundaries ◈"));
					}
				} else {
					p.sendMessage(ColorUtil.error("No protection region found at that location."));
				}
			});
			return true;
		} else if (args[0].equalsIgnoreCase("recipes")) {
			RecipeService recipes = Bukkit.getServicesManager().load(RecipeService.class);
			if (recipes != null) {
				recipes.discoverAllRecipesForPlayer(p);
			} else {
				p.sendMessage(ColorUtil.error("Recipe service not available."));
			}
			return true;
		} else if (args[0].equalsIgnoreCase("reload")) {
			if (!p.hasPermission("protectionstones.admin") && !p.hasPermission("protectionstones.reload")) {
				p.sendMessage(ColorUtil.error("You don't have permission to reload the plugin."));
				return true;
			}
			try {
				plugin.reloadPlugin();
				p.sendMessage(ColorUtil.success("✓ ProtectionStones configuration reloaded!"));
				p.sendMessage(ColorUtil.brand("◈ New recipes and settings are now active ◈"));
			} catch (Exception ex) {
				p.sendMessage(ColorUtil.error("Failed to reload: " + ex.getMessage()));
				plugin.getLogger().severe("Reload failed: " + ex.getMessage());
			}
			return true;
		}
		return false;
	}
}
