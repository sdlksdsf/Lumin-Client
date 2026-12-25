package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;

/**
 * WASD / jump / sneak / mouse keystroke display.
 */
public class KeystrokesHud extends HudModule {
	private static final int KEY = 14;

	public KeystrokesHud() {
		super("Keystrokes", "On-screen WASD and mouse input display", Category.HUD);
		setAnchor(0.03F, 0.72F);
	}

	@Override
	public float width() {
		return KEY * 3.0F + 4.0F;
	}

	@Override
	public float height() {
		return (KEY + 2.0F) * 3.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		key(graphics, x + KEY + 2.0F, y, "W", mc.options.keyUp.isDown());
		key(graphics, x, y + KEY + 2.0F, "A", mc.options.keyLeft.isDown());
		key(graphics, x + KEY + 2.0F, y + KEY + 2.0F, "S", mc.options.keyDown.isDown());
		key(graphics, x + (KEY + 2.0F) * 2.0F, y + KEY + 2.0F, "D", mc.options.keyRight.isDown());

		float rowY = y + (KEY + 2.0F) * 2.0F;
		float half = (width() - 2.0F) / 2.0F;
		keyWide(graphics, x, rowY, half, "LMB", mc.options.keyAttack.isDown());
		keyWide(graphics, x + half + 2.0F, rowY, half, "RMB", mc.options.keyUse.isDown());
	}

	private void key(GuiGraphicsExtractor graphics, float x, float y, String label, boolean down) {
		keyWide(graphics, x, y, KEY, label, down);
	}

	private void keyWide(GuiGraphicsExtractor graphics, float x, float y, float width, String label, boolean down) {
		int background = down ? Render2D.scaleAlpha(Theme.ACCENT, 0.75F) : Theme.PANEL;
		Render2D.roundedRect(graphics, x, y, width, KEY, 3.0F, background);
		if (down) {
			Render2D.outline(graphics, x, y, width, KEY, Theme.ACCENT_SOFT, 1.0F);
		}
		Render2D.textCentered(graphics, mc.font, label, x + width / 2.0F, y + 3.0F, down ? 0xFFFFFFFF : Theme.TEXT_DIM, true);
	}
}
