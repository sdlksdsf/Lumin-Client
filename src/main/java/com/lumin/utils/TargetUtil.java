package com.lumin.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Shared target selection used by the combat modules and combat HUD elements.
 */
public final class TargetUtil {
	private static LivingEntity focused;
	private static LivingEntity lastTarget;
	private static long focusedAt;

	private TargetUtil() {
	}

	/**
	 * Best target inside a cone around the view direction.
	 *
	 * @param range     maximum distance in blocks
	 * @param maxAngle  maximum angle between view and target, in degrees
	 * @param playersOnly skip non-player entities
	 * @param ignoreFriends skip friends
	 */
	public static LivingEntity findTarget(double range, double maxAngle, boolean playersOnly, boolean ignoreFriends) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return null;
		}
		Vec3 eye = mc.player.getEyePosition(1.0F);
		Vec3 look = mc.player.getLookAngle().normalize();
		double minDot = Math.cos(Math.toRadians(maxAngle));

		LivingEntity best = null;
		double bestScore = Double.MAX_VALUE;

		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive()) {
				continue;
			}
			if (playersOnly && !(living instanceof net.minecraft.world.entity.player.Player)) {
				continue;
			}
			if (ignoreFriends && EntityUtil.isFriend(living)) {
				continue;
			}
			Vec3 center = living.position().add(0.0D, living.getBbHeight() * 0.5D, 0.0D);
			Vec3 delta = center.subtract(eye);
			double distance = delta.length();
			if (distance < 1.0E-3D || distance > range) {
				continue;
			}
			double dot = delta.scale(1.0D / distance).dot(look);
			if (dot < minDot) {
				continue;
			}
			// Closer + better centred wins.
			double score = distance * (2.0D - dot);
			if (score < bestScore) {
				bestScore = score;
				best = living;
			}
		}

		focused = best;
		focusedAt = System.currentTimeMillis();
		if (best != null) {
			lastTarget = best;
		}
		return best;
	}

	public static LivingEntity focused() {
		if (System.currentTimeMillis() - focusedAt > 250L) {
			return null;
		}
		return focused;
	}

	public static LivingEntity lastTarget() {
		if (lastTarget != null && !lastTarget.isAlive()) {
			lastTarget = null;
		}
		return lastTarget;
	}

	public static void setLastTarget(LivingEntity entity) {
		lastTarget = entity;
	}

	public static double distanceTo(Entity entity) {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null || entity == null ? 0.0D : mc.player.distanceTo(entity);
	}
}
