package com.example.protectionstones.db;

import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class Storage {
	private final String jdbcUrl;
	private final String username;
	private final String password;
	private final boolean isSqlite;

	public Storage(String jdbcUrl, String username, String password, boolean sqlite) {
		this.jdbcUrl = jdbcUrl;
		this.username = username;
		this.password = password;
		this.isSqlite = sqlite;
	}

	public void close() { 
		// No connection pool to close for simple JDBC
	}

	private Connection getConnection() throws SQLException {
		if (isSqlite) {
			return DriverManager.getConnection(jdbcUrl);
		} else {
			return DriverManager.getConnection(jdbcUrl, username, password);
		}
	}

	public void initSchema() throws SQLException {
		try (Connection c = getConnection(); Statement st = c.createStatement()) {
			st.executeUpdate("CREATE TABLE IF NOT EXISTS regions (" +
					"id TEXT PRIMARY KEY, owner_uuid TEXT NOT NULL, world TEXT NOT NULL, x INT, y INT, z INT, block_key TEXT NOT NULL, " +
					"min_x INT, min_y INT, min_z INT, max_x INT, max_y INT, max_z INT, created_at BIGINT NOT NULL)");
			st.executeUpdate("CREATE TABLE IF NOT EXISTS members (" +
					"region_id TEXT NOT NULL, member_uuid TEXT NOT NULL, role TEXT NOT NULL, " +
					"PRIMARY KEY(region_id, member_uuid))");
			st.executeUpdate("CREATE INDEX IF NOT EXISTS idx_regions_owner ON regions(owner_uuid)");
			st.executeUpdate("CREATE INDEX IF NOT EXISTS idx_regions_world ON regions(world)");
		}
	}

	public CompletableFuture<Void> insertRegionAsync(RegionRecord rec) {
		return CompletableFuture.runAsync(() -> {
			String sql = "INSERT INTO regions(id, owner_uuid, world, x, y, z, block_key, min_x, min_y, min_z, max_x, max_y, max_z, created_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
			try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
				ps.setString(1, rec.id);
				ps.setString(2, rec.ownerUuid);
				ps.setString(3, rec.world);
				ps.setInt(4, rec.x);
				ps.setInt(5, rec.y);
				ps.setInt(6, rec.z);
				ps.setString(7, rec.blockKey);
				ps.setInt(8, rec.minX);
				ps.setInt(9, rec.minY);
				ps.setInt(10, rec.minZ);
				ps.setInt(11, rec.maxX);
				ps.setInt(12, rec.maxY);
				ps.setInt(13, rec.maxZ);
				ps.setLong(14, rec.createdAt);
				ps.executeUpdate();
			} catch (SQLException e) { throw new RuntimeException(e); }
		});
	}

	public CompletableFuture<Optional<RegionRecord>> findRegionByBlockAsync(String world, int x, int y, int z) {
		return CompletableFuture.supplyAsync(() -> {
			String sql = "SELECT * FROM regions WHERE world=? AND x=? AND y=? AND z=?";
			try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
				ps.setString(1, world);
				ps.setInt(2, x);
				ps.setInt(3, y);
				ps.setInt(4, z);
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) return Optional.of(mapRegion(rs));
					return Optional.empty();
				}
			} catch (SQLException e) { throw new RuntimeException(e); }
		});
	}

	public CompletableFuture<Integer> countRegionsByOwnerAndKeyAsync(String ownerUuid, String blockKey) {
		return CompletableFuture.supplyAsync(() -> {
			String sql = "SELECT COUNT(*) FROM regions WHERE owner_uuid=? AND block_key=?";
			try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
				ps.setString(1, ownerUuid);
				ps.setString(2, blockKey);
				try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
			} catch (SQLException e) { throw new RuntimeException(e); }
		});
	}

	public CompletableFuture<Void> deleteRegionByIdAsync(String id) {
		return CompletableFuture.runAsync(() -> {
			try (Connection c = getConnection()) {
				c.setAutoCommit(false);
				try (PreparedStatement p1 = c.prepareStatement("DELETE FROM members WHERE region_id=?");
					 PreparedStatement p2 = c.prepareStatement("DELETE FROM regions WHERE id=?")) {
					p1.setString(1, id);
					p1.executeUpdate();
					p2.setString(1, id);
					p2.executeUpdate();
					c.commit();
				}
			}
			catch (SQLException e) { throw new RuntimeException(e); }
		});
	}

	public CompletableFuture<List<String>> listMembersAsync(String regionId) {
		return CompletableFuture.supplyAsync(() -> {
			String sql = "SELECT member_uuid FROM members WHERE region_id=?";
			List<String> result = new ArrayList<>();
			try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
				ps.setString(1, regionId);
				try (ResultSet rs = ps.executeQuery()) { while (rs.next()) result.add(rs.getString(1)); }
			} catch (SQLException e) { throw new RuntimeException(e); }
			return result;
		});
	}

	public CompletableFuture<Void> addMemberAsync(String regionId, String memberUuid, String role) {
		return CompletableFuture.runAsync(() -> {
			String sql = "INSERT OR REPLACE INTO members(region_id, member_uuid, role) VALUES(?,?,?)";
			if (!isSqlite) sql = "INSERT INTO members(region_id, member_uuid, role) VALUES(?,?,?) ON DUPLICATE KEY UPDATE role=VALUES(role)";
			try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
				ps.setString(1, regionId);
				ps.setString(2, memberUuid);
				ps.setString(3, role);
				ps.executeUpdate();
			} catch (SQLException e) { throw new RuntimeException(e); }
		});
	}

	public CompletableFuture<Void> removeMemberAsync(String regionId, String memberUuid) {
		return CompletableFuture.runAsync(() -> {
			String sql = "DELETE FROM members WHERE region_id=? AND member_uuid=?";
			try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
				ps.setString(1, regionId);
				ps.setString(2, memberUuid);
				ps.executeUpdate();
			} catch (SQLException e) { throw new RuntimeException(e); }
		});
	}

	private static RegionRecord mapRegion(ResultSet rs) throws SQLException {
		RegionRecord r = new RegionRecord();
		r.id = rs.getString("id");
		r.ownerUuid = rs.getString("owner_uuid");
		r.world = rs.getString("world");
		r.x = rs.getInt("x");
		r.y = rs.getInt("y");
		r.z = rs.getInt("z");
		r.blockKey = rs.getString("block_key");
		r.minX = rs.getInt("min_x");
		r.minY = rs.getInt("min_y");
		r.minZ = rs.getInt("min_z");
		r.maxX = rs.getInt("max_x");
		r.maxY = rs.getInt("max_y");
		r.maxZ = rs.getInt("max_z");
		r.createdAt = rs.getLong("created_at");
		return r;
	}



	public static class RegionRecord {
		public String id;
		public String ownerUuid;
		public String world;
		public int x, y, z;
		public String blockKey;
		public int minX, minY, minZ, maxX, maxY, maxZ;
		public long createdAt;
	}
}
