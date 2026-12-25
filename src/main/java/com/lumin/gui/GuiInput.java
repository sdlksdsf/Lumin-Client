package com.lumin.gui;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * Isolates the (version specific) accessors of Minecraft's input event objects
 * so the rest of the GUI code stays readable.
 */
public final class GuiInput {
	private GuiInput() {
	}

	public static double mouseX(MouseButtonEvent event) {
		return event.x();
	}

	public static double mouseY(MouseButtonEvent event) {
		return event.y();
	}

	public static int button(MouseButtonEvent event) {
		return event.button();
	}

	public static int key(KeyEvent event) {
		return event.key();
	}

	public static boolean isLeftClick(MouseButtonEvent event) {
		return button(event) == 0;
	}

	public static boolean isRightClick(MouseButtonEvent event) {
		return button(event) == 1;
	}
}
