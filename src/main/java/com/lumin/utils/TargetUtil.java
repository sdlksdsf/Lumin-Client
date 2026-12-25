package com.lumin.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Shared target selection for combat modules and combat HUD elements.
 *
 * <p>Called several times per frame (crosshair, target HUD, reach HUD), so
 * results are cached for the current client tick and the scan itself is
 * allocation-free: only the two eye/look vectors are created per tick.</p>
 */
public final class TargetUtil {
	private static LivingEntity focused;
	private static LivingEntity lastTarget;
	private static long focusedAt;

	private static LivingEntity cacheResult;
	private static int cacheTick = Integer.MIN_VALUE;
	private static double cacheRange;
	private static double cacheAngle;
	private static boolean cachePlayersOnly;
	private static boolean cacheIgnoreFriends;

	private TargetUtil() {
	}

	public static LivingEntity findTarget(double range, double maxAngle, boolean playersOnly, boolean ignoreFriends) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return null;
		}

		int tick = mc.player.tickCount;
		if (tick == cacheTick && range == cacheRange && maxAngle == cacheAngle
				&& playersOnly == cachePlayersOnly && ignoreFriends == cacheIgnoreFriends) {
			return cacheResult;
		}

		Vec3 eye = mc.player.getEyePosition(1.0F);
		Vec3 look = mc.player.getLookAngle();
		double lookX = look.x;
		double lookY = look.y;
		double lookZ = look.z;
		double lookLength = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
		if (lookLength > 1.0E-6D) {
			lookX /= lookLength;
			lookY /= lookLength;
			lookZ /= lookLength;
		}
		double minDot = Math.cos(Math.toRadians(maxAngle));
		double rangeSq = range * range;

		LivingEntity best = null;
		double bestScore = Double.MAX_VALUE;
		int visited = 0;
		int cap = com.lumin.render.RenderBudget.getEntityCap() * 4;

		for (Entity entity : mc.level.entitiesForRendering()) {
			if (++visited > cap) {
				break;
			}
			if (!(entity instanceof LivingEntity living) || living == mc.player || !living.isAlive()) {
				continue;
			}
			if (playersOnly && !(living instanceof net.minecraft.world.entity.player.Player)) {
				continue;
			}
			if (ignoreFriends && EntityUtil.isFriend(living)) {
				continue;
			}

			double dx = living.getX() - eye.x;
			double dy = living.getY() + living.getBbHeight() * 0.5D - eye.y;
			double dz = living.getZ() - eye.z;
			double distanceSq = dx * dx + dy * dy + dz * dz;
			if (distanceSq < 1.0E-6D || distanceSq > rangeSq) {
				continue;
			}

			double distance = Math.sqrt(distanceSq);
			double dot = (dx * lookX + dy * lookY + dz * lookZ) / distance;
			if (dot < minDot) {
				continue;
			}

			double score = distance * (2.0D - dot);
			if (score < bestScore) {
				bestScore = score;
				best = living;
			}
		}

		cacheTick = tick;
		cacheRange = range;
		cacheAngle = maxAngle;
		cachePlayersOnly = playersOnly;
		cacheIgnoreFriends = ignoreFriends;
		cacheResult = best;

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

	/** Forces the next call to recompute (used when a config is loaded). */
	public static void invalidate() {
		cacheTick = Integer.MIN_VALUE;
		cacheResult = null;
	}
}
