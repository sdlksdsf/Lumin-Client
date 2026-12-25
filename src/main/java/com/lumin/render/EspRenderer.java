package com.lumin.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.AABB;

import com.lumin.core.Theme;

/**
 * World-space ESP drawing on top of the {@link Camera} projection.
 *
 * <p>Design constraints, in order of importance:</p>
 * <ol>
 *     <li><b>Never stall the frame.</b> Every primitive charges a
 *     {@link RenderBudget}; a box is ~13 draw calls and a line is exactly one.</li>
 *     <li><b>No per-pixel rasterisation.</b> Boxes are drawn as a single silhouette
 *     fill plus twelve projected edges instead of scanline-filled faces.</li>
 *     <li><b>No per-frame allocation.</b> Projection, corner and buffer state is
 *     reused across frames and entities.</li>
 * </ol>
 */
public final class EspRenderer {
	private static final Camera.ProjectedPoint POINT = new Camera.ProjectedPoint();
	private static final Camera.ProjectedPoint[] POINTS = new Camera.ProjectedPoint[8];
	private static final double[][] CORNERS = new double[8][3];
	private static final double[][] SCREEN = new double[8][3];
	private static final boolean[] VISIBLE = new boolean[8];
	private static final double[] SILHOUETTE = new double[4];
	private static final double[] TMP_SILHOUETTE = new double[4];

	static {
		for (int i = 0; i < POINTS.length; i++) {
			POINTS[i] = new Camera.ProjectedPoint();
		}
	}

	private EspRenderer() {
	}

	public static Camera camera() {
		return Camera.get();
	}

	/** Projects a world point into the shared holder; check {@code visible} first. */
	public static Camera.ProjectedPoint project(double x, double y, double z) {
		return camera().project(x, y, z, POINT);
	}

	/**
	 * Screen-space silhouette of an AABB as {minX, minY, maxX, maxY} written into
	 * {@code out}, or {@code null} when the box is entirely behind the camera.
	 */
	public static double[] silhouetteInto(AABB box, double[] out) {
		double minX = Double.MAX_VALUE;
		double minY = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE;
		double maxY = -Double.MAX_VALUE;
		boolean any = false;
		for (int i = 0; i < 8; i++) {
			double x = (i & 1) == 0 ? box.minX : box.maxX;
			double y = (i & 2) == 0 ? box.minY : box.maxY;
			double z = (i & 4) == 0 ? box.minZ : box.maxZ;
			Camera.ProjectedPoint point = camera().project(x, y, z, POINTS[i]);
			if (!point.visible) {
				continue;
			}
			any = true;
			minX = Math.min(minX, point.x);
			minY = Math.min(minY, point.y);
			maxX = Math.max(maxX, point.x);
			maxY = Math.max(maxY, point.y);
		}
		if (!any) {
			return null;
		}
		out[0] = minX;
		out[1] = minY;
		out[2] = maxX;
		out[3] = maxY;
		return out;
	}

	/** Axis aligned 2D box (silhouette) with outline: 5 draw calls. */
	public static boolean box2D(GuiGraphicsExtractor graphics, AABB box, int fillColor, int outlineColor, float thickness) {
		if (!RenderBudget.take(6)) {
			return false;
		}
		double[] bounds = silhouetteInto(box, SILHOUETTE);
		if (bounds == null) {
			return false;
		}
		float width = (float) (bounds[2] - bounds[0]);
		float height = (float) (bounds[3] - bounds[1]);
		Render2D.rect(graphics, (float) bounds[0], (float) bounds[1], width, height, fillColor);
		Render2D.outline(graphics, (float) bounds[0], (float) bounds[1], width, height, outlineColor, thickness);
		return true;
	}

	/**
	 * Perspective box: one silhouette fill plus the twelve projected edges.
	 *
	 * <p>Edges are drawn only when both endpoints are in front of the camera, so a
	 * box that is half behind you degrades instead of producing garbage geometry.</p>
	 */
	public static void box3D(GuiGraphicsExtractor graphics, AABB box, int fillColor, int outlineColor, float thickness) {
		if (!RenderBudget.take(20)) {
			return;
		}
		prepareCorners(box);
		int visibleCount = 0;
		double minX = Double.MAX_VALUE;
		double minY = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE;
		double maxY = -Double.MAX_VALUE;

		for (int i = 0; i < 8; i++) {
			Camera.ProjectedPoint point = camera().project(CORNERS[i][0], CORNERS[i][1], CORNERS[i][2], POINTS[i]);
			VISIBLE[i] = point.visible;
			SCREEN[i][0] = point.x;
			SCREEN[i][1] = point.y;
			SCREEN[i][2] = point.depth;
			if (point.visible) {
				visibleCount++;
				minX = Math.min(minX, point.x);
				minY = Math.min(minY, point.y);
				maxX = Math.max(maxX, point.x);
				maxY = Math.max(maxY, point.y);
			}
		}
		if (visibleCount == 0) {
			return;
		}

		if (((fillColor >>> 24) & 0xFF) != 0) {
			Render2D.rect(graphics, (float) minX, (float) minY, (float) (maxX - minX), (float) (maxY - minY), fillColor);
		}

		if (((outlineColor >>> 24) & 0xFF) == 0) {
			return;
		}
		for (int corner = 0; corner < 8; corner++) {
			for (int bit = 1; bit <= 4; bit <<= 1) {
				if ((corner & bit) != 0) {
					continue;
				}
				int other = corner | bit;
				if (!VISIBLE[corner] || !VISIBLE[other]) {
					continue;
				}
				Render2D.line(graphics, (float) SCREEN[corner][0], (float) SCREEN[corner][1],
						(float) SCREEN[other][0], (float) SCREEN[other][1], outlineColor, thickness);
			}
		}
	}

