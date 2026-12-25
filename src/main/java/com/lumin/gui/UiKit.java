package com.lumin.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.core.Theme;
import com.lumin.render.Render2D;

/**
 * The component kit every Lumin screen is built from.
 *
 * <p>One place for panel depth, toggle/slider geometry, chips, tooltips and
 * text metrics, so the click GUI, the HUD editor and the HUD widgets themselves
 * share a single visual language.</p>
 */
public final class UiKit {
	public static final float ROW_HEIGHT = 21.0F;
	public static final float RADIUS = 7.0F;

	private UiKit() {
	}

	// ------------------------------------------------------------------
	// Surfaces
	// ------------------------------------------------------------------

	/** Floating glass window with stacked shadow and accent top edge. */
	public static void window(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float radius) {
		Render2D.shadow(graphics, x, y, width, height, radius, 1.0F);
		Render2D.glass(graphics, x, y, width, height, radius, Theme.PANEL_GLASS, Theme.PANEL_DEEP, Theme.OUTLINE_SOFT);
		Render2D.gradientH(graphics, x + radius, y + 0.5F, width - radius * 2.0F, 1.0F,
				Theme.withAlpha(Theme.ACCENT, 0.0F), Theme.withAlpha(Theme.CYAN, 0.55F));
	}

	/** Inset section card. */
	public static void card(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float radius, int fill) {
		Render2D.roundedRect(graphics, x, y, width, height, radius, fill);
		Render2D.roundedOutline(graphics, x, y, width, height, radius, Theme.OUTLINE_SOFT, 1.0F);
	}

	public static void divider(GuiGraphicsExtractor graphics, float x, float y, float width) {
		Render2D.rect(graphics, x, y, width, 1.0F, Theme.DIVIDER);
	}

	/** Soft top/bottom fade so scrolled rows dissolve into the panel. */
	public static void scrollFade(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int baseColor) {
		Render2D.fadeV(graphics, x, y, width, 8.0F, Theme.withAlpha(baseColor, 0.95F), 0x00FFFFFF);
		Render2D.fadeV(graphics, x, y + height - 8.0F, width, 8.0F, 0x00FFFFFF, Theme.withAlpha(baseColor, 0.95F));
	}

	/** Standard HUD widget surface: glass card, glowing accent edge, hairline. */
	public static void hudPanel(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int accent) {
		Render2D.roundedRect(graphics, x, y, width, height, 5.0F, Theme.PANEL);
		Render2D.roundedOutline(graphics, x, y, width, height, 5.0F, Theme.withAlpha(accent, 0.28F), 1.0F);
		Render2D.glowBar(graphics, x + 1.5F, y + 3.0F, 2.0F, Math.max(4.0F, height - 6.0F), accent);
	}

	// ------------------------------------------------------------------
	// Controls
	// ------------------------------------------------------------------

	/** Pill toggle; {@code t} is 0..1 so callers can animate the knob. */
	public static void toggle(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float t, int accent) {
		float clamped = Math.max(0.0F, Math.min(1.0F, t));
		int track = Theme.mix(0xFF2A2740, accent, clamped);
		Render2D.roundedRect(graphics, x, y, width, height, height / 2.0F, track);
		if (clamped > 0.05F) {
			Render2D.roundedRect(graphics, x, y, width, height, height / 2.0F, Theme.withAlpha(accent, 0.35F * clamped));
		}
		Render2D.roundedOutline(graphics, x, y, width, height, height / 2.0F,
				Theme.mix(Theme.OUTLINE_SOFT, Theme.withAlpha(accent, 0.8F), clamped), 1.0F);
		float knobRadius = height / 2.0F - 1.5F;
		float knobX = x + knobRadius + 1.5F + (width - (knobRadius + 1.5F) * 2.0F) * clamped;
		Render2D.circle(graphics, knobX, y + height / 2.0F, knobRadius + 0.8F, 0x33000000);
		Render2D.circle(graphics, knobX, y + height / 2.0F, knobRadius, clamped > 0.5F ? 0xFFFFFFFF : 0xFFCFC8E4);
	}

