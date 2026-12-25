package com.lumin.core;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Thin wrapper around raw keyboard polling so the rest of the client never has
 * to care about window handles.
 */
public final class Input {
	private Input() {
	}

	public static boolean isKeyDown(int keyCode) {
		if (keyCode <= 0) {
			return false;
		}
		try {
			Minecraft mc = Minecraft.getInstance();
			return InputConstants.isKeyDown(mc.getWindow().getWindow(), keyCode);
		} catch (Throwable throwable) {
			return false;
		}
	}

	/** Human readable form of a GLFW key code. */
	public static String keyName(int keyCode) {
		if (keyCode <= 0) {
			return "NONE";
		}
		try {
			return InputConstants.getKey(keyCode, 0).getDisplayName().getString();
		} catch (Throwable throwable) {
			return "KEY " + keyCode;
		}
	}
}
