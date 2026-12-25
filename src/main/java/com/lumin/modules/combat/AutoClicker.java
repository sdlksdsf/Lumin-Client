package com.lumin.modules.combat;

import java.util.Random;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.utils.TimerUtil;

/**
 * Configurable auto-clicker.
 *
 * <p>Clicks are injected through the vanilla attack key mapping, so they go
 * through exactly the same code path as a physical mouse button.</p>
 */
public class AutoClicker extends Module {
	private final DoubleSetting cps = add(new DoubleSetting("CPS", "Target clicks per second", 8.0D, 1.0D, 16.0D, 0.5D, ""));
	private final DoubleSetting jitter = add(new DoubleSetting("Jitter", "Random CPS variance", 1.5D, 0.0D, 6.0D, 0.5D, ""));
	private final BooleanSetting weaponOnly = add(new BooleanSetting("Weapon Only", "Only click while holding a weapon", true));
	private final BooleanSetting targetOnly = add(new BooleanSetting("Target Only", "Only click while aiming at an entity", false));

	private final TimerUtil timer = new TimerUtil();
	private final Random random = new Random();
	private long nextDelay = 120L;
	private boolean pressing;

	public AutoClicker() {
		super("Auto Clicker", "Automatic attack clicking with adjustable CPS", Category.COMBAT);
	}

	@Override
	protected void onEnable() {
		nextDelay = 1000L / Math.max(1, Math.round(cps.getValue().floatValue()));
		timer.reset();
	}

	@Override
	protected void onDisable() {
		release();
	}

	@Override
	public void onTick() {
		if (mc.player == null || (mc.gui != null && mc.gui.screen() != null)) {
			release();
			return;
		}
		if (weaponOnly.getValue() && !isWeapon(mc.player.getMainHandItem())) {
			release();
			return;
		}
		if (targetOnly.getValue() && com.lumin.utils.TargetUtil.findTarget(6.0D, 6.0D, false, true) == null) {
			release();
			return;
		}

		if (pressing) {
			release();
			return;
		}

		if (!timer.peek(nextDelay)) {
			return;
		}
		timer.reset();
		double base = 1000.0D / Math.max(1.0D, cps.getValue());
		double variance = jitter.getValue() * (random.nextDouble() - 0.5D) * 2.0D;
		nextDelay = Math.max(30L, Math.round(base + variance * 10.0D));

		mc.options.keyAttack.setDown(true);
		pressing = true;
	}

	private boolean isWeapon(net.minecraft.world.item.ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		String name = stack.getHoverName().getString().toLowerCase();
		return name.contains("sword") || name.contains("axe") || name.contains("trident") || name.contains("mace");
	}

	private void release() {
		if (pressing) {
			mc.options.keyAttack.setDown(false);
			pressing = false;
		}
	}

	@Override
	public String getInfo() {
		return String.format("%.1f", cps.getValue());
	}
}
