package com.lumin.core;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Raw keyboard polling and key-code formatting.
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
			return InputConstants.isKeyDown(mc.getWindow(), keyCode);
		} catch (Throwable throwable) {
			return false;
		}
	}

	/** Human readable form of a key code. */
	public static String keyName(int keyCode) {
		if (keyCode <= 0) {
			return "NONE";
		}
		try {
			return InputConstants.Type.KEYBOARD.getOrCreate(keyCode).getDisplayName().getString().toUpperCase();
		} catch (Throwable throwable) {
			return "KEY " + keyCode;
		}
	}

	public static InputConstants.Key key(int keyCode) {
		return keyCode <= 0 ? InputConstants.UNKNOWN : InputConstants.Type.KEYBOARD.getOrCreate(keyCode);
	}
}
