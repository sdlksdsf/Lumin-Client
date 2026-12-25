package com.lumin.modules.esp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.core.Module;
import com.lumin.hud.WorldOverlay;
import com.lumin.render.EspRenderer;
import com.lumin.render.RenderBudget;
import com.lumin.utils.EntityUtil;

/**
 * Edge-of-screen arrows that point towards players outside your field of view.
 */
public class DirectionalArrows extends Module implements WorldOverlay {
	private final BooleanSetting friends = add(new BooleanSetting("Friends", "Also point at friends", true));
	private final DoubleSetting range = add(new DoubleSetting("Range", "Maximum distance", 128.0D, 16.0D, 512.0D, 1.0D, "m"));

	public DirectionalArrows() {
		super("Directional Arrows", "Arrows pointing to off-screen players", Category.ESP);
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		int drawn = 0;
		int cap = Math.min(32, RenderBudget.getEntityCap());
		for (Player player : mc.level.players()) {
			if (RenderBudget.isExhausted() || drawn >= cap) {
				return;
			}
			if (player == mc.player || !player.isAlive()) {
				continue;
			}
			if (EntityUtil.isFriend(player) && !friends.getValue()) {
				continue;
			}
			double distanceSq = mc.player.distanceToSqr(player);
			if (distanceSq > range.getValue() * range.getValue()) {
				continue;
			}
			int color = EntityUtil.isFriend(player) ? Theme.CYAN : Theme.DANGER;
			EspRenderer.offscreenArrow(graphics, player.getX(), player.getY() + player.getBbHeight() * 0.75D, player.getZ(), color);
			drawn++;
		}
	}
}
