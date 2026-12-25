package com.lumin.modules.visuals;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;

/**
 * Optifine-style zoom while the module key is held.
 */
public class Zoom extends Module {
	private final DoubleSetting factor = add(new DoubleSetting("Factor", "Zoom divisor", 4.0D, 1.5D, 12.0D, 0.5D, "x"));
	private final BooleanSetting smooth = add(new BooleanSetting("Smooth", "Smoothly interpolate the zoom", true));

	private float originalFov = -1.0F;
	private float current = -1.0F;

	public Zoom() {
		super("Zoom", "Hold to zoom the field of view", Category.VISUALS);
	}

	@Override
	protected void onEnable() {
		originalFov = -1.0F;
		current = -1.0F;
	}

	@Override
	public void onTick() {
		if (mc.player == null) {
			return;
		}
		try {
			if (originalFov < 0.0F) {
				originalFov = mc.options.fov().get();
			}
			float target = (float) (originalFov / factor.getValue());
			if (current < 0.0F || !smooth.getValue()) {
				current = target;
			} else {
				current += (target - current) * 0.35F;
			}
			mc.options.fov().set(Math.max(1, Math.round(current)));
		} catch (Throwable throwable) {
			setEnabled(false, true);
		}
	}

	@Override
	protected void onDisable() {
		if (originalFov > 0.0F) {
			try {
				mc.options.fov().set(Math.round(originalFov));
			} catch (Throwable ignored) {
				// nothing to restore
			}
		}
		originalFov = -1.0F;
		current = -1.0F;
	}
}
