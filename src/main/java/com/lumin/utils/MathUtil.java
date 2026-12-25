package com.lumin.utils;

public final class MathUtil {
	private MathUtil() {
	}

	public static double lerp(double from, double to, double t) {
		return from + (to - from) * clamp(t);
	}

	public static float lerp(float from, float to, float t) {
		return from + (to - from) * clamp(t);
	}

	public static double clamp(double value) {
		return Math.max(0.0D, Math.min(1.0D, value));
	}

	public static float clamp(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	public static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}

	public static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	/** Shortest signed angular difference in degrees, in (-180, 180]. */
	public static float angleDifference(float from, float to) {
		float difference = (to - from) % 360.0F;
		if (difference > 180.0F) {
			difference -= 360.0F;
		} else if (difference < -180.0F) {
			difference += 360.0F;
		}
		return difference;
	}

	/** Frame-rate independent smoothing factor. */
	public static float smoothing(float deltaSeconds, float halfLifeSeconds) {
		if (halfLifeSeconds <= 0.0F) {
			return 1.0F;
		}
		return (float) (1.0D - Math.pow(0.5D, deltaSeconds / halfLifeSeconds));
	}

	public static String formatDistance(double distance) {
		return String.format("%.1fm", distance);
	}

	public static String formatNumber(double value, int decimals) {
		return String.format("%." + decimals + "f", value);
	}

	public static int rgb(int red, int green, int blue) {
		return 0xFF000000 | (clamp(red, 0, 255) << 16) | (clamp(green, 0, 255) << 8) | clamp(blue, 0, 255);
	}

	public static int argb(int alpha, int red, int green, int blue) {
		return (clamp(alpha, 0, 255) << 24) | (clamp(red, 0, 255) << 16) | (clamp(green, 0, 255) << 8) | clamp(blue, 0, 255);
	}
}
