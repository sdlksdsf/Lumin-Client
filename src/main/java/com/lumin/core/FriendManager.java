package com.lumin.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Tracks friendly players so combat and ESP modules can exclude them.
 */
public final class FriendManager {
	private static final FriendManager INSTANCE = new FriendManager();

	private final Set<UUID> uuids = new LinkedHashSet<>();
	private final Set<String> names = new LinkedHashSet<>();

	private FriendManager() {
	}

	public static FriendManager get() {
		return INSTANCE;
	}

	public boolean isFriend(UUID uuid, String name) {
		return uuid != null && uuids.contains(uuid) || name != null && names.contains(name.toLowerCase());
	}

	public boolean add(UUID uuid, String name) {
		boolean changed = false;
		if (uuid != null) {
			changed |= uuids.add(uuid);
		}
		if (name != null && !name.isBlank()) {
			changed |= names.add(name.toLowerCase());
		}
		return changed;
	}

	public boolean remove(UUID uuid, String name) {
		boolean changed = false;
		if (uuid != null) {
			changed |= uuids.remove(uuid);
		}
		if (name != null) {
			changed |= names.remove(name.toLowerCase());
		}
		return changed;
	}

	public void clear() {
		uuids.clear();
		names.clear();
	}

	public List<UUID> getUuids() {
		return new ArrayList<>(uuids);
	}

	public List<String> getNames() {
		return new ArrayList<>(names);
	}
}
