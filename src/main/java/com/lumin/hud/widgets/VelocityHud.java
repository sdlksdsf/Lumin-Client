package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.gui.UiKit;
import com.lumin.render.Render2D;

/**
 * Knockback / velocity visualiser: horizontal speed plus a direction arrow.
 */
public class VelocityHud extends HudModule {
	public VelocityHud() {
		super("Velocity", "Horizontal speed and knockback direction", Category.COMBAT);
		setAnchor(0.42F, 0.74F);
	}

	private Vec3 velocity() {
		return mc.player == null ? Vec3.ZERO : mc.player.getDeltaMovement();
	}

	@Override
	public float width() {
		return 74.0F;
	}

	@Override
	public float height() {
		return 22.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		Vec3 velocity = velocity();
		double horizontal = Math.hypot(velocity.x, velocity.z);
		float ratio = (float) Math.min(1.0D, horizontal / 0.65D);
		int color = Theme.mix(Theme.CYAN, Theme.DANGER, ratio);

		UiKit.hudPanel(graphics, x, y, width(), height(), Theme.CYAN);
		Render2D.text(graphics, mc.font, "VEL", x + 6.0F, y + 3.0F, Theme.TEXT_MUTED, true);
		Render2D.text(graphics, mc.font, String.format("%.2f b/t", horizontal), x + 24.0F, y + 3.0F, color, true);
		Render2D.rect(graphics, x + 6.0F, y + 13.0F, width() - 12.0F, 4.0F, 0x50000000);
		Render2D.rect(graphics, x + 6.0F, y + 13.0F, (width() - 12.0F) * ratio, 4.0F, color);

		// Direction arrow in the corner.
		float centerX = x + width() - 9.0F;
		float centerY = y + 6.0F;
		double angle = Math.atan2(velocity.z, velocity.x);
		float tipX = (float) (centerX + Math.cos(angle) * 5.0F);
		float tipY = (float) (centerY + Math.sin(angle) * 5.0F);
		Render2D.line(graphics, centerX, centerY, tipX, tipY, color, 1.6F);
	}
}
