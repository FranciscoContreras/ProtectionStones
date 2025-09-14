package com.example.protectionstones.util;

import java.util.UUID;

public class RegionIdUtil {
	public static String generateRegionId(UUID ownerUuid, String blockKey, int x, int y, int z) {
		String base = ownerUuid.toString() + ":" + blockKey + ":" + x + ":" + y + ":" + z;
		return "ps_" + Integer.toHexString(base.hashCode());
	}
}
