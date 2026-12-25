package com.lumin.modules.esp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.StringSetting;
import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.render.EspRenderer;
import com.lumin.render.RenderBudget;
import com.lumin.utils.EntityUtil;

/**
 * ESP for mobs: hostiles, passives and (optionally) every other living entity.
 */
public class EntityEsp extends EspModule {
	private static final double[] SCREEN_BOUNDS = new double[4];

	private final BooleanSetting hostiles;
	private final BooleanSetting passives;
	private final BooleanSetting names;
	private final BooleanSetting healthBar;
	private final StringSetting nameFilter;

	public EntityEsp() {
		super("Entity ESP", "Boxes and health for mobs and animals", Category.ESP, 0x30FF9F43, 0xFFFF9F43);
		this.hostiles = add(new BooleanSetting("Hostiles", "Monsters and other enemies", true));
		this.passives = add(new BooleanSetting("Passives", "Animals and villagers", false));
		this.names = add(new BooleanSetting("Names", "Show entity names", true));
		this.healthBar = add(new BooleanSetting("Health", "Show a health bar", true));
		this.nameFilter = add(new StringSetting("Filter", "Comma separated names to show (blank = all)", "", 96));
	}

	private boolean matchesFilter(String name) {
		String filter = nameFilter.getValue().trim();
		if (filter.isEmpty()) {
			return true;
		}
		for (String token : filter.split(",")) {
			String candidate = token.trim();
			if (!candidate.isEmpty() && name.toLowerCase().contains(candidate.toLowerCase())) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		int visited = 0;
		int cap = RenderBudget.getEntityCap();
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (RenderBudget.isExhausted() || ++visited > cap) {
				return;
			}
			if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive()) {
				continue;
			}
			if (entity instanceof net.minecraft.world.entity.player.Player) {
				continue;
			}
			boolean hostile = entity instanceof Enemy;
			if (hostile ? !hostiles.getValue() : !passives.getValue()) {
				continue;
			}
			if (!matchesFilter(EntityUtil.displayName(entity))) {
				continue;
			}
			if (!inRange(mc.player.distanceToSqr(entity))) {
				continue;
			}

			int outline = hostile ? 0xFFFF9F43 : 0xFF8CE99A;
			AABB box = entity.getBoundingBox();
			drawBox(graphics, box, hostile ? 0x30FF9F43 : 0x308CE99A, outline);

			if (healthBar.getValue()) {
				double[] screen = EspRenderer.silhouetteInto(box, SCREEN_BOUNDS);
				if (screen != null) {
					EspRenderer.healthBar(graphics, (float) screen[0] - 4.0F, (float) screen[1],
							(float) (screen[3] - screen[1]), EntityUtil.healthPercent(living), 1.5F);
				}
			}
			if (names.getValue()) {
				EspRenderer.tag(graphics, mc.font, EntityUtil.displayName(entity), entity.getX(), box.maxY + 0.4D, entity.getZ(),
						Theme.TEXT, 0x70000000, 0.9F);
			}
			drawTracer(graphics, entity.getX(), entity.getY() + entity.getBbHeight() / 2.0D, entity.getZ(), outline);
		}
	}
}
