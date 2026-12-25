package com.lumin.modules.combat;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.IntSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.utils.Notifications;

/**
 * Tracks totem of undying stock and warns before you run out.
 *
 * <p>Lumin deliberately does not move items into your offhand automatically:
 * totem swaps are inventory automation and are kept out of the client so it
 * stays a legitimate utility client.</p>
 */
public class TotemManager extends Module {
	private final IntSetting warnAt = add(new IntSetting("Warn At", "Warn when stock drops to this value", 1, 0, 16, ""));
	private final BooleanSetting offhandCheck = add(new BooleanSetting("Offhand Check", "Remind you when your offhand has no totem", true));
	private final BooleanSetting chatAlerts = add(new BooleanSetting("Chat Alerts", "Also print warnings to chat", false));

	private int lastCount = -1;
	private boolean warned;

	public TotemManager() {
		super("Totem Manager", "Totem stock tracking and low-stock warnings", Category.COMBAT);
	}

	public static int countTotems() {
		var mc = net.minecraft.client.Minecraft.getInstance();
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
		return count;
	}

	public static boolean offhandHasTotem() {
		var mc = net.minecraft.client.Minecraft.getInstance();
		return mc.player != null && mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
	}

	@Override
	public void onTick() {
		if (mc.player == null) {
			return;
		}
		int count = countTotems();
		if (count != lastCount) {
			if (lastCount > count) {
				Notifications.warn("Totem used", (lastCount - count) + " consumed");
				if (chatAlerts.getValue()) {
					com.lumin.utils.ChatUtil.warn("Totem popped - " + count + " left");
				}
			}
			lastCount = count;
		}

		boolean low = count <= warnAt.getValue();
		if (low && !warned) {
			warned = true;
			Notifications.warn("Low on totems", count + " remaining");
			if (chatAlerts.getValue()) {
				com.lumin.utils.ChatUtil.warn("Low on totems: " + count);
			}
		} else if (!low) {
			warned = false;
		}

		if (offhandCheck.getValue() && !offhandHasTotem() && count > 0 && mc.player.tickCount % 40 == 0) {
			Notifications.info("Offhand has no totem");
		}
	}

	@Override
	public String getInfo() {
		return String.valueOf(countTotems());
	}
}
