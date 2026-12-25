package com.lumin.events;

import com.lumin.core.Module;

/**
 * Fired whenever a module is switched on or off (not during config loading).
 */
public final class ModuleToggleEvent {
	private final Module module;
	private final boolean enabled;

	public ModuleToggleEvent(Module module, boolean enabled) {
		this.module = module;
		this.enabled = enabled;
	}

	public Module module() {
		return module;
	}

	public boolean enabled() {
		return enabled;
	}
}
