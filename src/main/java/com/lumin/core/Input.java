package com.lumin.core;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Key code helpers. Lumin binds modules through vanilla {@code KeyMapping}s, so
 * this class only needs to translate codes for display.
 */
public final class Input {
	private Input() {
	}

	/** Human readable form of a GLFW/SDL key code. */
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
