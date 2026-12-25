package com.lumin.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import com.lumin.LuminClient;

/**
 * Registers the client's "open GUI" and "HUD editor" hotkeys.
 */
public final class ClickGuiManager {
	private static final ClickGuiManager INSTANCE = new ClickGuiManager();

	/** SDL/GLFW scancode for right shift. */
	private static final int KEY_RIGHT_SHIFT = 344;
	/** SDL/GLFW scancode for right alt. */
	private static final int KEY_RIGHT_ALT = 346;

	private KeyMapping openGui;
	private KeyMapping openEditor;
	private boolean initialised;

	private ClickGuiManager() {
	}

	public static ClickGuiManager get() {
		return INSTANCE;
	}

	public void register() {
		if (initialised) {
			return;
		}
		try {
			openGui = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.lumin.clickgui",
					InputConstants.Type.KEYBOARD, KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
			openEditor = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.lumin.hudeditor",
					InputConstants.Type.KEYBOARD, KEY_RIGHT_ALT, KeyMapping.Category.MISC));
			initialised = true;
		} catch (Throwable throwable) {
			LuminClient.LOGGER.error("Could not register the GUI key mappings", throwable);
		}
	}

	/** Called every client tick. */
	public void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (!initialised || mc.player == null) {
			return;
		}
		if (openGui != null && openGui.consumeClick()) {
			if (mc.gui.screen() instanceof ClickGuiScreen) {
				mc.gui.setScreen(null);
			} else {
				mc.gui.setScreen(new ClickGuiScreen());
			}
		}
		if (openEditor != null && openEditor.consumeClick()) {
			mc.gui.setScreen(new HudEditorScreen());
		}
	}
}
