package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.LuminClient;
import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.gui.UiKit;
import com.lumin.render.Render2D;

/**
 * Lumin wordmark with a live FPS readout.
 */
public class WatermarkHud extends HudModule {
	public WatermarkHud() {
		super("Watermark", "Lumin wordmark and build information", Category.HUD);
		setAnchor(0.008F, 0.008F);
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
		UiKit.hudPanel(graphics, x, y, width(), height(), Theme.ACCENT);
		Render2D.gradientText(graphics, mc.font, "LUMIN", x + 6.0F, y + 4.0F, Theme.ACCENT, Theme.CYAN, true);
		Render2D.textRight(graphics, mc.font, LuminClient.VERSION, x + width() - 5.0F, y + 4.0F, Theme.TEXT_MUTED, false);
	}
}
