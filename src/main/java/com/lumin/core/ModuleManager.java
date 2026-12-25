package com.lumin.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.lumin.LuminClient;
import com.lumin.events.Events;
import com.lumin.events.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Owns every module instance: registration order, lookups, keybind polling and
 * failure-isolated ticking.
 */
public final class ModuleManager {
	private static final ModuleManager INSTANCE = new ModuleManager();

	private final List<Module> modules = new ArrayList<>();
	private final Set<Module> heldKeys = new HashSet<>();
	private boolean initialised;

	private ModuleManager() {
	}

	public static ModuleManager get() {
		return INSTANCE;
	}

	public void register(Module module) {
		if (modules.stream().anyMatch(existing -> existing.getName().equalsIgnoreCase(module.getName()))) {
			LuminClient.LOGGER.warn("Skipping duplicate module name '{}'", module.getName());
			return;
		}
		modules.add(module);
	}

	public void registerAll(Module... additions) {
		for (Module module : additions) {
			register(module);
		}
	}

	public void finishRegistration() {
		modules.sort(Comparator.comparing(Module::getCategory).thenComparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
		initialised = true;
		LuminClient.LOGGER.info("Registered {} modules", modules.size());
	}

	public List<Module> getModules() {
		return List.copyOf(modules);
	}

	public List<Module> byCategory(Category category) {
		return modules.stream().filter(module -> module.getCategory() == category).toList();
	}

	public Optional<Module> byName(String name) {
		return modules.stream().filter(module -> module.getName().equalsIgnoreCase(name)).findFirst();
	}

	public boolean toggleByName(String name) {
		Optional<Module> module = byName(name);
		module.ifPresent(Module::toggle);
		return module.isPresent();
	}

	/** Called once per client tick by the Fabric tick event. */
	public void tick() {
		if (!initialised) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		boolean screenOpen = mc.screen != null;

		for (Module module : modules) {
			if (module.isListeningForKey()) {
				continue;
			}
			int key = module.getKeyCode();
			if (key <= Module.UNBOUND || screenOpen) {
				heldKeys.remove(module);
				continue;
			}
			boolean down = Input.isKeyDown(key);
			if (down && heldKeys.add(module)) {
				safely(module, module::toggle);
			} else if (!down) {
				heldKeys.remove(module);
			}
		}

		for (Module module : modules) {
			if (module.isEnabled()) {
				safely(module, module::onTick);
			}
		}

		Events.post(TickEvent.INSTANCE);
	}

	private void safely(Module module, Runnable action) {
		try {
			action.run();
		} catch (Throwable throwable) {
			LuminClient.LOGGER.error("Module '{}' threw an exception and was disabled", module.getName(), throwable);
			module.setEnabled(false, true);
		}
	}

	/** Close the current screen, used by the click GUI hotkey. */
	public static void closeScreen() {
		Minecraft mc = Minecraft.getInstance();
		Screen screen = mc.screen;
		if (screen != null) {
			screen.onClose();
		}
	}
}
