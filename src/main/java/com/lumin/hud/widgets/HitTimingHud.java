package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;

/**
 * Attack cooldown (hit timing) indicator drawn around the crosshair.
 */
public class HitTimingHud extends HudModule {
	public HitTimingHud() {
		super("Hit Timing", "Attack cooldown indicator around the crosshair", Category.COMBAT);
		setAnchor(0.5F, 0.5F);
		setEditorVisible(false);
		setEnabled(true, true);
	}

	private float cooldown() {
		if (mc.player == null) {
			return 1.0F;
		}
		try {
			return Math.max(0.0F, Math.min(1.0F, mc.player.getAttackStrengthScale(0.5F)));
		} catch (Throwable throwable) {
			return 1.0F;
		}
	}

	@Override
	public float width() {
		return 0.0F;
	}

	@Override
	public float height() {
		return 0.0F;
	}

	@Override
	public float getAnchorX() {
		return 0.5F;
	}

	@Override
	public float getAnchorY() {
		return 0.5F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		float centerX = width / 2.0F;
		float centerY = height / 2.0F;
		float cooldown = cooldown();
		int color = cooldown >= 0.98F ? Theme.SUCCESS : Theme.mix(Theme.WARNING, Theme.SUCCESS, cooldown);

		float radius = 9.0F;
		int segments = 24;
		int filled = Math.round(segments * cooldown);
		for (int i = 0; i < segments; i++) {
			double angle = -Math.PI / 2.0D + (Math.PI * 2.0D) * (i / (double) segments);
			float px = (float) (centerX + Math.cos(angle) * radius);
			float py = (float) (centerY + Math.sin(angle) * radius);
			Render2D.rect(graphics, px - 0.8F, py - 0.8F, 1.6F, 1.6F, i < filled ? color : 0x30FFFFFF);
		}
		if (cooldown >= 0.98F) {
			Render2D.textCentered(graphics, mc.font, "READY", centerX, centerY + 12.0F, Theme.SUCCESS, true);
		}
	}
}
