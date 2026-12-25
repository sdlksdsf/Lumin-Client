package com.lumin.modules.combat;

import net.minecraft.world.item.ItemStack;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.IntSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.utils.ChatUtil;
import com.lumin.utils.Notifications;

/**
 * Inventory awareness: free-slot tracking, nearly-broken gear warnings and a
 * chat dump command (see {@code /lumin inv}).
 */
public class InventoryManager extends Module {
	private final IntSetting freeSlotWarn = add(new IntSetting("Free Slot Warn", "Warn when this few slots remain", 3, 0, 18, ""));
	private final BooleanSetting durabilityWarn = add(new BooleanSetting("Durability Warn", "Warn about nearly broken items", true));
	private final BooleanSetting notifications = add(new BooleanSetting("Notifications", "Show toast warnings", true));

	private int lastWarnState;

	public InventoryManager() {
		super("Inventory Manager", "Free slot and durability monitoring", Category.COMBAT);
	}

	public static int freeSlots() {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.player == null) {
			return 0;
		}
		int free = 0;
		var inventory = mc.player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).isEmpty()) {
				free++;
			}
		}
		return free;
	}

	public static String describeInventory() {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.player == null) {
			return "Not in game";
		}
		var inventory = mc.player.getInventory();
		StringBuilder builder = new StringBuilder();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			if (!builder.isEmpty()) {
				builder.append(", ");
			}
			builder.append(stack.getCount()).append("x ").append(stack.getHoverName().getString());
			if (stack.isDamageableItem()) {
				int remaining = stack.getMaxDamage() - stack.getDamageValue();
				builder.append(" (").append(remaining).append(")");
			}
		}
		return builder.isEmpty() ? "Inventory empty" : builder.toString();
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.player.tickCount % 20 != 0) {
			return;
		}
		int free = freeSlots();
		int threshold = freeSlotWarn.getValue();
		if (free <= threshold && lastWarnState > threshold) {
			alert("Inventory almost full", free + " slots free");
		}
		lastWarnState = free;

		if (durabilityWarn.getValue()) {
			var inventory = mc.player.getInventory();
			for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
				ItemStack stack = inventory.getItem(slot);
				if (stack.isEmpty() || !stack.isDamageableItem()) {
					continue;
				}
				float ratio = 1.0F - stack.getDamageValue() / (float) Math.max(1, stack.getMaxDamage());
				if (ratio < 0.1F) {
					alert("Item nearly broken", stack.getHoverName().getString());
					break;
				}
			}
		}
	}

	private void alert(String title, String subtitle) {
		if (notifications.getValue()) {
			Notifications.warn(title, subtitle);
		}
		ChatUtil.warn(title + ": " + subtitle);
	}

	@Override
	public String getInfo() {
		return freeSlots() + " free";
	}
}
