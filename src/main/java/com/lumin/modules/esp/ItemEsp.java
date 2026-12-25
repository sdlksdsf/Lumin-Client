package com.lumin.modules.esp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.render.EspRenderer;
import com.lumin.render.RenderBudget;

/**
 * Highlights dropped items, optionally with a stack label.
 */
public class ItemEsp extends EspModule {
	private final BooleanSetting labels;
	private final BooleanSetting onlyValuable;

	public ItemEsp() {
		super("Item ESP", "Highlights dropped items", Category.ESP, 0x30FFD166, 0xFFFFD166);
		this.labels = add(new BooleanSetting("Labels", "Show item names and counts", true));
		this.onlyValuable = add(new BooleanSetting("Valuable Only", "Only show rare or valuable items", false));
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		int visited = 0;
		int cap = RenderBudget.getEntityCap();
		for (var entity : mc.level.entitiesForRendering()) {
			if (RenderBudget.isExhausted() || ++visited > cap) {
				return;
			}
			if (!(entity instanceof ItemEntity item) || !item.isAlive()) {
				continue;
			}
			ItemStack stack = item.getItem();
			if (stack.isEmpty()) {
				continue;
			}
			if (onlyValuable.getValue() && !isValuable(stack)) {
				continue;
			}
			if (!inRange(mc.player.distanceToSqr(item))) {
				continue;
			}
			AABB box = item.getBoundingBox().inflate(0.12D);
			drawBox(graphics, box, 0x30FFD166, 0xFFFFD166);
			if (labels.getValue()) {
				String label = stack.getHoverName().getString() + (stack.getCount() > 1 ? " x" + stack.getCount() : "");
				EspRenderer.tag(graphics, mc.font, label, item.getX(), box.maxY + 0.25D, item.getZ(),
						Theme.TEXT, 0x70000000, 0.85F);
			}
			drawTracer(graphics, item.getX(), item.getY() + 0.15D, item.getZ(), 0xFFFFD166);
		}
	}

	private boolean isValuable(ItemStack stack) {
		String name = stack.getHoverName().getString().toLowerCase();
		return name.contains("diamond") || name.contains("netherite") || name.contains("emerald")
				|| name.contains("gold") || name.contains("totem") || name.contains("elytra")
				|| name.contains("shulker");
	}
}
