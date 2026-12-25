package com.lumin.core;

/**
 * Module categories used by the module manager and the click GUI.
 */
public enum Category {
	COMBAT("Combat", 0xFFFF5D7E),
	VISUALS("Visuals", 0xFF7DE2D1),
	ESP("ESP", 0xFF9B7BFF),
	HUD("HUD", 0xFF6FB6FF),
	MACROS("Macros", 0xFFFFC46B),
	MISC("Misc", 0xFFB8C0CC);

	private final String displayName;
	private final int accentColor;

	Category(String displayName, int accentColor) {
		this.displayName = displayName;
		this.accentColor = accentColor;
	}

	public String getDisplayName() {
		return displayName;
	}

	public int getAccentColor() {
		return accentColor;
	}
}
