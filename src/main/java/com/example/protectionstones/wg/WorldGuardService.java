package com.example.protectionstones.wg;

import com.example.protectionstones.config.ConfigService;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.bukkit.World;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class WorldGuardService {
	private final ConfigService configService;
	private final WorldGuardPlugin wgPlugin;

	public WorldGuardService(ConfigService configService) {
		this.configService = configService;
		this.wgPlugin = WorldGuardPlugin.inst();
	}

	public Optional<ProtectedRegion> createRegion(World world, String regionId, UUID owner, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		RegionManager rm = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
		if (rm == null) return Optional.empty();
		ProtectedCuboidRegion region = new ProtectedCuboidRegion(regionId, BlockVector3.at(minX, minY, minZ), BlockVector3.at(maxX, maxY, maxZ));
		region.getOwners().addPlayer(owner);
		for (Map.Entry<String, String> e : configService.getFlagValues().entrySet()) {
			String name = e.getKey();
			String value = e.getValue();
			try {
				if ("passthrough".equals(name)) {
					region.setFlag(Flags.PASSTHROUGH, parseState(value));
				} else if ("pvp".equals(name)) {
					region.setFlag(Flags.PVP, parseState(value));
				}
			} catch (Exception ignored) { }
		}
		try {
			rm.addRegion(region);
			return Optional.of(region);
		} catch (Exception ex) {
			return Optional.empty();
		}
	}

	public boolean removeRegion(World world, String regionId) {
		RegionManager rm = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
		if (rm == null) return false;
		return rm.removeRegion(regionId) != null;
	}

	public boolean overlapsExisting(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		RegionManager rm = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
		if (rm == null) return false;
		ProtectedCuboidRegion probe = new ProtectedCuboidRegion("__probe__", BlockVector3.at(minX, minY, minZ), BlockVector3.at(maxX, maxY, maxZ));
		return rm.getApplicableRegions(probe).size() > 0;
	}

	private StateFlag.State parseState(String v) {
		String s = v.toLowerCase(Locale.ROOT);
		if (s.equals("allow") || s.equals("true") || s.equals("on") || s.equals("yes")) return StateFlag.State.ALLOW;
		return StateFlag.State.DENY;
	}

	public Optional<ProtectedRegion> getRegion(World world, String regionId) {
		RegionManager rm = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
		if (rm == null) return Optional.empty();
		ProtectedRegion r = rm.getRegion(regionId);
		return Optional.ofNullable(r);
	}

	public boolean setMember(World world, String regionId, UUID member, boolean add) {
		Optional<ProtectedRegion> reg = getRegion(world, regionId);
		if (reg.isEmpty()) return false;
		if (add) reg.get().getMembers().addPlayer(member); else reg.get().getMembers().removePlayer(member);
		return true;
	}

	public boolean setPvp(World world, String regionId, boolean allow) {
		Optional<ProtectedRegion> reg = getRegion(world, regionId);
		if (reg.isEmpty()) return false;
		reg.get().setFlag(Flags.PVP, allow ? StateFlag.State.ALLOW : StateFlag.State.DENY);
		return true;
	}

	public boolean setPassthrough(World world, String regionId, boolean allow) {
		Optional<ProtectedRegion> reg = getRegion(world, regionId);
		if (reg.isEmpty()) return false;
		reg.get().setFlag(Flags.PASSTHROUGH, allow ? StateFlag.State.ALLOW : StateFlag.State.DENY);
		return true;
	}

	public Optional<Boolean> isPvpAllowed(World world, String regionId) {
		Optional<ProtectedRegion> reg = getRegion(world, regionId);
		if (reg.isEmpty()) return Optional.empty();
		StateFlag.State s = reg.get().getFlag(Flags.PVP);
		return Optional.ofNullable(s == null ? null : s == StateFlag.State.ALLOW);
	}

	public Optional<Boolean> isPassthroughAllowed(World world, String regionId) {
		Optional<ProtectedRegion> reg = getRegion(world, regionId);
		if (reg.isEmpty()) return Optional.empty();
		StateFlag.State s = reg.get().getFlag(Flags.PASSTHROUGH);
		return Optional.ofNullable(s == null ? null : s == StateFlag.State.ALLOW);
	}
}
