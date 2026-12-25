package com.lumin.events;

/**
 * Posted at the end of every client tick.
 */
public final class TickEvent {
	public static final TickEvent INSTANCE = new TickEvent();

	private TickEvent() {
	}
}
