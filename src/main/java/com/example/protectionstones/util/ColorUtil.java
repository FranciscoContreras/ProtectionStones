package com.example.protectionstones.util;

import net.md_5.bungee.api.ChatColor;

public class ColorUtil {
	// Brand colors
	public static final ChatColor LIME_GREEN = ChatColor.of("#B4E717");
	public static final ChatColor BRIGHT_GREEN = ChatColor.of("#c2f536");
	
	// UI colors
	public static final ChatColor SUCCESS = LIME_GREEN;
	public static final ChatColor PRIMARY = BRIGHT_GREEN;
	public static final ChatColor SECONDARY = ChatColor.GRAY;
	public static final ChatColor ERROR = ChatColor.RED;
	public static final ChatColor WARNING = ChatColor.YELLOW;
	public static final ChatColor INFO = ChatColor.AQUA;
	
	// Text formatting
	public static final ChatColor TITLE = BRIGHT_GREEN;
	public static final ChatColor SUBTITLE = LIME_GREEN;
	public static final ChatColor DESCRIPTION = ChatColor.GRAY;
	public static final ChatColor HIGHLIGHT = LIME_GREEN;
	
	public static String colorize(String text) {
		return ChatColor.translateAlternateColorCodes('&', text);
	}
	
	public static String brand(String text) {
		return TITLE + text;
	}
	
	public static String success(String text) {
		return SUCCESS + text;
	}
	
	public static String error(String text) {
		return ERROR + text;
	}
}
