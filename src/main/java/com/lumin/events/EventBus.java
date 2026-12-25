package com.lumin.events;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.lumin.LuminClient;

/**
 * Minimal, allocation-light event bus. Exact event class matching keeps
 * dispatch predictable and fast; handlers are invoked defensively so one bad
 * subscriber cannot break the rest of the chain.
 */
public final class EventBus {
	private record Listener(Object target, Method method) {
	}

	private final Map<Class<?>, List<Listener>> listeners = new HashMap<>();

	public void register(Object target) {
		for (Method method : target.getClass().getDeclaredMethods()) {
			if (!method.isAnnotationPresent(EventHandler.class)) {
				continue;
			}
			Class<?>[] parameters = method.getParameterTypes();
			if (parameters.length != 1) {
				LuminClient.LOGGER.warn("Ignoring @EventHandler {} on {}: expected exactly one parameter",
						method.getName(), target.getClass().getSimpleName());
				continue;
			}
			method.setAccessible(true);
			listeners.computeIfAbsent(parameters[0], key -> new ArrayList<>()).add(new Listener(target, method));
		}
	}

	public void unregister(Object target) {
		for (List<Listener> bucket : listeners.values()) {
			bucket.removeIf(listener -> listener.target() == target);
		}
	}

	public <T> T post(T event) {
		List<Listener> bucket = listeners.get(event.getClass());
		if (bucket == null) {
			return event;
		}
		for (Listener listener : List.copyOf(bucket)) {
			try {
				listener.method().invoke(listener.target(), event);
			} catch (Throwable throwable) {
				LuminClient.LOGGER.error("Event handler {} failed for {}", listener.method().getName(), event.getClass().getSimpleName(), throwable);
			}
		}
		return event;
	}
}
