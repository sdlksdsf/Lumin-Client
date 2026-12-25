package com.lumin.utils;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * Entity helpers shared by the combat and ESP modules.
 */
public final class EntityUtil {
	private EntityUtil() {
	}

	public static List<Entity> visibleEntities() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return List.of();
		}
		List<Entity> entities = new ArrayList<>();
		for (Entity entity : mc.level.entitiesForRendering()) {
			entities.add(entity);
		}
		return entities;
	}

	public static boolean isLocalPlayer(Entity entity) {
		return entity == Minecraft.getInstance().player;
	}

	public static boolean isFriend(Entity entity) {
		if (!(entity instanceof Player player)) {
			return false;
		}
		return com.lumin.core.FriendManager.get().isFriend(player.getUUID(), player.getGameProfile().getName());
	}

	public static String displayName(Entity entity) {
		return entity.getName().getString();
	}

	public static double distanceTo(Entity entity) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return 0.0D;
		}
		return mc.player.distanceTo(entity);
	}

	public static boolean isHostile(Entity entity) {
		return entity instanceof Enemy;
	}

	public static boolean isItem(Entity entity) {
		return entity instanceof ItemEntity;
	}

	public static boolean isLiving(Entity entity) {
		return entity instanceof LivingEntity;
	}

	public static float healthPercent(LivingEntity living) {
		float max = living.getMaxHealth();
		return max <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, living.getHealth() / max));
	}

	public static String healthText(LivingEntity living) {
		return String.format("%.1f", living.getHealth() + living.getAbsorptionAmount());
	}

	/** Colour used for name tags and health bars. */
	public static int entityColor(Entity entity) {
		if (entity instanceof Player) {
			return isFriend(entity) ? com.lumin.core.Theme.CYAN : 0xFFFF5D7E;
		}
		if (isHostile(entity)) {
			return 0xFFFF9F43;
		}
		if (isItem(entity)) {
			return 0xFFFFD166;
		}
		return 0xFF8CE99A;
	}
}
