package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;

/**
 * Armour durability panel for the four worn slots.
 */
public class ArmorHud extends HudModule {
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};

	public ArmorHud() {
		super("Armor", "Durability of the worn armour pieces", Category.HUD);
		setAnchor(0.008F, 0.86F);
	}

	@Override
	public float width() {
		int widest = 0;
		if (mc.player != null) {
			for (EquipmentSlot slot : SLOTS) {
				ItemStack stack = mc.player.getItemBySlot(slot);
				if (!stack.isEmpty()) {
					widest = Math.max(widest, mc.font.width(stack.getHoverName().getString()));
				}
			}
		}
		return Math.max(78.0F, widest + 34.0F);
	}

	@Override
	public float height() {
		return SLOTS.length * 12.0F + 3.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		if (mc.player == null) {
			return;
		}
		Render2D.roundedRect(graphics, x, y, width(), height(), 4.0F, Theme.PANEL);
		Render2D.roundedRect(graphics, x, y, 2.0F, height(), 1.0F, Theme.ACCENT);
		float rowY = y + 2.0F;
		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = mc.player.getItemBySlot(slot);
			String name = stack.isEmpty() ? "--" : stack.getHoverName().getString();
			if (name.length() > 16) {
				name = name.substring(0, 15) + "\u2026";
			}
			Render2D.text(graphics, mc.font, name, x + 6.0F, rowY, stack.isEmpty() ? Theme.TEXT_MUTED : Theme.TEXT, true);

			if (!stack.isEmpty() && stack.isDamageableItem()) {
				int max = stack.getMaxDamage();
				float ratio = max <= 0 ? 0.0F : 1.0F - (stack.getDamageValue() / (float) max);
				int color = Theme.mix(Theme.DANGER, Theme.SUCCESS, ratio);
				Render2D.rect(graphics, x + width() - 30.0F, rowY + 2.0F, 24.0F, 4.0F, 0x60000000);
				Render2D.rect(graphics, x + width() - 30.0F, rowY + 2.0F, 24.0F * ratio, 4.0F, color);
				Render2D.text(graphics, mc.font, Math.round(ratio * 100) + "%", x + width() - 27.0F, rowY - 1.0F, 0xFFFFFFFF, false);
			}
			rowY += 12.0F;
		}
	}
}
