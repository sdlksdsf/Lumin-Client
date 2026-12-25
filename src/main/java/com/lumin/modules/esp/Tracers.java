package com.lumin.modules.esp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.ColorSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.config.settings.EnumSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.core.Theme;
import com.lumin.hud.WorldOverlay;
import com.lumin.render.EspRenderer;
import com.lumin.render.RenderBudget;
import com.lumin.utils.EntityUtil;

/**
 * Lines from the screen to entities, with per-type filters.
 */
public class Tracers extends Module implements WorldOverlay {
	public enum Origin {
		CROSSHAIR,
		BOTTOM
	}

	private final DoubleSetting range = add(new DoubleSetting("Range", "Maximum tracer distance", 96.0D, 8.0D, 512.0D, 1.0D, "m"));
	private final EnumSetting<Origin> origin = add(new EnumSetting<>("Origin", "Where tracers start", Origin.BOTTOM));
	private final BooleanSetting players = add(new BooleanSetting("Players", "Tracer players", true));
	private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", "Tracer monsters", true));
	private final BooleanSetting passives = add(new BooleanSetting("Passives", "Tracer animals", false));
	private final BooleanSetting items = add(new BooleanSetting("Items", "Tracer dropped items", false));
	private final ColorSetting playerColor = add(new ColorSetting("Player Colour", "Tracer colour for players", 0xFFFF5D7E, true));
	private final ColorSetting hostileColor = add(new ColorSetting("Hostile Colour", "Tracer colour for monsters", 0xFFFF9F43, true));
	private final ColorSetting passiveColor = add(new ColorSetting("Passive Colour", "Tracer colour for animals", 0xFF8CE99A, true));
	private final ColorSetting itemColor = add(new ColorSetting("Item Colour", "Tracer colour for items", 0xFFFFD166, true));
	private final DoubleSetting thickness = add(new DoubleSetting("Thickness", "Tracer thickness in pixels", 1.0D, 0.5D, 3.0D, 0.5D, "px"));

	public Tracers() {
		super("Tracers", "Directional lines towards entities", Category.VISUALS);
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		float originX = graphics.guiWidth() / 2.0F;
		float originY = origin.getValue() == Origin.CROSSHAIR ? graphics.guiHeight() / 2.0F : graphics.guiHeight() - 40.0F;

		int drawn = 0;
		int cap = RenderBudget.getEntityCap();
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (RenderBudget.isExhausted() || drawn >= cap) {
				return;
			}
			if (entity == mc.player || !entity.isAlive()) {
				continue;
			}
			double distanceSq = mc.player.distanceToSqr(entity);
			if (distanceSq > range.getValue() * range.getValue()) {
				continue;
			}

			int color;
			if (entity instanceof Player player) {
				if (!players.getValue()) {
					continue;
				}
				color = EntityUtil.isFriend(player) ? Theme.CYAN : playerColor.getValue();
			} else if (entity instanceof ItemEntity) {
				if (!items.getValue()) {
					continue;
				}
				color = itemColor.getValue();
			} else if (entity instanceof LivingEntity) {
				boolean hostile = entity instanceof Enemy;
				if (hostile ? !hostiles.getValue() : !passives.getValue()) {
					continue;
				}
				color = hostile ? hostileColor.getValue() : passiveColor.getValue();
			} else {
				continue;
			}

			EspRenderer.tracer(graphics, entity.getX(), entity.getY() + entity.getBbHeight() / 2.0D, entity.getZ(),
					originX, originY, color, thickness.getValue().floatValue());
			drawn++;
		}
	}
}