	private static void prepareCorners(AABB box) {
		for (int i = 0; i < 8; i++) {
			CORNERS[i][0] = (i & 1) == 0 ? box.minX : box.maxX;
			CORNERS[i][1] = (i & 2) == 0 ? box.minY : box.maxY;
			CORNERS[i][2] = (i & 4) == 0 ? box.minZ : box.maxZ;
		}
	}

	/** Soft halo behind a box: three fading rings. */
	public static void glow(GuiGraphicsExtractor graphics, AABB box, int color, float spread) {
		if (!RenderBudget.take(14)) {
			return;
		}
		double[] bounds = silhouetteInto(box, TMP_SILHOUETTE);
		if (bounds == null) {
			return;
		}
		float width = (float) (bounds[2] - bounds[0]);
		float height = (float) (bounds[3] - bounds[1]);
		for (int ring = 3; ring >= 1; ring--) {
			float expansion = spread * ring;
			Render2D.outline(graphics, (float) bounds[0] - expansion, (float) bounds[1] - expansion,
					width + expansion * 2.0F, height + expansion * 2.0F,
					Render2D.scaleAlpha(color, 0.22F / ring), 1.0F);
		}
	}

	public static void tracer(GuiGraphicsExtractor graphics, double worldX, double worldY, double worldZ,
			float originX, float originY, int color, float thickness) {
		if (!RenderBudget.take(2)) {
			return;
		}
		Camera.ProjectedPoint point = camera().project(worldX, worldY, worldZ, POINT);
		if (!point.visible) {
			return;
		}
		Render2D.line(graphics, originX, originY, (float) point.x, (float) point.y, color, thickness);
	}

	public static void lineToScreen(GuiGraphicsExtractor graphics, double x1, double y1, double z1,
			double x2, double y2, double z2, int color, float thickness) {
		if (!RenderBudget.take(2)) {
			return;
		}
		Camera.ProjectedPoint a = camera().project(x1, y1, z1, POINTS[0]);
		Camera.ProjectedPoint b = camera().project(x2, y2, z2, POINTS[1]);
		if (!a.visible && !b.visible) {
			return;
		}
		if (!a.visible) {
			double t = (0.06D - a.depth) / (b.depth - a.depth);
			a.set(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, 0.06D, true);
		} else if (!b.visible) {
			double t = (0.06D - b.depth) / (a.depth - b.depth);
			b.set(b.x + (a.x - b.x) * t, b.y + (a.y - b.y) * t, 0.06D, true);
		}
		Render2D.line(graphics, (float) a.x, (float) a.y, (float) b.x, (float) b.y, color, thickness);
	}

	/** Name tag with a translucent backdrop, anchored above a projected point. */
	public static void tag(GuiGraphicsExtractor graphics, Font font, String text, double worldX, double worldY, double worldZ,
			int textColor, int background, float scale) {
		if (!RenderBudget.take(3)) {
			return;
		}
		Camera.ProjectedPoint point = camera().project(worldX, worldY, worldZ, POINT);
		if (!point.visible) {
			return;
		}
		float textWidth = font.width(text) * scale;
		float x = (float) point.x - textWidth / 2.0F;
		float y = (float) point.y;
		Render2D.roundedRect(graphics, x - 2.0F * scale, y - 1.0F * scale, textWidth + 4.0F * scale, 9.0F * scale, 2.0F * scale, background);
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale);
		graphics.text(font, text, 0, 0, textColor, true);
		graphics.pose().popMatrix();
	}

	/** Vertical health bar drawn next to an ESP box. */
	public static void healthBar(GuiGraphicsExtractor graphics, float x, float y, float height, float ratio, float width) {
		if (!RenderBudget.take(20)) {
			return;
		}
		Render2D.rect(graphics, x, y, width, height, 0xB0000000);
		float filled = height * Math.max(0.0F, Math.min(1.0F, ratio));
		Render2D.gradientV(graphics, x, y + height - filled, width, filled, Theme.SUCCESS, Theme.DANGER);
		Render2D.outline(graphics, x, y, width, height, 0x60000000, 1.0F);
	}

	/** Off-screen arrow pointing towards a world position. */
	public static void offscreenArrow(GuiGraphicsExtractor graphics, double worldX, double worldY, double worldZ, int color) {
		if (!RenderBudget.take(10)) {
			return;
		}
		Camera camera = camera();
		int width = camera.screenWidth();
		int height = camera.screenHeight();
		Camera.ProjectedPoint point = camera.project(worldX, worldY, worldZ, POINTS[0]);

		double centerX = width / 2.0D;
		double centerY = height / 2.0D;
		double dx;
		double dy;

		if (point.visible) {
			dx = point.x - centerX;
			dy = point.y - centerY;
			boolean onScreen = point.x > 8 && point.x < width - 8 && point.y > 8 && point.y < height - 8;
			if (onScreen) {
				return;
			}
		} else {
			dx = worldX - camera.eyeX();
			dy = worldZ - camera.eyeZ();
		}

		double length = Math.hypot(dx, dy);
		if (length < 1.0E-4D) {
			return;
		}
		dx /= length;
		dy /= length;

		double radius = Math.min(width, height) * 0.32D;
		float arrowX = (float) (centerX + dx * radius);
		float arrowY = (float) (centerY + dy * radius);

		Render2D.circle(graphics, arrowX, arrowY, 6.0F, color);
		Render2D.circle(graphics, arrowX, arrowY, 3.4F, 0xFF101018);
	}
}
