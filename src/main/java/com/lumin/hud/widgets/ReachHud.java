package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.LivingEntity;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.gui.UiKit;
import com.lumin.render.Render2D;
import com.lumin.utils.TargetUtil;

/**
 * Live reach readout for the focused entity.
 */
public class ReachHud extends HudModule {
	public ReachHud() {
		super("Reach", "Distance to the entity you are aiming at", Category.COMBAT);
		setAnchor(0.42F, 0.68F);
	}

	private LivingEntity target() {
		LivingEntity target = TargetUtil.findTarget(8.0D, 10.0D, false, false);
		return target != null ? target : TargetUtil.lastTarget();
	}

	@Override
	public float width() {
		return 64.0F;
	}

	@Override
	public float height() {
		return 15.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		LivingEntity target = target();
		if (target == null) {
			return;
		}
		double distance = TargetUtil.distanceTo(target);
		int color = distance <= 3.0D ? Theme.SUCCESS : distance <= 4.5D ? Theme.WARNING : Theme.DANGER;
		UiKit.hudPanel(graphics, x, y, width(), height(), Theme.WARNING);
		Render2D.text(graphics, mc.font, "REACH", x + 6.0F, y + 4.0F, Theme.TEXT_DIM, true);
		Render2D.textRight(graphics, mc.font, String.format("%.2f", distance), x + width() - 5.0F, y + 4.0F, color, true);
	}
}
