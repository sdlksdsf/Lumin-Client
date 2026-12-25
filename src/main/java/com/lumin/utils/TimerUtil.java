package com.lumin.utils;

/** Milliseconds stopwatch used by throttled modules. */
public final class TimerUtil {
	private long lastMillis = System.currentTimeMillis();

	public void reset() {
		lastMillis = System.currentTimeMillis();
	}

	public long elapsed() {
		return System.currentTimeMillis() - lastMillis;
	}

	public boolean hasElapsed(long millis) {
		if (elapsed() >= millis) {
			reset();
			return true;
		}
		return false;
	}

	public boolean peek(long millis) {
		return elapsed() >= millis;
	}
}
