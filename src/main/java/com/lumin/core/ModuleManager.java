package com.lumin.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.lumin.LuminClient;
import com.lumin.events.Events;
import com.lumin.events.TickEvent;
import net.minecraft.client.Minecraft;

import com.lumin.modules.ModuleRegistry;

/**
 * Owns every module instance: registration order, lookups, keybind polling and
 * failure isolated ticking.
 */
public final class ModuleManager {
	private static final ModuleManager INSTANCE = new ModuleManager();

	private final List<Module> modules = new ArrayList<>();
	private final java.util.Set<Module> heldKeys = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
	private boolean initialised;

	private ModuleManager() {
	}

	public static ModuleManager get() {
		return INSTANCE;
	}

	/** Registers every built-in module. Called once from the client entrypoint. */
	public void bootstrap() {
		ModuleRegistry.registerAll(this);
		modules.sort(Comparator.comparing(Module::getCategory).thenComparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
		initialised = true;
		LuminClient.LOGGER.info("Registered {} modules", modules.size());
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

		boolean screenOpen = Minecraft.getInstance().gui != null && Minecraft.getInstance().gui.screen() != null;

		for (Module module : modules) {
			int keyCode = module.getKeyCode();
			if (keyCode <= Module.UNBOUND || module.isListeningForKey() || screenOpen) {
				heldKeys.remove(module);
				continue;
			}
			boolean down = Input.isKeyDown(keyCode);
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

	public static Minecraft mc() {
		return Minecraft.getInstance();
	}
}
