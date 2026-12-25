package com.lumin;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lumin.commands.CommandManager;
import com.lumin.gui.ClickGuiManager;
import com.lumin.macros.MacroManager;
import com.lumin.config.ConfigManager;
import com.lumin.core.ModuleManager;
import com.lumin.events.Events;
import com.lumin.events.ModuleToggleEvent;
import com.lumin.hud.HudManager;
import com.lumin.utils.Notifications;

/**
 * Lumin Client bootstrap: builds the module registry, loads configuration and
 * hooks the client into Fabric's lifecycle events.
 */
public class LuminClient implements ClientModInitializer {
	public static final String MOD_ID = "lumin";
	public static final String NAME = "Lumin";
	public static final String VERSION = "1.0.2";
	public static final String MINECRAFT_TARGET = "26.3";
	public static final Logger LOGGER = LoggerFactory.getLogger("Lumin");

	private static LuminClient instance;
	private static boolean initialised;

	private int autosaveTicks;
	private boolean greeted;

	public static LuminClient get() {
		return instance;
	}

	public static boolean isInitialised() {
		return initialised;
	}

	@Override
	public void onInitializeClient() {
		instance = this;
		long start = System.nanoTime();

		// 1. Modules -------------------------------------------------------
		ModuleManager.get().bootstrap();

		// 2. Persistence ---------------------------------------------------
		ConfigManager.get().load();

		// 3. Rendering surfaces (HUD + ESP layer) --------------------------
		HudManager.get().register();

		// 4. Chat commands and hotkeys --------------------------------------
		CommandManager.get().register();
		ClickGuiManager.get().register();
		MacroManager.get().load();

		// 5. Lifecycle -----------------------------------------------------
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (!greeted && client.level != null && client.player != null) {
				greeted = true;
				// Everything ships disabled: tell the player once how to turn things on.
				com.lumin.utils.ChatUtil.info("Lumin " + VERSION + " ready - everything is off until you enable it.");
				com.lumin.utils.ChatUtil.info("Press RIGHT SHIFT for the module menu, RIGHT ALT for the HUD editor, /lumin for commands.");
			}
			ModuleManager.get().tick();
			ClickGuiManager.get().tick();
			if (++autosaveTicks >= 1200) {
				autosaveTicks = 0;
				ConfigManager.get().save();
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			ConfigManager.get().save();
			LOGGER.info("Lumin Client shut down cleanly");
		});

		// Notify the player about toggles made outside of the click GUI.
		Events.register(new Object() {
			@com.lumin.events.EventHandler
			public void onToggle(ModuleToggleEvent event) {
				Notifications.push(event.module().getName(), event.enabled() ? "Enabled" : "Disabled",
						event.enabled() ? Notifications.Kind.SUCCESS : Notifications.Kind.INFO);
			}
		});

		initialised = true;
		LOGGER.info("Lumin {} ready for Minecraft {} in {} ms ({} modules)",
				VERSION, MINECRAFT_TARGET, (System.nanoTime() - start) / 1_000_000,
				ModuleManager.get().getModules().size());
	}
}
