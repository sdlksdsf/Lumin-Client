package com.lumin.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.core.Category;
import com.lumin.render.Render2D;

/**
 * Procedural category glyphs.
 *
 * <p>Drawn from a handful of fills instead of a texture atlas: nothing to ship,
 * nothing to bind, and they inherit the accent colour of whatever is active.</p>
 */
public final class Glyphs {
	private Glyphs() {
	}

	public static void draw(GuiGraphicsExtractor graphics, Category category, float x, float y, float size, int color) {
		switch (category) {
			case COMBAT -> crosshair(graphics, x, y, size, color);
			case VISUALS -> lens(graphics, x, y, size, color);
			case ESP -> corners(graphics, x, y, size, color);
			case HUD -> bars(graphics, x, y, size, color);
			case MACROS -> bolt(graphics, x, y, size, color);
			default -> dots(graphics, x, y, size, color);
		}
	}

	private static void crosshair(GuiGraphicsExtractor graphics, float x, float y, float size, int color) {
		float mid = size / 2.0F;
		float thick = Math.max(1.0F, size / 8.0F);
		Render2D.rect(graphics, x + mid - thick / 2.0F, y, thick, size * 0.28F, color);
		Render2D.rect(graphics, x + mid - thick / 2.0F, y + size * 0.72F, thick, size * 0.28F, color);
		Render2D.rect(graphics, x, y + mid - thick / 2.0F, size * 0.28F, thick, color);
		Render2D.rect(graphics, x + size * 0.72F, y + mid - thick / 2.0F, size * 0.28F, thick, color);
		Render2D.circle(graphics, x + mid, y + mid, Math.max(1.2F, size * 0.11F), color);
	}

	private static void lens(GuiGraphicsExtractor graphics, float x, float y, float size, int color) {
		float mid = size / 2.0F;
		Render2D.circle(graphics, x + mid - size * 0.16F, y + mid, size * 0.3F, color);
		Render2D.circle(graphics, x + mid + size * 0.16F, y + mid, size * 0.3F, color);
	}

	/** ESP mark: corner brackets around a core. */
	private static void corners(GuiGraphicsExtractor graphics, float x, float y, float size, int color) {
		float arm = size * 0.34F;
		float thick = Math.max(1.0F, size / 8.0F);
		Render2D.rect(graphics, x, y, arm, thick, color);
		Render2D.rect(graphics, x, y, thick, arm, color);
		Render2D.rect(graphics, x + size - arm, y, arm, thick, color);
		Render2D.rect(graphics, x + size - thick, y, thick, arm, color);
		Render2D.rect(graphics, x, y + size - thick, arm, thick, color);
		Render2D.rect(graphics, x, y + size - arm, thick, arm, color);
		Render2D.rect(graphics, x + size - arm, y + size - thick, arm, thick, color);
		Render2D.rect(graphics, x + size - thick, y + size - arm, thick, arm, color);
		Render2D.circle(graphics, x + size / 2.0F, y + size / 2.0F, Math.max(1.0F, size * 0.1F), color);
	}

	private static void bars(GuiGraphicsExtractor graphics, float x, float y, float size, int color) {
		float thick = Math.max(1.2F, size / 6.0F);
		Render2D.rect(graphics, x, y + size * 0.12F, size, thick, color);
		Render2D.rect(graphics, x, y + size * 0.44F, size * 0.68F, thick, color);
		Render2D.rect(graphics, x, y + size * 0.76F, size * 0.86F, thick, color);
	}

	private static void bolt(GuiGraphicsExtractor graphics, float x, float y, float size, int color) {
		Render2D.line(graphics, x + size * 0.62F, y + size * 0.06F, x + size * 0.24F, y + size * 0.54F, color, Math.max(1.4F, size / 5.0F));
		Render2D.line(graphics, x + size * 0.28F, y + size * 0.48F, x + size * 0.66F, y + size * 0.46F, color, Math.max(1.4F, size / 5.0F));
		Render2D.line(graphics, x + size * 0.62F, y + size * 0.06F, x + size * 0.46F, y + size * 0.94F, color, Math.max(1.4F, size / 5.0F));
	}

	private static void dots(GuiGraphicsExtractor graphics, float x, float y, float size, int color) {
		float radius = Math.max(1.0F, size * 0.11F);
		float step = size * 0.34F;
		for (int row = 0; row < 2; row++) {
			for (int column = 0; column < 2; column++) {
				Render2D.circle(graphics, x + size * 0.18F + column * step + step * 0.4F,
						y + size * 0.18F + row * step + step * 0.4F, radius, color);
			}
		}
	}
}
