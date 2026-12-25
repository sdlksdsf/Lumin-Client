package com.lumin.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.lumin.config.Setting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * A self-contained client feature.
 *
 * <p>Every module owns its settings, enabled state, keybind and lifecycle. The
 * {@link ModuleManager} drives ticking and makes sure a misbehaving module can
 * never take the whole client down.</p>
 */
public abstract class Module {
	/** Returned when no key is bound. */
	public static final int UNBOUND = -1;

	protected final Minecraft mc = Minecraft.getInstance();

	private final String name;
	private final String description;
	private final Category category;
	private final List<Setting<?>> settings = new ArrayList<>();

	private boolean enabled;
	private KeyMapping keyMapping;
	private boolean listeningForKey;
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

	// ---------------------------------------------------------------------
	// Key bindings (backed by vanilla KeyMappings so they appear in the
	// standard Controls screen and respect vanilla's "no bind while a screen
	// is open" behaviour).
	// ---------------------------------------------------------------------
	public void attachKeyMapping(KeyMapping mapping) {
		this.keyMapping = mapping;
	}

	public KeyMapping getKeyMapping() {
		return keyMapping;
	}

	public int getKeyCode() {
		return keyMapping == null ? UNBOUND : keyMapping.getKey().getValue();
	}

	public void setKeyCode(int keyCode) {
		if (keyMapping != null) {
			keyMapping.setKey(Input.key(keyCode));
		}
	}

	public void clearKeyCode() {
		if (keyMapping != null) {
			keyMapping.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
		}
	}

	public boolean isListeningForKey() {
		return listeningForKey;
	}

	public void setListeningForKey(boolean listeningForKey) {
		this.listeningForKey = listeningForKey;
	}

	// ---------------------------------------------------------------------
	// Lifecycle
	// ---------------------------------------------------------------------
	protected void onEnable() {
	}

	protected void onDisable() {
	}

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
		root.addProperty("key", getKeyCode());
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
			setKeyCode(root.get("key").getAsInt());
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
			// Applied silently so loading a config never spams toasts.
			boolean desired = root.get("enabled").getAsBoolean();
			if (desired) {
				this.enabled = true;
				enableCount++;
			} else {
				this.enabled = false;
			}
		}
	}

	/** Restores the module to its factory state. */
	public void resetToDefaults() {
		for (Setting<?> setting : settings) {
			setting.reset();
		}
		clearKeyCode();
		setEnabled(false, true);
	}
}
