package com.lumin.core;

/**
 * Lumin's visual identity: a cool, luminous violet/cyan palette on deep slate
 * glass panels.
 */
public final class Theme {
	private Theme() {
	}

	public static final int ACCENT = 0xFF9B7BFF;
	public static final int ACCENT_SOFT = 0xFFB9A2FF;
	public static final int ACCENT_DARK = 0xFF6A4BD6;
	public static final int CYAN = 0xFF62E6FF;
	public static final int SUCCESS = 0xFF54E39B;
	public static final int WARNING = 0xFFFFC46B;
	public static final int DANGER = 0xFFFF5D7E;

	public static final int PANEL = 0xF01A1826;
	public static final int PANEL_ALT = 0xF0211F30;
	public static final int PANEL_HEADER = 0xFF2A2740;
	public static final int OUTLINE = 0x509B7BFF;
	public static final int DIVIDER = 0x33FFFFFF;

	public static final int TEXT = 0xFFF2F0FA;
	public static final int TEXT_DIM = 0xFF9A94B8;
	public static final int TEXT_MUTED = 0xFF6B6584;

	public static final int BACKGROUND_DIM = 0xB2080710;

	public static final float RADIUS = 5.0F;

	/** Linear blend of two ARGB colours. */
	public static int mix(int from, int to, float t) {
		t = Math.max(0.0F, Math.min(1.0F, t));
		int a = (int) (((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
		int r = (int) (((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
		int g = (int) (((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
		int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	public static int withAlpha(int color, float alpha) {
		int a = Math.round(((color >>> 24) & 0xFF) * Math.max(0.0F, Math.min(1.0F, alpha)));
		return (a << 24) | (color & 0x00FFFFFF);
	}

	/** Health -> colour ramp used by ESP and HUD elements. */
	public static int healthColor(float health, float maxHealth) {
		float ratio = maxHealth <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, health / maxHealth));
		if (ratio > 0.6F) {
			return mix(WARNING, SUCCESS, (ratio - 0.6F) / 0.4F);
		}
		return mix(DANGER, WARNING, ratio / 0.6F);
	}
}
