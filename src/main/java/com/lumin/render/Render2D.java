package com.lumin.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Allocation-free 2D drawing helpers.
 *
 * <p>Everything ultimately goes through {@code GuiGraphicsExtractor#fill}, which
 * means Lumin's HUD and ESP layers compose correctly with vanilla HUD layers and
 * never touch the (very version specific) world render pipeline.</p>
 */
public final class Render2D {
	private Render2D() {
	}

	public static void rect(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int color) {
		if (width <= 0.0F || height <= 0.0F || ((color >>> 24) & 0xFF) == 0) {
			return;
		}
		int x1 = Math.round(x);
		int y1 = Math.round(y);
		int x2 = Math.round(x + width);
		int y2 = Math.round(y + height);
		graphics.fill(x1, y1, x2, y2, color);
	}

	public static void rect(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int color, float alpha) {
		rect(graphics, x, y, width, height, scaleAlpha(color, alpha));
	}

	public static void outline(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int color, float thickness) {
		rect(graphics, x, y, width, thickness, color);
		rect(graphics, x, y + height - thickness, width, thickness, color);
		rect(graphics, x, y + thickness, thickness, height - thickness * 2.0F, color);
		rect(graphics, x + width - thickness, y + thickness, thickness, height - thickness * 2.0F, color);
	}

	public static void gradientV(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int top, int bottom) {
		if (width <= 0.0F || height <= 0.0F) {
			return;
		}
		int steps = Math.max(1, Math.round(height));
		for (int i = 0; i < steps; i++) {
			float t = steps == 1 ? 0.0F : i / (float) (steps - 1);
			int color = com.lumin.core.Theme.mix(top, bottom, t);
			graphics.fill(Math.round(x), Math.round(y) + i, Math.round(x + width), Math.round(y) + i + 1, color);
		}
	}

	public static void gradientH(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int left, int right) {
		if (width <= 0.0F || height <= 0.0F) {
			return;
		}
		int steps = Math.max(1, Math.round(width));
		for (int i = 0; i < steps; i++) {
			float t = steps == 1 ? 0.0F : i / (float) (steps - 1);
			int color = com.lumin.core.Theme.mix(left, right, t);
			graphics.fill(Math.round(x) + i, Math.round(y), Math.round(x) + i + 1, Math.round(y + height), color);
		}
	}

	/** Rounded rectangle built from a body plus four corner wedges. */
	public static void roundedRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float radius, int color) {
		float r = Math.min(radius, Math.min(width, height) / 2.0F);
		if (r <= 0.5F) {
			rect(graphics, x, y, width, height, color);
			return;
		}
		rect(graphics, x + r, y, width - r * 2.0F, height, color);
		rect(graphics, x, y + r, r, height - r * 2.0F, color);
		rect(graphics, x + width - r, y + r, r, height - r * 2.0F, color);
		for (int i = 0; i < Math.round(r); i++) {
			float dy = r - i - 0.5F;
			float inset = r - (float) Math.sqrt(Math.max(0.0F, r * r - dy * dy));
			graphics.fill(Math.round(x + inset), Math.round(y + i), Math.round(x + width - inset), Math.round(y + i + 1), color);
		}
	}

	public static void roundedOutline(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float radius, int color, float thickness) {
		roundedRect(graphics, x, y, width, height, radius, color);
		// Punch the interior out by overdrawing is not possible with additive fills,
		// so outlines are drawn as four straight edges plus corner accents.
		rect(graphics, x + radius, y, width - radius * 2.0F, thickness, color);
		rect(graphics, x + radius, y + height - thickness, width - radius * 2.0F, thickness, color);
		rect(graphics, x, y + radius, thickness, height - radius * 2.0F, color);
		rect(graphics, x + width - thickness, y + radius, thickness, height - radius * 2.0F, color);
	}

	public static void line(GuiGraphicsExtractor graphics, float x1, float y1, float x2, float y2, int color, float thickness) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		float thicknessValue = Math.max(1.0F, thickness);
		if (Math.abs(dx) >= Math.abs(dy)) {
			int steps = Math.max(1, Math.round(Math.abs(dx)));
			for (int i = 0; i <= steps; i++) {
				float t = i / (float) steps;
				float px = x1 + dx * t;
				float py = y1 + dy * t;
				rect(graphics, px, py - thicknessValue / 2.0F, 1.0F, thicknessValue, color);
			}
		} else {
			int steps = Math.max(1, Math.round(Math.abs(dy)));
			for (int i = 0; i <= steps; i++) {
				float t = i / (float) steps;
				float px = x1 + dx * t;
				float py = y1 + dy * t;
				rect(graphics, px - thicknessValue / 2.0F, py, thicknessValue, 1.0F, color);
			}
		}
	}

	public static void circle(GuiGraphicsExtractor graphics, float centerX, float centerY, float radius, int color) {
		int r = Math.round(radius);
		for (int dy = -r; dy <= r; dy++) {
			float span = (float) Math.sqrt(Math.max(0.0F, radius * radius - dy * dy));
			graphics.fill(Math.round(centerX - span), Math.round(centerY + dy), Math.round(centerX + span), Math.round(centerY + dy + 1), color);
		}
	}

	public static void text(GuiGraphicsExtractor graphics, Font font, String text, float x, float y, int color, boolean shadow) {
		graphics.text(font, text, Math.round(x), Math.round(y), color, shadow);
	}

	public static void text(GuiGraphicsExtractor graphics, Font font, String text, float x, float y, int color) {
		text(graphics, font, text, x, y, color, true);
	}

	public static void textCentered(GuiGraphicsExtractor graphics, Font font, String text, float centerX, float y, int color, boolean shadow) {
		text(graphics, font, text, centerX - font.width(text) / 2.0F, y, color, shadow);
	}

	public static void textRight(GuiGraphicsExtractor graphics, Font font, String text, float right, float y, int color, boolean shadow) {
		text(graphics, font, text, right - font.width(text), y, color, shadow);
	}


	/** Draws text with a horizontal colour gradient, one glyph at a time. */
	public static void gradientText(GuiGraphicsExtractor graphics, Font font, String text, float x, float y,
			int from, int to, boolean shadow) {
		float total = Math.max(1, font.width(text));
		float cursor = x;
		for (int i = 0; i < text.length(); i++) {
			String glyph = String.valueOf(text.charAt(i));
			float t = (cursor - x) / total;
			graphics.text(font, glyph, Math.round(cursor), Math.round(y), com.lumin.core.Theme.mix(from, to, t), shadow);
			cursor += font.width(glyph);
		}
	}

	public static int scaleAlpha(int color, float alpha) {
		int a = Math.round(((color >>> 24) & 0xFF) * Math.max(0.0F, Math.min(1.0F, alpha)));
		return (a << 24) | (color & 0x00FFFFFF);
	}

	/** Dims the whole screen behind modal client UI. */
	public static void dim(GuiGraphicsExtractor graphics, int width, int height, float strength) {
		graphics.fill(0, 0, width, height, scaleAlpha(com.lumin.core.Theme.BACKGROUND_DIM, strength));
	}

	/** Shared vertical scrollbar look for panes. */
	public static void scrollbar(GuiGraphicsExtractor graphics, float x, float y, float height, float thumbOffset, float thumbHeight, int trackColor, int thumbColor) {
		roundedRect(graphics, x, y, 2.0F, height, 1.0F, trackColor);
		roundedRect(graphics, x - 1.0F, y + thumbOffset, 4.0F, thumbHeight, 2.0F, thumbColor);
	}
}