	/** Track + fill + knob slider. */
	public static void slider(GuiGraphicsExtractor graphics, float x, float y, float width, float fraction, int accent, boolean active) {
		float clamped = (float) Math.max(0.0D, Math.min(1.0D, fraction));
		float height = active ? 4.0F : 3.0F;
		Render2D.roundedRect(graphics, x, y - height / 2.0F, width, height, height / 2.0F, 0x66FFFFFF);
		if (clamped > 0.0F) {
			Render2D.roundedRect(graphics, x, y - height / 2.0F, width * clamped, height, height / 2.0F, accent);
			Render2D.glowBar(graphics, x + width * clamped - 1.0F, y - height / 2.0F, 2.0F, height, 0xFFFFFFFF);
		}
		float knob = active ? 4.2F : 3.4F;
		Render2D.circle(graphics, x + width * clamped, y, knob + 1.0F, Theme.withAlpha(accent, 0.35F));
		Render2D.circle(graphics, x + width * clamped, y, knob, 0xFFFFFFFF);
	}

	public static void button(GuiGraphicsExtractor graphics, Font font, float x, float y, float width, float height,
			String label, boolean hovered, int accent) {
		int fill = hovered ? Theme.withAlpha(accent, 0.30F) : Theme.ROW;
		Render2D.roundedRect(graphics, x, y, width, height, height / 2.0F, fill);
		Render2D.roundedOutline(graphics, x, y, width, height, height / 2.0F,
				hovered ? Theme.withAlpha(accent, 0.9F) : Theme.OUTLINE_SOFT, 1.0F);
		Render2D.textCentered(graphics, font, label, x + width / 2.0F, y + (height - 8.0F) / 2.0F,
				hovered ? Theme.TEXT : Theme.TEXT_DIM, true);
	}

	/** Small rounded tag, e.g. keybind or module info. */
	public static void chip(GuiGraphicsExtractor graphics, Font font, float x, float y, String label, int color) {
		float width = font.width(label) + 7.0F;
		Render2D.roundedRect(graphics, x, y, width, 10.0F, 3.0F, Theme.withAlpha(color, 0.20F));
		Render2D.roundedOutline(graphics, x, y, width, 10.0F, 3.0F, Theme.withAlpha(color, 0.55F), 1.0F);
		Render2D.text(graphics, font, label, x + 3.5F, y + 1.5F, color, false);
	}

	public static float chipWidth(Font font, String label) {
		return font.width(label) + 7.0F;
	}

	/** Search field with a procedural magnifier. */
	public static void searchField(GuiGraphicsExtractor graphics, Font font, float x, float y, float width, float height,
			String text, boolean focused, boolean empty) {
		Render2D.roundedRect(graphics, x, y, width, height, height / 2.0F, focused ? 0x33FFFFFF : Theme.ROW);
		Render2D.roundedOutline(graphics, x, y, width, height, height / 2.0F,
				focused ? Theme.withAlpha(Theme.CYAN, 0.85F) : Theme.OUTLINE_SOFT, 1.0F);

		float glyphX = x + 7.0F;
		float glyphY = y + height / 2.0F - 2.0F;
		Render2D.circle(graphics, glyphX + 2.4F, glyphY + 2.4F, 2.3F, focused ? Theme.CYAN : Theme.TEXT_MUTED);
		Render2D.circle(graphics, glyphX + 2.4F, glyphY + 2.4F, 1.1F, Theme.PANEL_DEEP);
		Render2D.line(graphics, glyphX + 4.2F, glyphY + 4.2F, glyphX + 6.4F, glyphY + 6.4F,
				focused ? Theme.CYAN : Theme.TEXT_MUTED, 1.2F);

		String shown = text.isEmpty() ? "Search modules" : text;
		int color = text.isEmpty() ? Theme.TEXT_MUTED : Theme.TEXT;
		float textX = x + 18.0F;
		Render2D.text(graphics, font, ellipsize(font, shown, width - 26.0F), textX, y + (height - 8.0F) / 2.0F, color, false);
		if (focused && !text.isEmpty()) {
			float caretX = Math.min(x + width - 7.0F, textX + font.width(text) + 1.0F);
			Render2D.rect(graphics, caretX, y + height / 2.0F - 4.0F, 1.0F, 8.0F, Theme.CYAN);
		}
	}

