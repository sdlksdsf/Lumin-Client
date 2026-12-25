package com.lumin.utils;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/**
 * Lightweight toast queue rendered by the HUD.
 */
public final class Notifications {
	public enum Kind {
		INFO(com.lumin.core.Theme.ACCENT),
		SUCCESS(com.lumin.core.Theme.SUCCESS),
		WARN(com.lumin.core.Theme.WARNING),
		ERROR(com.lumin.core.Theme.DANGER);

		public final int color;

		Kind(int color) {
			this.color = color;
		}
	}

	public static final class Toast {
		public final String title;
		public final String subtitle;
		public final Kind kind;
		public final long createdMillis;

		Toast(String title, String subtitle, Kind kind) {
			this.title = title;
			this.subtitle = subtitle;
			this.kind = kind;
			this.createdMillis = System.currentTimeMillis();
		}

		public float ageSeconds() {
			return (System.currentTimeMillis() - createdMillis) / 1000.0F;
		}
	}

	private static final Deque<Toast> TOASTS = new ArrayDeque<>();
	private static final int MAX = 5;

	private Notifications() {
	}

	public static void push(String title, String subtitle, Kind kind) {
		TOASTS.addLast(new Toast(title, subtitle == null ? "" : subtitle, kind));
		while (TOASTS.size() > MAX) {
			TOASTS.removeFirst();
		}
	}

	public static void info(String title) {
		push(title, "", Kind.INFO);
	}

	public static void success(String title) {
		push(title, "", Kind.SUCCESS);
	}

	public static void warn(String title, String subtitle) {
		push(title, subtitle, Kind.WARN);
	}

	public static void error(String title, String subtitle) {
		push(title, subtitle, Kind.ERROR);
	}

	/** Returns the toasts that are still visible, oldest first. */
	public static java.util.List<Toast> active() {
		long now = System.currentTimeMillis();
		Iterator<Toast> iterator = TOASTS.iterator();
		while (iterator.hasNext()) {
			if (now - iterator.next().createdMillis > 4_000L) {
				iterator.remove();
			}
		}
		return java.util.List.copyOf(TOASTS);
	}
}
