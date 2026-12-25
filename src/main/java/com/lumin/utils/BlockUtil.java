package com.lumin.utils;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block classification tables for storage, ore and crystal related ESP.
 */
public final class BlockUtil {
	private BlockUtil() {
	}

	private static final Block[] STORAGE = {
			Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.BARREL, Blocks.ENDER_CHEST,
			Blocks.SHULKER_BOX, Blocks.WHITE_SHULKER_BOX, Blocks.ORANGE_SHULKER_BOX,
			Blocks.MAGENTA_SHULKER_BOX, Blocks.LIGHT_BLUE_SHULKER_BOX, Blocks.YELLOW_SHULKER_BOX,
			Blocks.LIME_SHULKER_BOX, Blocks.PINK_SHULKER_BOX, Blocks.GRAY_SHULKER_BOX,
			Blocks.LIGHT_GRAY_SHULKER_BOX, Blocks.CYAN_SHULKER_BOX, Blocks.PURPLE_SHULKER_BOX,
			Blocks.BLUE_SHULKER_BOX, Blocks.BROWN_SHULKER_BOX, Blocks.GREEN_SHULKER_BOX,
			Blocks.RED_SHULKER_BOX, Blocks.BLACK_SHULKER_BOX,
			Blocks.HOPPER, Blocks.DISPENSER, Blocks.DROPPER, Blocks.FURNACE,
			Blocks.BLAST_FURNACE, Blocks.SMOKER, Blocks.BREWING_STAND
	};

	private static final Block[] ORES = {
			Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
			Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
			Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
			Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE,
			Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
			Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
			Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
			Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE,
			Blocks.ANCIENT_DEBRIS, Blocks.NETHER_QUARTZ_ORE, Blocks.NETHER_GOLD_ORE
	};

	public static boolean isStorage(BlockState state) {
		for (Block block : STORAGE) {
			if (state.is(block)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isOre(BlockState state) {
		for (Block block : ORES) {
			if (state.is(block)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isCrystalBase(BlockState state) {
		return state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK);
	}

	public static String storageName(BlockState state) {
		return state.getBlock().getName().getString();
	}

	public static int storageColor(BlockState state) {
		if (state.is(Blocks.ENDER_CHEST)) {
			return 0xFF9B7BFF;
		}
		if (state.is(Blocks.BARREL)) {
			return 0xFFD9A066;
		}
		if (state.is(Blocks.SHULKER_BOX)) {
			return 0xFFEF7DD8;
		}
		return 0xFFFFC46B;
	}
}
