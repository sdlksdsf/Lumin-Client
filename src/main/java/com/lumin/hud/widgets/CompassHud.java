package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.gui.UiKit;
import com.lumin.render.Render2D;

/**
 * Horizontal compass strip with a heading readout.
 */
public class CompassHud extends HudModule {
	private static final String[] CARDINALS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

	public CompassHud() {
		super("Compass", "Heading strip showing the cardinal direction", Category.HUD);
		setAnchor(0.42F, 0.012F);
	}

	private float yaw() {
		return mc.player == null ? 0.0F : ((mc.player.getYRot() % 360.0F) + 360.0F) % 360.0F;
	}

	@Override
	public float width() {
		return 132.0F;
	}

	@Override
	public float height() {
		return 16.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		UiKit.hudPanel(graphics, x, y, width(), height(), Theme.CYAN);
		float yaw = yaw();
		float center = x + width() / 2.0F;
		Render2D.rect(graphics, center - 0.5F, y + 1.0F, 1.0F, 6.0F, Theme.ACCENT);

		for (int i = 0; i < CARDINALS.length; i++) {
			float target = i * 45.0F;
			float difference = ((target - yaw + 540.0F) % 360.0F) - 180.0F;
			if (Math.abs(difference) > 62.0F) {
				continue;
			}
			float px = center + (difference / 62.0F) * (width() / 2.0F - 8.0F);
			float alpha = 1.0F - Math.abs(difference) / 62.0F;
			Render2D.textCentered(graphics, mc.font, CARDINALS[i], px, y + 3.5F,
					Render2D.scaleAlpha(i % 2 == 0 ? Theme.TEXT : Theme.TEXT_MUTED, alpha), true);
		}
		Render2D.textCentered(graphics, mc.font, Math.round(yaw) + "\u00B0", center, y + 10.5F, Theme.ACCENT_SOFT, false);
	}
}
