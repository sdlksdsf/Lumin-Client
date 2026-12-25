package com.lumin.core;

/**
 * Lumin's visual identity: a luminous violet/cyan palette over deep slate glass.
 *
 * <p>Tokens are grouped by role (surface, stroke, text, state) so every screen
 * and HUD widget pulls from the same place and the whole client restyles at once.</p>
 */
public final class Theme {
	private Theme() {
	}

	// --- Brand ---------------------------------------------------------
	public static final int ACCENT = 0xFF9B7BFF;
	public static final int ACCENT_SOFT = 0xFFB9A2FF;
	public static final int ACCENT_DARK = 0xFF6A4BD6;
	public static final int ACCENT_DEEP = 0xFF3C2B7A;
	public static final int CYAN = 0xFF62E6FF;
	public static final int CYAN_DEEP = 0xFF1E5E78;

	// --- State ---------------------------------------------------------
	public static final int SUCCESS = 0xFF54E39B;
	public static final int WARNING = 0xFFFFC46B;
	public static final int DANGER = 0xFFFF5D7E;

	// --- Surfaces ------------------------------------------------------
	public static final int PANEL = 0xF4171526;
	public static final int PANEL_GLASS = 0xEE14121F;
	public static final int PANEL_DEEP = 0xF00C0A14;
	public static final int PANEL_ALT = 0xF01D1A2C;
	public static final int PANEL_HEADER = 0xFF221E38;
	public static final int PANEL_HEADER_DIM = 0xFF1A1729;
	public static final int ROW = 0x14FFFFFF;
	public static final int ROW_HOVER = 0x1FFFFFFF;
	public static final int ROW_ACTIVE = 0x339B7BFF;

	public static final int OUTLINE = 0x509B7BFF;
	public static final int OUTLINE_SOFT = 0x1AFFFFFF;
	public static final int OUTLINE_STRONG = 0x809B7BFF;
	public static final int DIVIDER = 0x1FFFFFFF;

	public static final int SHADOW_1 = 0x66000000;
	public static final int SHADOW_2 = 0x44000000;
	public static final int SHADOW_3 = 0x26000000;

	public static final int TEXT = 0xFFF4F2FB;
	public static final int TEXT_DIM = 0xFF9C96BA;
	public static final int TEXT_MUTED = 0xFF6E6889;
	public static final int TEXT_INVERSE = 0xFF0E0C16;

	public static final int BACKGROUND_DIM = 0xC8060510;

	public static final float RADIUS = 6.0F;
	public static final float RADIUS_LG = 10.0F;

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

	/** Accent gradient pair, used for brand marks and active strokes. */
	public static int accentTop() {
		return ACCENT_SOFT;
	}

	public static int accentBottom() {
		return ACCENT_DARK;
	}
}
