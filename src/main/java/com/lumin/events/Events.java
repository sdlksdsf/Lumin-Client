package com.lumin.events;

/**
 * Global access point for the client event bus.
 */
public final class Events {
	private static final EventBus BUS = new EventBus();

	private Events() {
	}

	public static EventBus bus() {
		return BUS;
	}

	public static void register(Object listener) {
		BUS.register(listener);
	}

	public static void unregister(Object listener) {
		BUS.unregister(listener);
	}

	public static <T> T post(T event) {
		return BUS.post(event);
	}
}
