package com.lumin.utils;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Client side chat feedback with Lumin branding.
 */
public final class ChatUtil {
	private static final Component PREFIX = Component.literal("[")
			.append(Component.literal("Lumin").withStyle(ChatFormatting.LIGHT_PURPLE))
			.append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));

	private ChatUtil() {
	}

	public static Component prefix() {
		return PREFIX.copy();
	}

	public static void info(String message) {
		send(PREFIX.copy().append(Component.literal(message).withStyle(ChatFormatting.GRAY)));
	}

	public static void success(String message) {
		send(PREFIX.copy().append(Component.literal(message).withStyle(ChatFormatting.GREEN)));
	}

	public static void warn(String message) {
		send(PREFIX.copy().append(Component.literal(message).withStyle(ChatFormatting.YELLOW)));
	}

	public static void error(String message) {
		send(PREFIX.copy().append(Component.literal(message).withStyle(ChatFormatting.RED)));
	}

	public static void send(Component component) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.gui.hud.getChat().addClientSystemMessage(component);
		}
	}
}
