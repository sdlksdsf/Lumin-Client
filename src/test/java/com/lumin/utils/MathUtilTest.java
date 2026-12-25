package com.lumin.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MathUtilTest {
	@Test
	void angleDifferenceWrapsAcrossZero() {
		assertEquals(10.0F, MathUtil.angleDifference(175.0F, -175.0F), 1.0E-4F);
		assertEquals(-10.0F, MathUtil.angleDifference(-175.0F, 175.0F), 1.0E-4F);
		assertEquals(90.0F, MathUtil.angleDifference(0.0F, 90.0F), 1.0E-4F);
		assertEquals(0.0F, MathUtil.angleDifference(360.0F, 0.0F), 1.0E-4F);
	}

	@Test
	void clampKeepsValuesInRange() {
		assertEquals(0.0D, MathUtil.clamp(-5.0D), 1.0E-9);
		assertEquals(1.0D, MathUtil.clamp(5.0D), 1.0E-9);
		assertEquals(0.5D, MathUtil.clamp(0.5D), 1.0E-9);
		assertEquals(5, MathUtil.clamp(7, 1, 5));
	}

	@Test
	void smoothingIsFrameRateIndependent() {
		float fast = MathUtil.smoothing(0.05F, 0.1F);
		float slow = MathUtil.smoothing(0.016F, 0.1F);
		assertTrue(fast > slow);
		assertEquals(1.0F, MathUtil.smoothing(1.0F, 0.0F), 1.0E-6F);
	}

	@Test
	void coloursArePackedConsistently() {
		assertEquals(0xFFFF0000, MathUtil.rgb(255, 0, 0));
		assertEquals(0x8000FF00, MathUtil.argb(128, 0, 255, 0));
		assertEquals(0xFF0000FF, MathUtil.rgb(0, 0, 300));
	}

	@Test
	void distanceFormattingKeepsOneDecimal() {
		assertEquals("12.3m", MathUtil.formatDistance(12.34D));
	}
}
