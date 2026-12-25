package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.LuminClient;
import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;

/**
 * Lumin wordmark with a live FPS readout.
 */
public class WatermarkHud extends HudModule {
	public WatermarkHud() {
		super("Watermark", "Lumin wordmark and build information", Category.HUD);
		setAnchor(0.008F, 0.008F);
		setEnabled(true, true);
	}

	@Override
	public float width() {
		return 74.0F;
	}

	@Override
	public float height() {
		return 16.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		Render2D.roundedRect(graphics, x, y, width(), height(), 4.0F, Theme.PANEL);
		Render2D.roundedRect(graphics, x, y, 2.0F, height(), 1.0F, Theme.ACCENT);
		Render2D.gradientText(graphics, mc.font, "LUMIN", x + 6.0F, y + 4.0F, Theme.ACCENT, Theme.CYAN, true);
		Render2D.textRight(graphics, mc.font, LuminClient.VERSION, x + width() - 5.0F, y + 4.0F, Theme.TEXT_MUTED, false);
	}
}
