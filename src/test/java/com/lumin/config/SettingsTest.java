package com.lumin.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonPrimitive;
import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.ColorSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.config.settings.EnumSetting;
import com.lumin.config.settings.IntSetting;
import com.lumin.config.settings.StringSetting;
import org.junit.jupiter.api.Test;

class SettingsTest {
	@Test
	void doubleSettingClampsAndSnapsToStep() {
		DoubleSetting setting = new DoubleSetting("Range", "", 64.0D, 8.0D, 256.0D, 4.0D, "m");

		setting.setValue(1000.0D);
		assertEquals(256.0D, setting.getValue(), 1.0E-6);

		setting.setValue(-40.0D);
		assertEquals(8.0D, setting.getValue(), 1.0E-6);

		setting.setValue(63.0D);
		assertEquals(64.0D, setting.getValue(), 1.0E-6);
		assertEquals("64m", setting.displayValue());
	}

	@Test
	void doubleSettingFractionRoundTrip() {
		DoubleSetting setting = new DoubleSetting("Speed", "", 50.0D, 0.0D, 100.0D, 1.0D, "%");

		setting.setFraction(0.25D);
		assertEquals(25.0D, setting.getValue(), 1.0E-6);
		assertEquals(0.25D, setting.getFraction(), 1.0E-6);

		setting.setFraction(4.0D);
		assertEquals(100.0D, setting.getValue(), 1.0E-6);
	}

	@Test
	void intSettingRoundTripsThroughJson() {
		IntSetting setting = new IntSetting("CPS", "", 8, 1, 16, "");
		setting.setValue(99);
		assertEquals(16, setting.getValue());

		IntSetting restored = new IntSetting("CPS", "", 8, 1, 16, "");
		restored.fromJson(setting.toJson());
		assertEquals(16, restored.getValue());
	}

	@Test
	void booleanSettingTogglesAndDeserialises() {
		BooleanSetting setting = new BooleanSetting("Glow", "", false);
		setting.toggle();
		assertTrue(setting.getValue());
		assertEquals("ON", setting.displayValue());

		setting.fromJson(new JsonPrimitive(false));
		assertFalse(setting.getValue());
	}

	enum Mode {
		BOX_2D, BOX_3D, OFF
	}

	@Test
	void enumSettingCyclesWithWrapAroundAndParsesCaseInsensitively() {
		EnumSetting<Mode> setting = new EnumSetting<>("Box", "", Mode.BOX_3D);

		setting.cycle(1);
		assertEquals(Mode.OFF, setting.getValue());
		setting.cycle(1);
		assertEquals(Mode.BOX_2D, setting.getValue());
		setting.cycle(-1);
		assertEquals(Mode.OFF, setting.getValue());

		setting.fromJson(new JsonPrimitive("box_3d"));
		assertEquals(Mode.BOX_3D, setting.getValue());
		assertEquals("Box 3d", setting.displayValue());
	}

	@Test
	void colorSettingKeepsAlphaAndExposesChannels() {
		ColorSetting color = new ColorSetting("Outline", "", 0xFF9B7BFF, true);
		assertEquals(0xFF, color.getAlpha());
		assertEquals(0x9B, color.getRed());
		assertEquals(0x7B, color.getGreen());
		assertEquals(0xFF, color.getBlue());

		color.setAlpha(0x80);
		assertEquals(0x80, color.getAlpha());
		assertEquals(0x9B, color.getRed());
		assertEquals(0x809B7BFF, color.getValue());

		assertEquals(0x409B7BFF, color.withOpacity(0.5F));
	}

	@Test
	void colorSettingIgnoresMalformedJson() {
		ColorSetting color = new ColorSetting("Fill", "", 0xFF00FF00, true);
		color.fromJson(new JsonPrimitive("not-a-colour"));
		assertEquals(0xFF00FF00, color.getValue());
	}

	@Test
	void stringSettingIsLengthCappedAndResettable() {
		StringSetting setting = new StringSetting("Filter", "", "", 5);
		setting.setValue("zombie, skeleton");
		assertEquals("zombi", setting.getValue());

		setting.reset();
		assertEquals("", setting.getValue());
	}

	@Test
	void visibilityPredicateControlsGuiRows() {
		BooleanSetting parent = new BooleanSetting("Tracers", "", false);
		DoubleSetting child = new DoubleSetting("Thickness", "", 1.0D, 0.5D, 4.0D, 0.5D, "px");
		child.visibleWhen(parent::getValue);

		assertFalse(child.isVisible());
		parent.toggle();
		assertTrue(child.isVisible());
	}

	@Test
	void resetRestoresFactoryValue() {
		DoubleSetting setting = new DoubleSetting("Range", "", 64.0D, 8.0D, 256.0D, 1.0D, "m");
		setting.setValue(128.0D);
		setting.reset();
		assertEquals(64.0D, setting.getValue(), 1.0E-6);
	}
}
