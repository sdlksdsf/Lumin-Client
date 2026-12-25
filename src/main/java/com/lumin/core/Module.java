package com.lumin.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.lumin.config.Setting;
import net.minecraft.client.Minecraft;

/**
 * A self-contained client feature.
 *
 * <p>Every module owns its own settings, enabled state and keybind, and is
 * responsible for its own enable/disable lifecycle. The {@link ModuleManager}
 * drives ticking and guarantees that a failing module cannot take the client
 * down with it.</p>
 */
public abstract class Module {
	/** GLFW key code used for "no key bound". */
	public static final int UNBOUND = -1;

	protected final Minecraft mc = Minecraft.getInstance();

	private final String name;
	private final String description;
	private final Category category;
	private final List<Setting<?>> settings = new ArrayList<>();

	private boolean enabled;
	private int keyCode = UNBOUND;
	private boolean listeningForKey;
	/** Incremented every enable to let modules reset transient state. */
	private int enableCount;

	protected Module(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Category getCategory() {
		return category;
	}

	public int getEnableCount() {
		return enableCount;
	}

	public List<Setting<?>> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	protected <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean value) {
		setEnabled(value, false);
	}

	public void setEnabled(boolean value, boolean silent) {
		if (this.enabled == value) {
			return;
		}
		this.enabled = value;
		if (value) {
			enableCount++;
			safeRun(this::onEnable);
		} else {
			safeRun(this::onDisable);
		}
		if (!silent) {
			com.lumin.events.Events.post(new com.lumin.events.ModuleToggleEvent(this, value));
		}
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public int getKeyCode() {
		return keyCode;
	}

	public void setKeyCode(int keyCode) {
		this.keyCode = keyCode;
	}

	public boolean isListeningForKey() {
		return listeningForKey;
	}

	public void setListeningForKey(boolean listeningForKey) {
		this.listeningForKey = listeningForKey;
	}

	/** Called when the module is switched on. */
	protected void onEnable() {
	}

	/** Called when the module is switched off. */
	protected void onDisable() {
	}

	/** Called once per client tick while enabled. */
	public void onTick() {
	}

	/** Short status text shown next to the module name in the click GUI. */
	public String getInfo() {
		return "";
	}

	protected boolean inGame() {
		return mc.player != null && mc.level != null;
	}

	private void safeRun(Runnable action) {
		try {
			action.run();
		} catch (Throwable throwable) {
			com.lumin.LuminClient.LOGGER.error("Module '{}' failed during a lifecycle callback", name, throwable);
		}
	}

	public JsonObject toJson() {
		JsonObject root = new JsonObject();
		root.addProperty("enabled", enabled);
		root.addProperty("key", keyCode);
		JsonObject settingsJson = new JsonObject();
		for (Setting<?> setting : settings) {
			try {
				settingsJson.add(setting.getName(), setting.toJson());
			} catch (Throwable throwable) {
				com.lumin.LuminClient.LOGGER.warn("Could not serialise setting '{}' of module '{}'", setting.getName(), name, throwable);
			}
		}
		root.add("settings", settingsJson);
		return root;
	}

	public void fromJson(JsonObject root) {
		if (root == null) {
			return;
		}
		if (root.has("key")) {
			keyCode = root.get("key").getAsInt();
		}
		if (root.has("settings") && root.get("settings").isJsonObject()) {
			JsonObject settingsJson = root.getAsJsonObject("settings");
			for (Setting<?> setting : settings) {
				JsonElement element = settingsJson.get(setting.getName());
				if (element != null) {
					try {
						setting.fromJson(element);
					} catch (Throwable throwable) {
						com.lumin.LuminClient.LOGGER.warn("Could not read setting '{}' of module '{}'", setting.getName(), name, throwable);
					}
				}
			}
		}
		if (root.has("enabled")) {
			// Applied without notifications so loading a config does not spam toasts.
			this.enabled = root.get("enabled").getAsBoolean();
			if (this.enabled) {
				enableCount++;
			}
		}
	}

	/** Restores the module to its factory state. */
	public void resetToDefaults() {
		for (Setting<?> setting : settings) {
			setting.reset();
		}
		keyCode = UNBOUND;
		setEnabled(false, true);
	}
}
