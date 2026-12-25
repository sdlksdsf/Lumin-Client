package com.lumin.modules.visuals;

import com.lumin.config.settings.DoubleSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;

/**
 * Raises the brightness (gamma) option beyond the vanilla slider maximum so
 * caves and night time are readable. Restores the previous value on disable.
 */
public class Fullbright extends Module {
	private final DoubleSetting brightness = add(new DoubleSetting("Brightness", "Gamma value while enabled", 4.0D, 1.0D, 16.0D, 0.5D, "x"));

	private Double previous;

	public Fullbright() {
		super("Fullbright", "Maximum brightness without shaders", Category.VISUALS);
	}

	@Override
	protected void onEnable() {
		previous = null;
	}

	@Override
	public void onTick() {
		try {
			if (previous == null) {
				previous = mc.options.gamma().get();
			}
			mc.options.gamma().set(brightness.getValue());
		} catch (Throwable throwable) {
			setEnabled(false, true);
		}
	}

	@Override
	protected void onDisable() {
		if (previous != null) {
			try {
				mc.options.gamma().set(previous);
			} catch (Throwable ignored) {
				// nothing to restore
			}
		}
		previous = null;
	}
}
