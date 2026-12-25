package com.lumin.modules.visuals;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.ColorSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.config.settings.EnumSetting;
import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;
import com.lumin.utils.TargetUtil;

/**
 * Replaces nothing and hides nothing: it draws a Lumin crosshair on top of the
 * vanilla one, with dynamic target feedback.
 */
public class CustomCrosshair extends HudModule {
	public enum Style {
		CROSS,
		DOT,
		CIRCLE,
		RING
	}

	private final EnumSetting<Style> style = add(new EnumSetting<>("Style", "Crosshair shape", Style.CROSS));
	private final DoubleSetting size = add(new DoubleSetting("Size", "Crosshair size in pixels", 6.0D, 2.0D, 16.0D, 1.0D, "px"));
	private final DoubleSetting gap = add(new DoubleSetting("Gap", "Centre gap", 2.0D, 0.0D, 8.0D, 1.0D, "px"));
	private final DoubleSetting thickness = add(new DoubleSetting("Thickness", "Line thickness", 1.0D, 1.0D, 3.0D, 1.0D, "px"));
	private final ColorSetting color = add(new ColorSetting("Colour", "Crosshair colour", Theme.TEXT, true));
	private final BooleanSetting targetTint = add(new BooleanSetting("Target Tint", "Tint the crosshair when aiming at an entity", true));

	public CustomCrosshair() {
		super("Crosshair", "Custom crosshair with target feedback", Category.VISUALS);
		setAnchor(0.5F, 0.5F);
		setEditorVisible(false);
		setEnabled(true, true);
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
		if (mc.options.hideGui || mc.gui == null) {
			return;
		}
		// Vanilla hides the crosshair in third person / when a screen is open.
		if (mc.player == null || mc.gui.screen() != null) {
			return;
		}

		float centerX = graphics.guiWidth() / 2.0F;
		float centerY = graphics.guiHeight() / 2.0F;
		int drawColor = color.getValue();
		if (targetTint.getValue()) {
			var target = TargetUtil.findTarget(6.0D, 4.0D, false, false);
			if (target != null) {
				drawColor = Theme.DANGER;
			}
		}

		float radius = size.getValue().floatValue();
		float gapValue = gap.getValue().floatValue();
		float lineWidth = thickness.getValue().floatValue();

		switch (style.getValue()) {
			case DOT -> Render2D.rect(graphics, centerX - lineWidth, centerY - lineWidth, lineWidth * 2.0F, lineWidth * 2.0F, drawColor);
			case CIRCLE -> {
				int segments = 40;
				for (int i = 0; i < segments; i++) {
					double angle = Math.PI * 2.0D * i / segments;
					float px = (float) (centerX + Math.cos(angle) * radius);
					float py = (float) (centerY + Math.sin(angle) * radius);
					Render2D.rect(graphics, px - 0.5F, py - 0.5F, 1.2F, 1.2F, drawColor);
				}
			}
			case RING -> {
				Render2D.circle(graphics, centerX, centerY, radius, Render2D.scaleAlpha(drawColor, 0.35F));
				Render2D.circle(graphics, centerX, centerY, radius - lineWidth, 0x00000000);
			}
			case CROSS -> {
				Render2D.rect(graphics, centerX - lineWidth / 2.0F, centerY - gapValue - radius, lineWidth, radius, drawColor);
				Render2D.rect(graphics, centerX - lineWidth / 2.0F, centerY + gapValue, lineWidth, radius, drawColor);
				Render2D.rect(graphics, centerX - gapValue - radius, centerY - lineWidth / 2.0F, radius, lineWidth, drawColor);
				Render2D.rect(graphics, centerX + gapValue, centerY - lineWidth / 2.0F, radius, lineWidth, drawColor);
			}
		}
	}
}
