package com.lumin.utils;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block classification by registry id.
 *
 * <p>Working from registry ids (instead of a pile of {@code Blocks.*} constants)
 * keeps the tables stable across renamed or merged blocks and stays correct on
 * non-english clients.</p>
 */
public final class BlockUtil {
	private static final Map<Block, String> ID_CACHE = new HashMap<>();

	private BlockUtil() {
	}

	public static String id(BlockState state) {
		Block block = state.getBlock();
		return ID_CACHE.computeIfAbsent(block, value -> BuiltInRegistries.BLOCK.getKey(value).getPath());
	}

	private static boolean isAny(String id, String... candidates) {
		for (String candidate : candidates) {
			if (id.equals(candidate)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isStorage(BlockState state) {
		String id = id(state);
		if (id.endsWith("shulker_box") || id.endsWith("_shulker_box")) {
			return true;
		}
		return isAny(id, "chest", "trapped_chest", "ender_chest", "barrel", "hopper", "dispenser",
				"dropper", "furnace", "blast_furnace", "smoker", "brewing_stand");
	}

	public static boolean isOre(BlockState state) {
		String id = id(state);
		return id.endsWith("_ore") || id.equals("ancient_debris");
	}

	public static boolean isCrystalBase(BlockState state) {
		String id = id(state);
		return id.equals("obsidian") || id.equals("bedrock");
	}

	public static String storageName(BlockState state) {
		return state.getBlock().getName().getString();
	}

	public static int storageColor(BlockState state) {
		String id = id(state);
		if (id.equals("ender_chest")) {
			return 0xFF9B7BFF;
		}
		if (id.equals("barrel")) {
			return 0xFFD9A066;
		}
		if (id.contains("shulker_box")) {
			return 0xFFEF7DD8;
		}
		if (id.equals("hopper") || id.equals("dispenser") || id.equals("dropper")) {
			return 0xFFB8C0CC;
		}
		return 0xFFFFC46B;
	}
}
