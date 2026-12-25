package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.LivingEntity;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;
import com.lumin.utils.EntityUtil;
import com.lumin.utils.TargetUtil;

/**
 * Information panel for the entity currently in your crosshair.
 */
public class TargetHud extends HudModule {
	public TargetHud() {
		super("Target HUD", "Health, armour and distance of your target", Category.COMBAT);
		setAnchor(0.42F, 0.62F);
	}

	private LivingEntity target() {
		LivingEntity crosshair = TargetUtil.findTarget(7.0D, 14.0D, false, false);
		return crosshair != null ? crosshair : TargetUtil.lastTarget();
	}

	@Override
	public float width() {
		return 108.0F;
	}

	@Override
	public float height() {
		return 30.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		LivingEntity target = target();
		if (target == null) {
			return;
		}
		Render2D.roundedRect(graphics, x, y, width(), height(), 4.0F, Theme.PANEL);
		Render2D.roundedRect(graphics, x, y, 2.0F, height(), 1.0F, Theme.DANGER);

		String name = EntityUtil.displayName(target);
		Render2D.text(graphics, mc.font, name, x + 6.0F, y + 3.0F, Theme.TEXT, true);
		Render2D.textRight(graphics, mc.font, String.format("%.1fm", TargetUtil.distanceTo(target)), x + width() - 5.0F, y + 3.0F,
				Theme.TEXT_MUTED, false);

		float ratio = EntityUtil.healthPercent(target);
		float barWidth = width() - 12.0F;
		Render2D.rect(graphics, x + 6.0F, y + 13.0F, barWidth, 5.0F, 0x60000000);
		Render2D.gradientH(graphics, x + 6.0F, y + 13.0F, barWidth * ratio, 5.0F,
				Theme.mix(Theme.DANGER, Theme.SUCCESS, ratio), Theme.mix(Theme.DANGER, Theme.SUCCESS, ratio));
		Render2D.text(graphics, mc.font, EntityUtil.healthText(target) + " HP", x + 6.0F, y + 20.0F, Theme.TEXT_DIM, false);
		if (target.getArmorValue() > 0) {
			Render2D.textRight(graphics, mc.font, target.getArmorValue() + " ARM", x + width() - 5.0F, y + 20.0F,
					Theme.CYAN, false);
		}
	}
}
