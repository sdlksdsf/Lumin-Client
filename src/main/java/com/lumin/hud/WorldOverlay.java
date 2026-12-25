package com.lumin.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Implemented by modules that need the world-space layer (ESP, tracers, ...).
 */
public interface WorldOverlay {
	void renderWorld(GuiGraphicsExtractor graphics, float delta);
}
