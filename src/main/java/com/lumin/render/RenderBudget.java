package com.lumin.render;

/**
 * Hard per-frame budget for overlay drawing.
 *
 * <p>ESP can be pointed at hundreds of entities; without a ceiling a busy world
 * can stall the HUD pass. Every overlay primitive charges this budget, and once
 * it is spent the rest of the frame simply renders nothing instead of dropping
 * frames.</p>
 */
public final class RenderBudget {
	private static int used;
	private static int limit = 8_000;
	private static int entityCap = 128;
	private static int scanSlice = 1_200;
	private static boolean exhausted;

	private RenderBudget() {
	}

	/** Called once at the start of every overlay pass. */
	public static void beginFrame() {
		used = 0;
		exhausted = false;
	}

	public static void setLimit(int newLimit) {
		limit = Math.max(500, newLimit);
	}

	public static int getLimit() {
		return limit;
	}

	public static void setEntityCap(int cap) {
		entityCap = Math.max(8, cap);
	}

	public static int getEntityCap() {
		return entityCap;
	}

	/** Block lookups performed per tick by incremental world scanners. */
	public static void setScanSlice(int slice) {
		scanSlice = Math.max(128, Math.min(8_000, slice));
	}

	public static int getScanSlice() {
		return scanSlice;
	}

	public static int used() {
		return used;
	}

	public static boolean isExhausted() {
		return exhausted;
	}

	/**
	 * Charges {@code cost} primitives to this frame.
	 *
	 * @return false when the budget is spent (callers must stop drawing)
	 */
	public static boolean take(int cost) {
		if (exhausted) {
			return false;
		}
		if (used + cost > limit) {
			exhausted = true;
			return false;
		}
		used += cost;
		return true;
	}
}