	// ------------------------------------------------------------------
	// Tooltip
	// ------------------------------------------------------------------

	/** Wrapped tooltip card clamped inside the screen. */
	public static void tooltip(GuiGraphicsExtractor graphics, Font font, String title, String body,
			float mouseX, float mouseY, int screenWidth, int screenHeight) {
		int wrapWidth = 168;
		List<String> lines = wrap(font, body, wrapWidth);
		int contentWidth = Math.max(font.width(title), measure(font, lines));
		float width = contentWidth + 14.0F;
		float height = 12.0F + lines.size() * 10.0F + (lines.isEmpty() ? 0.0F : 2.0F);

		float x = mouseX + 12.0F;
		float y = mouseY + 10.0F;
		if (x + width > screenWidth - 6.0F) {
			x = mouseX - width - 10.0F;
		}
		if (y + height > screenHeight - 6.0F) {
			y = screenHeight - height - 6.0F;
		}

		Render2D.shadow(graphics, x, y, width, height, 5.0F, 0.8F);
		Render2D.roundedRect(graphics, x, y, width, height, 5.0F, 0xF00B0912);
		Render2D.roundedOutline(graphics, x, y, width, height, 5.0F, Theme.OUTLINE, 1.0F);
		Render2D.rect(graphics, x, y + 3.0F, 2.0F, height - 6.0F, Theme.ACCENT);
		Render2D.text(graphics, font, title, x + 7.0F, y + 4.0F, Theme.TEXT, true);
		float lineY = y + 14.0F;
		for (String line : lines) {
			Render2D.text(graphics, font, line, x + 7.0F, lineY, Theme.TEXT_DIM, false);
			lineY += 10.0F;
		}
	}

	// ------------------------------------------------------------------
	// Text helpers
	// ------------------------------------------------------------------

	public static String ellipsize(Font font, String text, float maxWidth) {
		if (text == null || text.isEmpty() || font.width(text) <= maxWidth) {
			return text == null ? "" : text;
		}
		String ellipsis = "\u2026";
		int end = text.length();
		while (end > 0 && font.width(text.substring(0, end)) + font.width(ellipsis) > maxWidth) {
			end--;
		}
		return text.substring(0, end) + ellipsis;
	}

	/** Word wrap sized for menu use (a few small lists per frame is fine here). */
	public static List<String> wrap(Font font, String text, int maxWidth) {
		List<String> lines = new ArrayList<>();
		if (text == null || text.isEmpty()) {
			return lines;
		}
		StringBuilder current = new StringBuilder();
		for (String word : text.split(" ")) {
			String candidate = current.isEmpty() ? word : current + " " + word;
			if (font.width(candidate) > maxWidth && !current.isEmpty()) {
				lines.add(current.toString());
				current = new StringBuilder(word);
			} else {
				current = new StringBuilder(candidate);
			}
		}
		if (!current.isEmpty()) {
			lines.add(current.toString());
		}
		return lines;
	}

	private static int measure(Font font, List<String> lines) {
		int width = 0;
		for (String line : lines) {
			width = Math.max(width, font.width(line));
		}
		return width;
	}

	public static float easeOut(float t) {
		float clamped = Math.max(0.0F, Math.min(1.0F, t));
		return 1.0F - (1.0F - clamped) * (1.0F - clamped);
	}

	public static boolean inside(double mouseX, double mouseY, float x, float y, float width, float height) {
		return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
	}
}
