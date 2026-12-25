package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.gui.UiKit;
import com.lumin.render.Render2D;

/**
 * Totem of Undying counter (inventory + offhand).
 */
public class TotemHud extends HudModule {
	public TotemHud() {
		super("Totems", "Counts totems of undying in your inventory", Category.HUD);
		setAnchor(0.5F, 0.9F);
	}

	private int totems() {
		if (mc.player == null) {
			return 0;
		}
		int count = 0;
		var inventory = mc.player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(Items.TOTEM_OF_UNDYING)) {
				count += stack.getCount();
			}
		}
		ItemStack offhand = mc.player.getOffhandItem();
		if (offhand.is(Items.TOTEM_OF_UNDYING)) {
			count += offhand.getCount();
		}
		return count;
	}

	@Override
	public float width() {
		return 52.0F;
	}

	@Override
	public float height() {
		return 15.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		int count = totems();
		int color = count > 0 ? Theme.SUCCESS : Theme.DANGER;
		UiKit.hudPanel(graphics, x, y, width(), height(), Theme.WARNING);
		Render2D.circle(graphics, x + 8.0F, y + 7.5F, 3.5F, color);
		Render2D.text(graphics, mc.font, "TOTEM", x + 14.0F, y + 4.0F, Theme.TEXT_DIM, true);
		Render2D.textRight(graphics, mc.font, String.valueOf(count), x + width() - 5.0F, y + 4.0F, color, true);
	}
}
