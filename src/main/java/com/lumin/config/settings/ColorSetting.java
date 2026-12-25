package com.lumin.config.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.lumin.config.Setting;

/**
 * ARGB colour setting. Stored as an int so it can be handed to the renderer
 * without allocation.
 */
public class ColorSetting extends Setting<Integer> {
	private final boolean allowAlpha;

	public ColorSetting(String name, String description, int defaultValue, boolean allowAlpha) {
		super(name, description, defaultValue);
		this.allowAlpha = allowAlpha;
	}

	public boolean isAlphaAllowed() {
		return allowAlpha;
	}

	public int getAlpha() {
		return allowAlpha ? (getValue() >>> 24) & 0xFF : 0xFF;
	}

	public int getRed() {
		return (getValue() >> 16) & 0xFF;
	}

	public int getGreen() {
		return (getValue() >> 8) & 0xFF;
	}

	public int getBlue() {
		return getValue() & 0xFF;
	}

	public int[] getRgba() {
		return new int[] {getRed(), getGreen(), getBlue(), getAlpha()};
	}

	public void setRgb(int red, int green, int blue) {
		setValue((getAlpha() << 24) | (clamp255(red) << 16) | (clamp255(green) << 8) | clamp255(blue));
	}

	public void setAlpha(int alpha) {
		if (allowAlpha) {
			setValue((clamp255(alpha) << 24) | (getValue() & 0x00FFFFFF));
		}
	}

	/** Colour with a custom opacity multiplier applied (0..1). */
	public int withOpacity(float opacity) {
		int alpha = Math.round(getAlpha() * Math.max(0.0F, Math.min(1.0F, opacity)));
		return (alpha << 24) | (getValue() & 0x00FFFFFF);
	}

	private static int clamp255(int value) {
		return Math.max(0, Math.min(255, value));
	}

	@Override
	public String displayValue() {
		if (allowAlpha) {
			return String.format("#%08X", getValue());
		}
		return String.format("#%06X", getValue() & 0xFFFFFF);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(String.format("%08X", getValue()));
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element == null || !element.isJsonPrimitive()) {
			return;
		}
		try {
			String raw = element.getAsString().replace("#", "");
			setValue((int) Long.parseLong(raw, 16));
		} catch (NumberFormatException ignored) {
			// keep the previous value when the config is malformed
		}
	}
}
