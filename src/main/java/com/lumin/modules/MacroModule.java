package com.lumin.modules;

import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.macros.MacroManager;

/**
 * Gate for the macro engine: macros only fire while this module is enabled.
 */
public class MacroModule extends Module {
	public MacroModule() {
		super("Macros", "Enables key-triggered macro execution", Category.MACROS);
	}

	@Override
	public void onTick() {
		if (inGame()) {
			MacroManager.get().tick();
		}
	}

	@Override
	public String getInfo() {
		return MacroManager.get().getMacros().size() + " loaded";
	}
}
