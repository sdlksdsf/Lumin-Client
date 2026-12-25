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
import com.lumin.utils.Notifications;

/**
 * Drag-and-drop HUD editor.
 *
 * <p>Shows a guide grid, live widget bounds with name chips, snap guides for the
 * screen centre and edges, and a toolbar with the layout actions. Arrows nudge
 * the selected widget (Shift = 5 px), right-click hides one, R resets.</p>
 */
public class HudEditorScreen extends Screen {
	private static final float GRID = 24.0F;
	private static final float TOOLBAR_HEIGHT = 26.0F;

	private HudModule dragging;
	private HudModule highlighted;
	private double grabOffsetX;
	private double grabOffsetY;
	private boolean snappedX;
	private boolean snappedY;

	public HudEditorScreen() {
		super(Component.literal("Lumin HUD Editor"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		Render2D.dim(graphics, this.width, this.height, 0.42F);
		Render2D.fadeV(graphics, 0.0F, 0.0F, this.width, this.height * 0.45F,
				Theme.withAlpha(Theme.ACCENT_DEEP, 0.22F), 0x00000000);
		Render2D.fadeV(graphics, 0.0F, this.height * 0.55F, this.width, this.height * 0.45F,
				0x00000000, Theme.withAlpha(Theme.CYAN_DEEP, 0.18F));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		drawGrid(graphics);

		highlighted = HudManager.get().hitTest(mouseX, mouseY, this.width, this.height);
		HudModule active = dragging != null ? dragging : highlighted;
		HudManager.get().renderEditor(graphics, this.width, this.height, active);

		if (dragging != null) {
			if (snappedX) {
				Render2D.rect(graphics, this.width / 2.0F - 0.5F, 0.0F, 1.0F, this.height,
						Theme.withAlpha(Theme.CYAN, 0.55F));
			}
			if (snappedY) {
				Render2D.rect(graphics, 0.0F, this.height / 2.0F - 0.5F, this.width, 1.0F,
						Theme.withAlpha(Theme.CYAN, 0.55F));
			}
		}

		drawHeaderCard(graphics, active);
		drawToolbar(graphics, mouseX, mouseY);
	}

	private void drawGrid(GuiGraphicsExtractor graphics) {
		for (float x = 0; x < this.width; x += GRID) {
			boolean major = Math.abs(x % (GRID * 5.0F)) < 0.5F;
			Render2D.rect(graphics, x, 0, 1, this.height, major ? 0x14FFFFFF : 0x08FFFFFF);
		}
		for (float y = 0; y < this.height; y += GRID) {
			boolean major = Math.abs(y % (GRID * 5.0F)) < 0.5F;
			Render2D.rect(graphics, 0, y, this.width, 1, major ? 0x14FFFFFF : 0x08FFFFFF);
		}
		// Safe margins.
		Render2D.rect(graphics, 8.0F, 0.0F, 1.0F, this.height, Theme.withAlpha(Theme.ACCENT, 0.18F));
		Render2D.rect(graphics, this.width - 9.0F, 0.0F, 1.0F, this.height, Theme.withAlpha(Theme.ACCENT, 0.18F));
		Render2D.rect(graphics, 0.0F, 8.0F, this.width, 1.0F, Theme.withAlpha(Theme.ACCENT, 0.18F));
		Render2D.rect(graphics, 0.0F, this.height - 34.0F, this.width, 1.0F, Theme.withAlpha(Theme.ACCENT, 0.18F));
	}

	private void drawHeaderCard(GuiGraphicsExtractor graphics, HudModule active) {
		float width = 268.0F;
		float height = active == null ? 54.0F : 66.0F;
		float x = 10.0F;
		float y = 10.0F;

		UiKit.window(graphics, x, y, width, height, 7.0F);
		Render2D.text(graphics, this.font, "HUD EDITOR", x + 10.0F, y + 8.0F, Theme.TEXT, true);
		Render2D.textRight(graphics, this.font, "Right Shift \u2022 Done", x + width - 10.0F, y + 8.0F, Theme.TEXT_MUTED, false);
		Render2D.text(graphics, this.font, "Drag to move \u2022 arrows nudge \u2022 Shift = 5px", x + 10.0F, y + 21.0F,
				Theme.TEXT_MUTED, false);
		Render2D.text(graphics, this.font, "Right-click hides \u2022 R resets the layout", x + 10.0F, y + 31.0F,
				Theme.TEXT_MUTED, false);

		if (active != null) {
			Render2D.rect(graphics, x + 8.0F, y + 41.0F, width - 16.0F, 1.0F, Theme.DIVIDER);
			Render2D.text(graphics, this.font, active.getName(), x + 10.0F, y + 47.0F, Theme.ACCENT_SOFT, true);
			float widgetX = active.getAnchorX() * Math.max(0.0F, this.width - active.width());
			float widgetY = active.getAnchorY() * Math.max(0.0F, this.height - active.height());
			String position = (int) widgetX + ", " + (int) widgetY
					+ "   " + Math.round(active.getAnchorX() * 100.0F) + "% / "
					+ Math.round(active.getAnchorY() * 100.0F) + "%";
			Render2D.textRight(graphics, this.font, position, x + width - 10.0F, y + 47.0F, Theme.TEXT_DIM, false);
		}
	}

	private void drawToolbar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		float width = 320.0F;
		float x = (this.width - width) / 2.0F;
		float y = this.height - TOOLBAR_HEIGHT - 6.0F;

		UiKit.window(graphics, x, y, width, TOOLBAR_HEIGHT, 7.0F);
		Render2D.text(graphics, this.font, "Widgets", x + 10.0F, y + 9.0F, Theme.TEXT_MUTED, false);

		float buttonWidth = 62.0F;
		float buttonHeight = 16.0F;
		float buttonY = y + (TOOLBAR_HEIGHT - buttonHeight) / 2.0F;
		float right = x + width - 8.0F;

		UiKit.button(graphics, this.font, right - buttonWidth, buttonY, buttonWidth, buttonHeight, "Done",
				UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight), Theme.SUCCESS);
		right -= buttonWidth + 6.0F;
		UiKit.button(graphics, this.font, right - buttonWidth, buttonY, buttonWidth, buttonHeight, "Reset",
				UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight), Theme.WARNING);
		right -= buttonWidth + 6.0F;
		UiKit.button(graphics, this.font, right - buttonWidth, buttonY, buttonWidth, buttonHeight, "Save",
				UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight), Theme.ACCENT);

		int visible = 0;
		for (HudModule widget : HudManager.get().getWidgets()) {
			if (widget.isEditorVisible()) {
				visible++;
			}
		}
		Render2D.text(graphics, this.font, visible + " shown", x + width - buttonWidth * 3 - 30.0F, y + 9.0F,
				Theme.TEXT_MUTED, false);
	}

	// ------------------------------------------------------------------
	// Input
	// ------------------------------------------------------------------
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = GuiInput.mouseX(event);
		double mouseY = GuiInput.mouseY(event);

		float width = 320.0F;
		float toolbarX = (this.width - width) / 2.0F;
		float toolbarY = this.height - TOOLBAR_HEIGHT - 6.0F;
		float buttonWidth = 62.0F;
		float buttonHeight = 16.0F;
		float buttonY = toolbarY + (TOOLBAR_HEIGHT - buttonHeight) / 2.0F;
		float right = toolbarX + width - 8.0F;

		if (UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight)) {
			onClose();
			return true;
		}
		right -= buttonWidth + 6.0F;
		if (UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight)) {
			resetLayout();
			return true;
		}
		right -= buttonWidth + 6.0F;
		if (UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight)) {
			ConfigManager.get().save();
			Notifications.success("Layout saved");
			return true;
		}

		HudModule hit = HudManager.get().hitTest(mouseX, mouseY, this.width, this.height);
		if (hit != null) {
			if (GuiInput.isRightClick(event)) {
				hit.setEditorVisible(false);
				Notifications.info(hit.getName() + " hidden");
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

	private void resetLayout() {
		for (HudModule widget : HudManager.get().getWidgets()) {
			widget.setEditorVisible(true);
		}
		ConfigManager.get().resetAll();
		Notifications.warn("Layout reset", "Widgets restored to defaults");
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			ConfigManager.get().save();
		}
		dragging = null;
		snappedX = false;
		snappedY = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (dragging != null) {
			moveTo(dragging, GuiInput.mouseX(event) - grabOffsetX, GuiInput.mouseY(event) - grabOffsetY, !hasShift());
			return true;
		}
		return super.mouseDragged(event, deltaX, deltaY);
	}

	private boolean hasShift() {
		try {
			return this.minecraft != null && this.minecraft.hasShiftDown();
		} catch (Throwable throwable) {
			return false;
		}
	}

	private void moveTo(HudModule widget, double x, double y, boolean gridSnap) {
		float maxX = Math.max(1.0F, this.width - widget.width());
		float maxY = Math.max(1.0F, this.height - widget.height());

		snappedX = false;
		snappedY = false;
		// Edge snapping.
		if (x < 8.0D) {
			x = 0.0D;
		} else if (x > maxX - 8.0D) {
			x = maxX;
		} else if (gridSnap) {
			x = Math.round(x / GRID) * GRID;
		}
		if (y < 8.0D) {
			y = 0.0D;
		} else if (y > maxY - 8.0D) {
			y = maxY;
		} else if (gridSnap) {
			y = Math.round(y / GRID) * GRID;
		}

		// Centre guides take priority over grid snapping.
		float centreX = this.width / 2.0F;
		float centreY = this.height / 2.0F;
		if (Math.abs(x + widget.width() / 2.0F - centreX) < 4.0F) {
			x = centreX - widget.width() / 2.0F;
			snappedX = true;
		}
		if (Math.abs(y + widget.height() / 2.0F - centreY) < 4.0F) {
			y = centreY - widget.height() / 2.0F;
			snappedY = true;
		}

		x = Math.max(0.0D, Math.min(maxX, x));
		y = Math.max(0.0D, Math.min(maxY, y));
		widget.setAnchor((float) (x / maxX), (float) (y / maxY));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = GuiInput.key(event);
		if (key == 256) {
			onClose();
			return true;
		}
		if (key == 82) {
			resetLayout();
			return true;
		}
		HudModule target = dragging != null ? dragging : highlighted;
		if (target != null && key >= 262 && key <= 265) {
			float stepX = (hasShift() ? 5.0F : 1.0F) / Math.max(1.0F, this.width);
			float stepY = (hasShift() ? 5.0F : 1.0F) / Math.max(1.0F, this.height);
			float anchorX = target.getAnchorX();
			float anchorY = target.getAnchorY();
			switch (key) {
				case 263 -> target.setAnchor(anchorX - stepX, anchorY);
				case 262 -> target.setAnchor(anchorX + stepX, anchorY);
				case 265 -> target.setAnchor(anchorX, anchorY - stepY);
				default -> target.setAnchor(anchorX, anchorY + stepY);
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
