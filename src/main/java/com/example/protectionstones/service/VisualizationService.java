package com.example.protectionstones.service;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

public class VisualizationService {
	private final Plugin plugin;

	public VisualizationService(Plugin plugin) { this.plugin = plugin; }

	public void showCuboid(Player player, World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int seconds) {
		new BukkitRunnable() {
			int ticks = 0;
			@Override public void run() {
				if (ticks++ > seconds * 4) { cancel(); return; } // Show for shorter time but more frequently
				// Show a 16-block high wall around the perimeter
				showWall(world, player, minX, minZ, maxX, maxZ);
			}
		}.runTaskTimer(plugin, 0L, 5L); // Run every 5 ticks (4 times per second)
	}

	private void showWall(World world, Player player, int minX, int minZ, int maxX, int maxZ) {
		// Use bright, visible particles
		Particle particle = Particle.END_ROD;
		int playerY = player.getLocation().getBlockY();
		int wallHeight = 16;
		int baseY = Math.max(world.getMinHeight(), playerY - 5); // Start a bit below player
		
		// North wall (minZ)
		for (int x = minX; x <= maxX; x += 2) {
			for (int y = baseY; y < baseY + wallHeight; y += 2) {
				spawn(world, x, y, minZ, particle);
			}
		}
		
		// South wall (maxZ)
		for (int x = minX; x <= maxX; x += 2) {
			for (int y = baseY; y < baseY + wallHeight; y += 2) {
				spawn(world, x, y, maxZ, particle);
			}
		}
		
		// West wall (minX)
		for (int z = minZ; z <= maxZ; z += 2) {
			for (int y = baseY; y < baseY + wallHeight; y += 2) {
				spawn(world, minX, y, z, particle);
			}
		}
		
		// East wall (maxX)
		for (int z = minZ; z <= maxZ; z += 2) {
			for (int y = baseY; y < baseY + wallHeight; y += 2) {
				spawn(world, maxX, y, z, particle);
			}
		}
		
		// Add some corner markers for better visibility
		for (int y = baseY; y < baseY + wallHeight; y++) {
			spawn(world, minX, y, minZ, Particle.FLAME);
			spawn(world, maxX, y, minZ, Particle.FLAME);
			spawn(world, minX, y, maxZ, Particle.FLAME);
			spawn(world, maxX, y, maxZ, Particle.FLAME);
		}
	}

	private void spawn(World w, int x, int y, int z, Particle p) {
		w.spawnParticle(p, new Location(w, x + 0.5, y + 0.5, z + 0.5), 1, 0, 0, 0, 0);
	}
}
