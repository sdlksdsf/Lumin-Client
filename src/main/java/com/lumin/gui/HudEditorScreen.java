package com.lumin.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import com.lumin.config.ConfigManager;
import com.lumin.core.Theme;
import com.lumin.hud.HudManager;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;

/**
 * Drag-and-drop editor for every repositionable HUD widget.
 */
public class HudEditorScreen extends Screen {
	private HudModule dragging;
	private double grabOffsetX;
	private double grabOffsetY;

	public HudEditorScreen() {
		super(Component.literal("Lumin HUD Editor"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		Render2D.dim(graphics, this.width, this.height, 0.25F);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		// Faint alignment grid.
		for (int x = 0; x < this.width; x += 20) {
			Render2D.rect(graphics, x, 0, 1, this.height, 0x0AFFFFFF);
		}
		for (int y = 0; y < this.height; y += 20) {
			Render2D.rect(graphics, 0, y, this.width, 1, 0x0AFFFFFF);
		}

		HudManager.get().renderEditor(graphics, this.width, this.height, dragging);

		Render2D.roundedRect(graphics, 8.0F, 8.0F, 250.0F, 46.0F, 5.0F, Theme.PANEL);
		Render2D.roundedRect(graphics, 8.0F, 8.0F, 2.0F, 46.0F, 1.0F, Theme.ACCENT);
		Render2D.text(graphics, this.font, "HUD Editor", 16.0F, 12.0F, Theme.TEXT, true);
		Render2D.text(graphics, this.font, "Drag widgets \u2022 arrows nudge \u2022 Shift = 5px \u2022 ESC saves",
				16.0F, 23.0F, Theme.TEXT_MUTED, false);
		Render2D.text(graphics, this.font, "Widgets snap to the screen edges", 16.0F, 33.0F, Theme.TEXT_MUTED, false);
		Render2D.text(graphics, this.font, "Right-click a widget to hide it from the editor", 16.0F, 43.0F, Theme.TEXT_MUTED, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = GuiInput.mouseX(event);
		double mouseY = GuiInput.mouseY(event);
		HudModule hit = HudManager.get().hitTest(mouseX, mouseY, this.width, this.height);
		if (hit != null) {
			if (GuiInput.isRightClick(event)) {
				hit.setEditorVisible(false);
				return true;
			}
			dragging = hit;
			float x = hit.getAnchorX() * Math.max(0.0F, this.width - hit.width());
			float y = hit.getAnchorY() * Math.max(0.0F, this.height - hit.height());
			grabOffsetX = mouseX - x;
			grabOffsetY = mouseY - y;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			ConfigManager.get().save();
		}
		dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (dragging != null) {
			moveTo(dragging, GuiInput.mouseX(event) - grabOffsetX, GuiInput.mouseY(event) - grabOffsetY);
			return true;
		}
		return super.mouseDragged(event, deltaX, deltaY);
	}

	private void moveTo(HudModule widget, double x, double y) {
		float maxX = Math.max(1.0F, this.width - widget.width());
		float maxY = Math.max(1.0F, this.height - widget.height());
		// Edge snapping.
		if (x < 6.0D) {
			x = 0.0D;
		} else if (x > maxX - 6.0D) {
			x = maxX;
		}
		if (y < 6.0D) {
			y = 0.0D;
		} else if (y > maxY - 6.0D) {
			y = maxY;
		}
		widget.setAnchor((float) (x / maxX), (float) (y / maxY));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = GuiInput.key(event);
		if (key == 256) {
			onClose();
			return true;
		}
		if (dragging != null) {
			float step = 1.0F / Math.max(1.0F, this.width);
			float stepY = 1.0F / Math.max(1.0F, this.height);
			boolean shift = false;
			float multiplier = shift ? 5.0F : 1.0F;
			switch (key) {
				case 263 -> dragging.setAnchor(dragging.getAnchorX() - step * multiplier, dragging.getAnchorY());
				case 262 -> dragging.setAnchor(dragging.getAnchorX() + step * multiplier, dragging.getAnchorY());
				case 265 -> dragging.setAnchor(dragging.getAnchorX(), dragging.getAnchorY() - stepY * multiplier);
				case 264 -> dragging.setAnchor(dragging.getAnchorX(), dragging.getAnchorY() + stepY * multiplier);
				default -> {
					return super.keyPressed(event);
				}
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		ConfigManager.get().save();
		super.onClose();
	}
}
