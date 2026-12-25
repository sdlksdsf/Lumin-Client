package com.lumin.hud;

import com.google.gson.JsonObject;
import com.lumin.core.Category;
import com.lumin.core.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A HUD element that can be repositioned with the HUD editor. Positions are
 * stored normalised (0..1) so layouts survive resolution changes.
 */
public abstract class HudModule extends Module {
	private float anchorX = 0.01F;
	private float anchorY = 0.01F;
	private boolean editorVisible = true;

	protected HudModule(String name, String description, Category category) {
		super(name, description, category);
	}

	/** Rendered width in GUI pixels. */
	public abstract float width();

	/** Rendered height in GUI pixels. */
	public abstract float height();

	/** Draws the widget with its top-left corner at (x, y). */
	public abstract void render(GuiGraphicsExtractor graphics, float x, float y, float delta);

	public float getAnchorX() {
		return anchorX;
	}

	public float getAnchorY() {
		return anchorY;
	}

	public void setAnchor(float x, float y) {
		this.anchorX = Math.max(0.0F, Math.min(1.0F, x));
		this.anchorY = Math.max(0.0F, Math.min(1.0F, y));
	}

	public boolean isEditorVisible() {
		return editorVisible;
	}

	public HudModule setEditorVisible(boolean editorVisible) {
		this.editorVisible = editorVisible;
		return this;
	}

	/** HUD widgets are always "enabled" while their module is on. */
	public boolean isRenderable() {
		return isEnabled();
	}

	@Override
	public JsonObject toJson() {
		JsonObject root = super.toJson();
		root.addProperty("anchorX", anchorX);
		root.addProperty("anchorY", anchorY);
		return root;
	}

	@Override
	public void fromJson(JsonObject root) {
		super.fromJson(root);
		if (root != null) {
			if (root.has("anchorX")) {
				anchorX = root.get("anchorX").getAsFloat();
			}
			if (root.has("anchorY")) {
				anchorY = root.get("anchorY").getAsFloat();
			}
		}
	}
}
