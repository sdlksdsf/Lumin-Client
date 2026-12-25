package com.lumin.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lumin.LuminClient;
import com.lumin.core.FriendManager;
import com.lumin.core.Module;
import com.lumin.core.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;

/**
 * JSON configuration with named profiles.
 *
 * <p>Writes are atomic (temp file + move) and every failure is contained: a
 * corrupt profile is backed up instead of being silently overwritten.</p>
 */
public final class ConfigManager {
	private static final ConfigManager INSTANCE = new ConfigManager();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final int SCHEMA_VERSION = 1;
	private static final DateTimeFormatter BACKUP_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneId.systemDefault());

	private final Path root;
	private final Path profilesDir;
	private String activeProfile = "default";
	private long lastSaveMillis;

	private ConfigManager() {
		Path configDir = FabricLoader.getInstance().getConfigDir();
		this.root = configDir.resolve("lumin");
		this.profilesDir = root.resolve("profiles");
	}

	public static ConfigManager get() {
		return INSTANCE;
	}

	public String getActiveProfile() {
		return activeProfile;
	}

	public Path getRoot() {
		return root;
	}

	/** Loads the last used profile, falling back to defaults on failure. */
	public void load() {
		ensureDirectories();
		Path pointer = root.resolve("active_profile.txt");
		if (Files.exists(pointer)) {
			try {
				String saved = Files.readString(pointer, StandardCharsets.UTF_8).trim();
				if (!saved.isEmpty()) {
					activeProfile = sanitiseProfileName(saved);
				}
			} catch (IOException exception) {
				LuminClient.LOGGER.warn("Could not read the active profile pointer", exception);
			}
		}
		if (!loadProfile(activeProfile) && !"default".equals(activeProfile)) {
			activeProfile = "default";
			loadProfile(activeProfile);
		}
	}

	public boolean loadProfile(String name) {
		Path file = profilePath(name);
		if (!Files.exists(file)) {
			return false;
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			JsonElement parsed = JsonParser.parseReader(reader);
			if (!parsed.isJsonObject()) {
				throw new IOException("root element is not an object");
			}
			apply(parsed.getAsJsonObject());
			activeProfile = name;
			writeActiveProfilePointer();
			LuminClient.LOGGER.info("Loaded Lumin profile '{}'", name);
			return true;
		} catch (Throwable throwable) {
			LuminClient.LOGGER.error("Profile '{}' could not be loaded; backing it up and keeping current settings", name, throwable);
			backupCorrupt(file);
			return false;
		}
	}

	public boolean save() {
		return saveProfile(activeProfile);
	}

	public boolean saveProfile(String name) {
		ensureDirectories();
		String profile = sanitiseProfileName(name);
		Path file = profilePath(profile);
		Path temp = file.resolveSibling(file.getFileName() + ".tmp");
		try {
			JsonObject rootObject = new JsonObject();
			rootObject.addProperty("schema", SCHEMA_VERSION);
			rootObject.addProperty("savedAt", Instant.now().toString());

			JsonObject meta = new JsonObject();
			meta.addProperty("client", LuminClient.VERSION);
			meta.addProperty("minecraft", LuminClient.MINECRAFT_TARGET);
			rootObject.add("meta", meta);

			JsonObject modulesObject = new JsonObject();
			for (Module module : ModuleManager.get().getModules()) {
				modulesObject.add(module.getName(), module.toJson());
			}
			rootObject.add("modules", modulesObject);

			JsonObject friends = new JsonObject();
			JsonArray uuids = new JsonArray();
			FriendManager.get().getUuids().forEach(uuid -> uuids.add(uuid.toString()));
			JsonArray names = new JsonArray();
			FriendManager.get().getNames().forEach(names::add);
			friends.add("uuids", uuids);
			friends.add("names", names);
			rootObject.add("friends", friends);

			try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
				GSON.toJson(rootObject, writer);
			}
			Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
			activeProfile = profile;
			writeActiveProfilePointer();
			lastSaveMillis = System.currentTimeMillis();
			return true;
		} catch (Throwable throwable) {
			LuminClient.LOGGER.error("Could not save Lumin profile '{}'", profile, throwable);
			try {
				Files.deleteIfExists(temp);
			} catch (IOException ignored) {
				// nothing else to do
			}
			return false;
		}
	}

	public List<String> availableProfiles() {
		List<String> profiles = new ArrayList<>();
		ensureDirectories();
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(profilesDir, "*.json")) {
			for (Path path : stream) {
				String fileName = path.getFileName().toString();
				profiles.add(fileName.substring(0, fileName.length() - ".json".length()));
			}
		} catch (IOException exception) {
			LuminClient.LOGGER.warn("Could not list Lumin profiles", exception);
		}
		profiles.sort(String.CASE_INSENSITIVE_ORDER);
		return profiles;
	}

	public void resetAll() {
		for (Module module : ModuleManager.get().getModules()) {
			module.resetToDefaults();
		}
		FriendManager.get().clear();
		save();
	}

	private void apply(JsonObject rootObject) {
		JsonElement modulesElement = rootObject.get("modules");
		if (modulesElement != null && modulesElement.isJsonObject()) {
			JsonObject modulesObject = modulesElement.getAsJsonObject();
			for (Module module : ModuleManager.get().getModules()) {
				JsonElement entry = modulesObject.get(module.getName());
				if (entry != null && entry.isJsonObject()) {
					module.fromJson(entry.getAsJsonObject());
				}
			}
		}

		JsonElement friendsElement = rootObject.get("friends");
		if (friendsElement != null && friendsElement.isJsonObject()) {
			FriendManager.get().clear();
			JsonObject friends = friendsElement.getAsJsonObject();
			if (friends.has("uuids") && friends.get("uuids").isJsonArray()) {
				for (JsonElement element : friends.getAsJsonArray("uuids")) {
					try {
						FriendManager.get().add(java.util.UUID.fromString(element.getAsString()), null);
					} catch (IllegalArgumentException ignored) {
						// skip malformed uuid
					}
				}
			}
			if (friends.has("names") && friends.get("names").isJsonArray()) {
				for (JsonElement element : friends.getAsJsonArray("names")) {
					FriendManager.get().add(null, element.getAsString());
				}
			}
		}
	}

	private void backupCorrupt(Path file) {
		try {
			if (!Files.exists(file)) {
				return;
			}
			Path backup = file.resolveSibling(file.getFileName() + ".corrupt-" + BACKUP_STAMP.format(Instant.now()));
			Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
			LuminClient.LOGGER.warn("Backed up unreadable profile to {}", backup);
		} catch (IOException exception) {
			LuminClient.LOGGER.warn("Could not back up unreadable profile", exception);
		}
	}

	private void writeActiveProfilePointer() {
		try {
			Files.writeString(root.resolve("active_profile.txt"), activeProfile, StandardCharsets.UTF_8);
		} catch (IOException exception) {
			LuminClient.LOGGER.warn("Could not persist the active profile", exception);
		}
	}

	private Path profilePath(String name) {
		return profilesDir.resolve(sanitiseProfileName(name) + ".json");
	}

	private void ensureDirectories() {
		try {
			Files.createDirectories(profilesDir);
		} catch (IOException exception) {
			LuminClient.LOGGER.error("Could not create the Lumin configuration directory", exception);
		}
	}

	private static String sanitiseProfileName(String name) {
		if (name == null || name.isBlank()) {
			return "default";
		}
		String cleaned = name.trim().replaceAll("[^a-zA-Z0-9-_ ]", "").replace(' ', '-');
		return cleaned.isEmpty() ? "default" : cleaned;
	}

	public long getLastSaveMillis() {
		return lastSaveMillis;
	}
}
