package com.example.protectionstones.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.*;

public class ConfigService {
	private final FileConfiguration config;
	private final boolean verticalWorld;
	private final boolean showOutlineOnPlace;
	private final int outlineSeconds;
	private final Map<String, BlockType> keyToBlockType;
	private final Map<String, String> flagValues;
	private final StorageType storageType;
	private final SqlConfig sqlConfig;

	public enum StorageType { SQLITE, MYSQL }

	public static class SqlConfig {
		public final String sqliteFile;
		public final String host;
		public final int port;
		public final String database;
		public final String username;
		public final String password;
		public final int maximumPoolSize;
		public final int minimumIdle;
		public final long connectionTimeoutMs;

		public SqlConfig(String sqliteFile, String host, int port, String database, String username, String password, int maxPool, int minIdle, long connTimeout) {
			this.sqliteFile = sqliteFile;
			this.host = host;
			this.port = port;
			this.database = database;
			this.username = username;
			this.password = password;
			this.maximumPoolSize = maxPool;
			this.minimumIdle = minIdle;
			this.connectionTimeoutMs = connTimeout;
		}
	}

	public ConfigService(FileConfiguration config) {
		this.config = config;
		this.verticalWorld = config.getBoolean("settings.vertical_world", true);
		this.showOutlineOnPlace = config.getBoolean("settings.show_outline_on_place", true);
		this.outlineSeconds = config.getInt("settings.outline_seconds", 8);

		ConfigurationSection flagsSec = config.getConfigurationSection("flags");
		this.flagValues = new HashMap<>();
		if (flagsSec != null) {
			for (String key : flagsSec.getKeys(false)) {
				flagValues.put(key.toLowerCase(Locale.ROOT), String.valueOf(flagsSec.get(key)));
			}
		}

		String type = config.getString("storage.type", "sqlite").toLowerCase(Locale.ROOT);
		this.storageType = type.equals("mysql") ? StorageType.MYSQL : StorageType.SQLITE;
		String sqliteFile = config.getString("storage.sqlite.file", "plugins/ProtectionStones/data.db");
		String host = config.getString("storage.mysql.host", "localhost");
		int port = config.getInt("storage.mysql.port", 3306);
		String database = config.getString("storage.mysql.database", "protectionstones");
		String username = config.getString("storage.mysql.username", "root");
		String password = config.getString("storage.mysql.password", "password");
		int maxPool = config.getInt("storage.mysql.pool.maximumPoolSize", 10);
		int minIdle = config.getInt("storage.mysql.pool.minimumIdle", 2);
		long connTimeout = config.getLong("storage.mysql.pool.connectionTimeoutMs", 10000L);
		this.sqlConfig = new SqlConfig(sqliteFile, host, port, database, username, password, maxPool, minIdle, connTimeout);

		ConfigurationSection blocks = config.getConfigurationSection("blocks");
		Map<String, BlockType> temp = new LinkedHashMap<>();
		if (blocks != null) {
			for (String key : blocks.getKeys(false)) {
				ConfigurationSection b = blocks.getConfigurationSection(key);
				if (b == null) continue;
				Material material = Material.matchMaterial(b.getString("material", "STONE"));
				ConfigurationSection radius = b.getConfigurationSection("radius");
				int rx = radius != null ? radius.getInt("x", 16) : 16;
				int ry = radius != null ? radius.getInt("y", 16) : 16;
				int rz = radius != null ? radius.getInt("z", 16) : 16;
				double price = b.getDouble("price", 0.0);
				int max = b.getInt("max_per_player", 1);
				String display = b.getString("display_name", key);

				ConfigurationSection recipeSec = b.getConfigurationSection("recipe");
				BlockType.RecipeDefinition recipe = null;
				if (recipeSec != null && recipeSec.getBoolean("enabled", false)) {
					List<String> shapeList = recipeSec.getStringList("shape");
					String[] shape = shapeList.stream().limit(3).toArray(String[]::new);
					ConfigurationSection ingSec = recipeSec.getConfigurationSection("ingredients");
					Map<Character, Material> ings = new HashMap<>();
					if (ingSec != null) {
						for (String c : ingSec.getKeys(false)) {
							Material m = Material.matchMaterial(ingSec.getString(c));
							if (m != null && c.length() == 1) ings.put(c.charAt(0), m);
						}
					}
					recipe = new BlockType.RecipeDefinition(true, shape, ings);
				}
				if (material != null) {
					temp.put(key.toLowerCase(Locale.ROOT), new BlockType(key.toLowerCase(Locale.ROOT), material, rx, ry, rz, price, max, display, recipe));
				}
			}
		}
		this.keyToBlockType = Collections.unmodifiableMap(temp);
	}

	public boolean isVerticalWorld() { return verticalWorld; }
	public boolean isShowOutlineOnPlace() { return showOutlineOnPlace; }
	public int getOutlineSeconds() { return outlineSeconds; }
	public Map<String, String> getFlagValues() { return flagValues; }
	public Map<String, BlockType> getBlockTypes() { return keyToBlockType; }
	public StorageType getStorageType() { return storageType; }
	public SqlConfig getSqlConfig() { return sqlConfig; }
}
