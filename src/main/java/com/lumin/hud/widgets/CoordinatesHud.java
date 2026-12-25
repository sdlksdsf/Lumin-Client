package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;

/**
 * Position, facing and dimension readout.
 */
public class CoordinatesHud extends HudModule {
	private String cachedText = "X 0 Y 0 Z 0";
	private String cachedSub = "";
	private int cachedTick = Integer.MIN_VALUE;

	public CoordinatesHud() {
		super("Coordinates", "Player position and facing", Category.HUD);
		setAnchor(0.008F, 0.945F);
	}

	private String facing() {
		if (mc.player == null) {
			return "?";
		}
		float yaw = ((mc.player.getYRot() % 360.0F) + 360.0F) % 360.0F;
		String[] names = {"SOUTH", "SOUTH-WEST", "WEST", "NORTH-WEST", "NORTH", "NORTH-EAST", "EAST", "SOUTH-EAST"};
		return names[Math.round(yaw / 45.0F) % 8];
	}

	private String dimension() {
		if (mc.level == null) {
			return "";
		}
		String key = mc.level.dimension().identifier().getPath();
		return switch (key) {
			case "overworld" -> "Overworld";
			case "the_nether" -> "Nether";
			case "the_end" -> "End";
			default -> key;
		};
	}

	/** Rebuilt once per tick: width() and render() both ask for the same strings. */
	private void refresh() {
		int tick = mc.player == null ? 0 : mc.player.tickCount;
		if (tick == cachedTick) {
			return;
		}
		cachedTick = tick;
		if (mc.player == null) {
			cachedText = "X 0 Y 0 Z 0";
			cachedSub = "";
			return;
		}
		cachedText = String.format("X %d  Y %d  Z %d", (int) Math.floor(mc.player.getX()),
				(int) Math.floor(mc.player.getY()), (int) Math.floor(mc.player.getZ()));
		cachedSub = facing() + "  " + dimension();
	}

	private String text() {
		refresh();
		return cachedText;
	}

	@Override
	public float width() {
		refresh();
		return Math.max(mc.font.width(cachedText), mc.font.width(cachedSub)) + 8.0F;
	}

	@Override
	public float height() {
		return 23.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		Render2D.roundedRect(graphics, x, y, width(), height(), 4.0F, Theme.PANEL);
		Render2D.roundedRect(graphics, x, y, 2.0F, height(), 1.0F, Theme.CYAN);
		Render2D.text(graphics, mc.font, text(), x + 6.0F, y + 3.0F, Theme.TEXT, true);
		Render2D.text(graphics, mc.font, cachedSub, x + 6.0F, y + 12.5F, Theme.TEXT_MUTED, false);
	}
}
