package com.lumin.modules.esp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.AABB;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.ColorSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.config.settings.EnumSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.hud.WorldOverlay;
import com.lumin.render.EspRenderer;
import com.lumin.render.Render2D;

/**
 * Shared plumbing for every ESP module: range, box style, colours, tracers.
 */
public abstract class EspModule extends Module implements WorldOverlay {
	public enum BoxMode {
		BOX_2D,
		BOX_3D,
		BOTH,
		OFF
	}

	public enum TracerOrigin {
		CROSSHAIR,
		BOTTOM
	}

	protected final DoubleSetting range;
	protected final EnumSetting<BoxMode> boxMode;
	protected final ColorSetting fillColor;
	protected final ColorSetting outlineColor;
	protected final DoubleSetting thickness;
	protected final BooleanSetting glow;
	protected final DoubleSetting glowSpread;
	protected final BooleanSetting tracers;
	protected final EnumSetting<TracerOrigin> tracerOrigin;
	protected final ColorSetting tracerColor;

	protected EspModule(String name, String description, Category category, int fill, int outline) {
		super(name, description, category);
		this.range = add(new DoubleSetting("Range", "Maximum render distance in blocks", 64.0D, 8.0D, 256.0D, 1.0D, "m"));
		this.boxMode = add(new EnumSetting<>("Box", "Box rendering style", BoxMode.BOX_3D));
		this.fillColor = add(new ColorSetting("Fill", "Box fill colour", fill, true));
		this.outlineColor = add(new ColorSetting("Outline", "Box outline colour", outline, true));
		this.thickness = add(new DoubleSetting("Thickness", "Outline thickness in pixels", 1.5D, 0.5D, 4.0D, 0.5D, "px"));
		this.glow = add(new BooleanSetting("Glow", "Soft halo around the box", false));
		this.glowSpread = add(new DoubleSetting("Glow Spread", "Halo size in pixels", 3.0D, 1.0D, 8.0D, 1.0D, "px"));
		this.glowSpread.visibleWhen(glow::getValue);
		this.tracers = add(new BooleanSetting("Tracers", "Draw a line from the screen centre to the target", false));
		this.tracerOrigin = add(new EnumSetting<>("Tracer Origin", "Where tracers start", TracerOrigin.BOTTOM));
		this.tracerOrigin.visibleWhen(tracers::getValue);
		this.tracerColor = add(new ColorSetting("Tracer Colour", "Tracer line colour", outline, true));
		this.tracerColor.visibleWhen(tracers::getValue);
	}

	protected boolean inRange(double distanceSq) {
		double rangeValue = range.getValue();
		return distanceSq <= rangeValue * rangeValue;
	}

	protected void drawBox(GuiGraphicsExtractor graphics, AABB box, int fill, int outline) {
		if (glow.getValue()) {
			EspRenderer.glow(graphics, box, outline, glowSpread.getValue().floatValue());
		}
		switch (boxMode.getValue()) {
			case BOX_2D -> EspRenderer.box2D(graphics, box, fill, outline, thickness.getValue().floatValue());
			case BOX_3D -> EspRenderer.box3D(graphics, box, fill, outline, thickness.getValue().floatValue());
			case BOTH -> {
				EspRenderer.box3D(graphics, box, fill, outline, thickness.getValue().floatValue());
				EspRenderer.box2D(graphics, box, 0x00000000, outline, thickness.getValue().floatValue());
			}
			case OFF -> {
			}
		}
	}

	protected void drawTracer(GuiGraphicsExtractor graphics, double x, double y, double z, int color) {
		if (!tracers.getValue()) {
			return;
		}
		float originX = graphics.guiWidth() / 2.0F;
		float originY = tracerOrigin.getValue() == TracerOrigin.CROSSHAIR
				? graphics.guiHeight() / 2.0F
				: graphics.guiHeight() - 40.0F;
		EspRenderer.tracer(graphics, x, y, z, originX, originY, color, 1.0F);
	}

	protected void tag(GuiGraphicsExtractor graphics, String text, double x, double y, double z, int color) {
		EspRenderer.tag(graphics, mc.font, text, x, y, z, color, 0x90000000, 1.0F);
	}

	protected int dimFill() {
		return fillColor.withOpacity(0.35F);
	}

	protected int outline() {
		return outlineColor.getValue();
	}

	protected void drawLabel(GuiGraphicsExtractor graphics, String text, float x, float y, int color) {
		Render2D.text(graphics, mc.font, text, x, y, color, true);
	}
}
