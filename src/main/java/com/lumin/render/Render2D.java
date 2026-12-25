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
	/** Gradient band count; gradients are visual polish, not a per-pixel job. */
	private static final int MAX_GRADIENT_BANDS = 16;
	/** Rounded corners and circles are banded, never per-pixel. */
	private static final int MAX_CORNER_ROWS = 12;
	private static final int MAX_CIRCLE_BANDS = 24;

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
		int steps = Math.max(1, Math.min(MAX_GRADIENT_BANDS, Math.round(height)));
		float bandHeight = height / steps;
		for (int i = 0; i < steps; i++) {
			float t = steps == 1 ? 0.0F : i / (float) (steps - 1);
			int color = com.lumin.core.Theme.mix(top, bottom, t);
			float bandY = y + bandHeight * i;
			graphics.fill(Math.round(x), Math.round(bandY), Math.round(x + width),
					Math.round(bandY + bandHeight + 0.5F), color);
		}
	}

	public static void gradientH(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int left, int right) {
		if (width <= 0.0F || height <= 0.0F) {
			return;
		}
		int steps = Math.max(1, Math.min(MAX_GRADIENT_BANDS, Math.round(width)));
		float bandWidth = width / steps;
		for (int i = 0; i < steps; i++) {
			float t = steps == 1 ? 0.0F : i / (float) (steps - 1);
			int color = com.lumin.core.Theme.mix(left, right, t);
			float bandX = x + bandWidth * i;
			graphics.fill(Math.round(bandX), Math.round(y), Math.round(bandX + bandWidth + 0.5F),
					Math.round(y + height), color);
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
		int rows = Math.min(MAX_CORNER_ROWS, Math.max(1, Math.round(r)));
		float rowHeight = r / rows;
		for (int i = 0; i < rows; i++) {
			float dy = r - rowHeight * (i + 0.5F);
			float inset = r - (float) Math.sqrt(Math.max(0.0F, r * r - dy * dy));
			float top = y + rowHeight * i;
			float bottom = y + height - rowHeight * (i + 1);
			graphics.fill(Math.round(x + inset), Math.round(top), Math.round(x + width - inset), Math.round(top + rowHeight + 0.5F), color);
			graphics.fill(Math.round(x + inset), Math.round(bottom), Math.round(x + width - inset), Math.round(bottom + rowHeight + 0.5F), color);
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
		float length = (float) Math.hypot(dx, dy);
		float half = Math.max(0.5F, thickness / 2.0F);
		if (length < 0.5F) {
			rect(graphics, x1 - half, y1 - half, half * 2.0F, half * 2.0F, color);
			return;
		}
		float angle = (float) Math.atan2(dy, dx);
		float startX = Math.round(x1);
		float startY = Math.round(y1);
		// One rotated quad per line: keeps ESP cheap even with long tracers.
		graphics.pose().pushMatrix();
		graphics.pose().rotateAbout(angle, startX, startY);
		graphics.fill(Math.round(startX), Math.round(startY - half),
				Math.round(startX + length), Math.round(startY + half), color);
		graphics.pose().popMatrix();
	}

	public static void circle(GuiGraphicsExtractor graphics, float centerX, float centerY, float radius, int color) {
		int bands = Math.max(1, Math.min(MAX_CIRCLE_BANDS, Math.round(radius)));
		float band = (radius * 2.0F) / bands;
		for (int i = 0; i < bands; i++) {
			float dy = -radius + band * (i + 0.5F);
			float span = (float) Math.sqrt(Math.max(0.0F, radius * radius - dy * dy));
			float bandY = centerY + dy - band / 2.0F;
			graphics.fill(Math.round(centerX - span), Math.round(bandY),
					Math.round(centerX + span), Math.round(bandY + band + 0.5F), color);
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

	// ------------------------------------------------------------------
	// Panel primitives shared by every screen and HUD widget
	// ------------------------------------------------------------------

	/** Stacked soft shadows: the depth that makes glass look like glass. */
	public static void shadow(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float radius, float strength) {
		int layers = 4;
		for (int i = layers; i >= 1; i--) {
			float spread = i * 2.5F;
			int alpha = Math.round(0x24 * strength / i);
			roundedRect(graphics, x - spread, y - spread + 2.0F, width + spread * 2.0F, height + spread * 2.0F,
					radius + spread, alpha << 24);
		}
	}

	/** Glass surface: vertical gradient body, hairline top highlight, soft border. */
	public static void glass(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float radius,
			int top, int bottom, int outline) {
		roundedRect(graphics, x, y, width, height, radius, top);
		if (top != bottom) {
			float inner = Math.max(1.0F, height - radius);
			gradientV(graphics, x + 1.0F, y + radius * 0.5F, width - 2.0F, inner, top, bottom);
		}
		hairline(graphics, x, y, width, radius, 0x22FFFFFF);
		roundedOutline(graphics, x, y, width, height, radius, outline, 1.0F);
	}

	/** Single-pixel inner highlight along the top edge, stopping short of the corners. */
	public static void hairline(GuiGraphicsExtractor graphics, float x, float y, float width, float radius, int color) {
		roundedRect(graphics, x + radius, y + 0.5F, width - radius * 2.0F, 1.0F, 0.5F, color);
	}

	/** Vertical fade used to fade scrolled content into the panel edge. */
	public static void fadeV(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int from, int to) {
		int bands = Math.max(2, Math.min(MAX_GRADIENT_BANDS, Math.round(height)));
		float band = height / bands;
		for (int i = 0; i < bands; i++) {
			float t = bands == 1 ? 0.0F : i / (float) (bands - 1);
			graphics.fill(Math.round(x), Math.round(y + band * i), Math.round(x + width),
					Math.round(y + band * (i + 1) + 0.5F), com.lumin.core.Theme.mix(from, to, t));
		}
	}

	/** Accent glow bar: bright core with a translucent halo. */
	public static void glowBar(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int color) {
		roundedRect(graphics, x - 1.5F, y - 1.5F, width + 3.0F, height + 3.0F, height / 2.0F + 1.5F, scaleAlpha(color, 0.25F));
		roundedRect(graphics, x, y, width, height, height / 2.0F, color);
	}

}
