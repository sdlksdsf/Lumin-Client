package com.lumin.macros;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import com.lumin.LuminClient;
import com.lumin.core.ModuleManager;
import com.lumin.utils.ChatUtil;

/**
 * Key-driven macro engine.
 *
 * <p>A macro is a named queue of steps. Supported steps:</p>
 * <ul>
 *     <li>{@code wait:<ticks>} - pause</li>
 *     <li>{@code cmd:<command>} - run a chat command</li>
 *     <li>{@code chat:<text>} - send a chat message</li>
 *     <li>{@code toggle:<module>} - toggle a Lumin module</li>
 *     <li>{@code gui} - open the click GUI</li>
 * </ul>
 */
public final class MacroManager {
	private static final MacroManager INSTANCE = new MacroManager();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	public static final class Macro {
		public String name = "";
		public int keyCode = -1;
		public List<String> steps = new ArrayList<>();
		public transient KeyMapping mapping;
	}

	private record Step(String action, int waitTicks) {
	}

	private final Path file = FabricLoader.getInstance().getConfigDir().resolve("lumin").resolve("macros.json");
	private final List<Macro> macros = new ArrayList<>();
	private final Deque<Step> queue = new ArrayDeque<>();
	private boolean running;

	private MacroManager() {
	}

	public static MacroManager get() {
		return INSTANCE;
	}

	public List<Macro> getMacros() {
		return List.copyOf(macros);
	}

	public Macro byName(String name) {
		return macros.stream().filter(macro -> macro.name.equalsIgnoreCase(name)).findFirst().orElse(null);
	}

	public void load() {
		macros.clear();
		try {
			Files.createDirectories(file.getParent());
			if (Files.exists(file)) {
				try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
					JsonElement parsed = JsonParser.parseReader(reader);
					if (parsed.isJsonArray()) {
						for (JsonElement element : parsed.getAsJsonArray()) {
							JsonObject object = element.getAsJsonObject();
							Macro macro = new Macro();
							macro.name = object.get("name").getAsString();
							macro.keyCode = object.has("key") ? object.get("key").getAsInt() : -1;
							if (object.has("steps")) {
								for (JsonElement step : object.getAsJsonArray("steps")) {
									macro.steps.add(step.getAsString());
								}
							}
							macros.add(macro);
						}
					}
				}
			}
		} catch (Throwable throwable) {
			LuminClient.LOGGER.error("Could not load macros", throwable);
		}
		bindAll();
		save();
	}

	public void save() {
		try {
			Files.createDirectories(file.getParent());
			JsonArray array = new JsonArray();
			for (Macro macro : macros) {
				JsonObject object = new JsonObject();
				object.addProperty("name", macro.name);
				object.addProperty("key", macro.keyCode);
				JsonArray steps = new JsonArray();
				macro.steps.forEach(steps::add);
				object.add("steps", steps);
				array.add(object);
			}
			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				GSON.toJson(array, writer);
			}
		} catch (IOException exception) {
			LuminClient.LOGGER.error("Could not save macros", exception);
		}
	}

	private void bindAll() {
		for (Macro macro : macros) {
			if (macro.mapping != null) {
				continue;
			}
			try {
				String translationKey = "key.lumin.macro." + macro.name.toLowerCase().replace(' ', '_');
				macro.mapping = KeyMappingHelper.registerKeyMapping(new KeyMapping(translationKey,
						InputConstants.Type.KEYBOARD, macro.keyCode, KeyMapping.Category.MISC));
			} catch (Throwable throwable) {
				LuminClient.LOGGER.warn("Could not bind macro '{}'", macro.name, throwable);
			}
		}
	}

	public Macro create(String name) {
		if (byName(name) != null) {
			return null;
		}
		Macro macro = new Macro();
		macro.name = name;
		macros.add(macro);
		bindAll();
		save();
		return macro;
	}

	public boolean remove(String name) {
		boolean removed = macros.removeIf(macro -> macro.name.equalsIgnoreCase(name));
		if (removed) {
			save();
		}
		return removed;
	}

	public void run(String name) {
		Macro macro = byName(name);
		if (macro == null) {
			ChatUtil.error("Unknown macro: " + name);
			return;
		}
		run(macro);
	}

	public void run(Macro macro) {
		queue.clear();
		for (String step : macro.steps) {
			queue.addLast(new Step(step, 0));
		}
		running = !queue.isEmpty();
	}

	public boolean isRunning() {
		return running;
	}

	/** Called every client tick. */
	public void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		for (Macro macro : macros) {
			if (macro.mapping != null && macro.mapping.consumeClick()) {
				run(macro);
			}
		}

		if (!running || queue.isEmpty()) {
			running = false;
			return;
		}

		Step step = queue.peekFirst();
		if (step.waitTicks() > 0) {
			queue.removeFirst();
			queue.addFirst(new Step(step.action(), step.waitTicks() - 1));
			return;
		}
		queue.removeFirst();
		try {
			execute(step.action());
		} catch (Throwable throwable) {
			LuminClient.LOGGER.error("Macro step '{}' failed", step.action(), throwable);
		}
		running = !queue.isEmpty();
	}

	private void execute(String action) {
		Minecraft mc = Minecraft.getInstance();
		if (action.startsWith("wait:")) {
			int ticks = Integer.parseInt(action.substring(5).trim());
			queue.addFirst(new Step("", Math.max(0, ticks)));
			return;
		}
		if (action.startsWith("cmd:")) {
			sendCommand(action.substring(4).trim());
			return;
		}
		if (action.startsWith("chat:")) {
			sendChat(action.substring(5));
			return;
		}
		if (action.startsWith("toggle:")) {
			ModuleManager.get().toggleByName(action.substring(7).trim());
			return;
		}
		if (action.equals("gui")) {
			mc.gui.setScreen(new com.lumin.gui.ClickGuiScreen());
			return;
		}
		if (action.startsWith("/")) {
			sendCommand(action.substring(1));
		}
	}

	private void sendCommand(String command) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.player.connection != null) {
			mc.player.connection.sendCommand(command.startsWith("/") ? command.substring(1) : command);
		}
	}

	private void sendChat(String message) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.player.connection != null) {
			mc.player.connection.sendChat(message);
		}
	}
}
