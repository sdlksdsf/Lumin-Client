package com.lumin.modules.visuals;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import com.lumin.config.settings.DoubleSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.core.Theme;
import com.lumin.hud.WorldOverlay;
import com.lumin.render.EspRenderer;
import com.lumin.render.Render2D;

/**
 * Draws the predicted flight path of the item you are holding.
 */
public class Trajectory extends Module implements WorldOverlay {
	private final DoubleSetting dots = add(new DoubleSetting("Dots", "Number of sampled points", 60.0D, 10.0D, 200.0D, 5.0D, ""));
	private final DoubleSetting speedScale = add(new DoubleSetting("Power", "Launch power multiplier", 1.5D, 0.5D, 4.0D, 0.1D, "x"));

	public Trajectory() {
		super("Trajectory", "Predicted flight path of bows and throwables", Category.VISUALS);
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		Player player = mc.player;
		if (player == null) {
			return;
		}
		ItemStack held = player.getMainHandItem();
		if (!isThrowable(held)) {
			return;
		}

		double power = speedScale.getValue();
		if (held.getItem() instanceof BowItem && player.isUsingItem()) {
			float charge = Math.min(1.0F, player.getTicksUsingItem() / 20.0F);
			power = 0.6D + charge * 2.4D;
		}

		Vec3 eye = player.getEyePosition(1.0F);
		Vec3 direction = player.getLookAngle().normalize().scale(power);
		double x = eye.x;
		double y = eye.y - 0.1D;
		double z = eye.z;
		double vx = direction.x;
		double vy = direction.y;
		double vz = direction.z;

		int steps = (int) (double) dots.getValue();
		for (int i = 0; i < steps; i++) {
			x += vx;
			y += vy;
			z += vz;
			vx *= 0.99D;
			vy = vy * 0.99D - 0.05D;
			vz *= 0.99D;

			var point = EspRenderer.project(x, y, z);
			if (!point.visible) {
				continue;
			}
			float alpha = 1.0F - i / (float) steps;
			Render2D.circle(graphics, (float) point.x, (float) point.y, 1.6F, Render2D.scaleAlpha(Theme.CYAN, alpha));
		}
	}

	private boolean isThrowable(ItemStack stack) {
		return stack.is(Items.ENDER_PEARL) || stack.is(Items.SNOWBALL) || stack.is(Items.EGG)
				|| stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)
				|| stack.is(Items.TRIDENT) || stack.getItem() instanceof BowItem
				|| stack.is(Items.FISHING_ROD);
	}
}
