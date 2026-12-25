package com.lumin.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.lumin.LuminClient;
import com.lumin.events.Events;
import com.lumin.events.TickEvent;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import com.lumin.modules.ModuleRegistry;

/**
 * Owns every module instance: registration order, lookups, keybind polling and
 * failure isolated ticking.
 */
public final class ModuleManager {
	private static final ModuleManager INSTANCE = new ModuleManager();

	private final List<Module> modules = new ArrayList<>();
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

		try {
			String translationKey = "key.lumin." + module.getName().toLowerCase().replace(' ', '_');
			KeyMapping mapping = KeyMappingHelper.registerKeyMapping(new KeyMapping(
					translationKey,
					com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD,
					com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(),
					KeyMapping.Category.MISC));
			module.attachKeyMapping(mapping);
		} catch (Throwable throwable) {
			LuminClient.LOGGER.warn("Could not create a key mapping for module '{}'", module.getName(), throwable);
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

		for (Module module : modules) {
			KeyMapping mapping = module.getKeyMapping();
			if (mapping == null || module.isListeningForKey()) {
				continue;
			}
			while (mapping.consumeClick()) {
				safely(module, module::toggle);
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
