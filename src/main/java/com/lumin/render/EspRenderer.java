package com.lumin.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.AABB;

import com.lumin.core.Theme;

/**
 * World-space ESP drawing on top of the {@link Camera} projection.
 *
 * <p>Geometry is projected manually and rasterised through the GUI layer, which
 * keeps ESP independent of Minecraft's internal render pipeline (and therefore
 * stable across snapshots).</p>
 */
public final class EspRenderer {
	private static final Camera.ProjectedPoint POINT = new Camera.ProjectedPoint();
	private static final Camera.ProjectedPoint[] POINTS = new Camera.ProjectedPoint[8];

	static {
		for (int i = 0; i < POINTS.length; i++) {
			POINTS[i] = new Camera.ProjectedPoint();
		}
	}
	private static final double[][] CORNERS = new double[8][3];
	private static final double[][] SCREEN = new double[8][3];

	// Faces of a box, as indices into CORNERS.
	private static final int[][] FACES = {
			{0, 1, 2, 3}, // -Y
			{4, 5, 6, 7}, // +Y
			{0, 1, 5, 4}, // -Z
			{3, 2, 6, 7}, // +Z
			{0, 3, 7, 4}, // -X
			{1, 2, 6, 5}  // +X
	};

	private EspRenderer() {
	}

	public static Camera camera() {
		return Camera.get();
	}

	/** Projects a world point; returns null when it is behind the camera. */
	public static Camera.ProjectedPoint project(double x, double y, double z) {
		return camera().project(x, y, z, POINT);
	}

	/**
	 * Screen-space silhouette of an AABB as {minX, minY, maxX, maxY}, or
	 * {@code null} when the whole box is behind the camera.
	 */
	public static double[] silhouette(AABB box) {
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
		return any ? new double[] {minX, minY, maxX, maxY} : null;
	}

	/** Axis aligned 2D box from the projected silhouette of an AABB. */
	public static boolean box2D(GuiGraphicsExtractor graphics, AABB box, int fillColor, int outlineColor, float thickness) {
		double[] bounds = silhouette(box);
		if (bounds == null) {
			return false;
		}
		float width = (float) (bounds[2] - bounds[0]);
		float height = (float) (bounds[3] - bounds[1]);
		Render2D.rect(graphics, (float) bounds[0], (float) bounds[1], width, height, fillColor);
		Render2D.outline(graphics, (float) bounds[0], (float) bounds[1], width, height, outlineColor, thickness);
		return true;
	}

	/** Soft halo behind a box, drawn as concentric fading rings. */
	public static void glow(GuiGraphicsExtractor graphics, AABB box, int color, float spread) {
		double[] bounds = silhouette(box);
		if (bounds == null) {
			return;
		}
		for (int ring = 3; ring >= 1; ring--) {
			float expansion = spread * ring;
			float alpha = 0.20F / ring;
			Render2D.roundedOutline(graphics,
					(float) bounds[0] - expansion, (float) bounds[1] - expansion,
					(float) (bounds[2] - bounds[0]) + expansion * 2.0F,
					(float) (bounds[3] - bounds[1]) + expansion * 2.0F,
					3.0F, Render2D.scaleAlpha(color, alpha), 1.0F);
		}
	}

	/** Perspective-correct 3D box: translucent faces sorted back to front. */
	public static void box3D(GuiGraphicsExtractor graphics, AABB box, int fillColor, int outlineColor, float thickness) {
		prepareCorners(box);
		boolean[] visible = new boolean[8];
		int visibleCount = 0;
		for (int i = 0; i < 8; i++) {
			Camera.ProjectedPoint point = camera().project(CORNERS[i][0], CORNERS[i][1], CORNERS[i][2], POINT);
			visible[i] = point.visible;
			SCREEN[i][0] = point.x;
			SCREEN[i][1] = point.y;
			SCREEN[i][2] = point.depth;
			if (point.visible) {
				visibleCount++;
			}
		}
		if (visibleCount == 0) {
			return;
		}

		int[] order = {0, 1, 2, 3, 4, 5};
		double[] depths = new double[6];
		for (int face = 0; face < 6; face++) {
			double depth = 0.0D;
			for (int corner : FACES[face]) {
				depth += SCREEN[corner][2];
			}
			depths[face] = depth / 4.0D;
		}
		// Simple insertion sort, far faces first.
		for (int i = 0; i < order.length; i++) {
			for (int j = i + 1; j < order.length; j++) {
				if (depths[order[j]] > depths[order[i]]) {
					int tmp = order[i];
					order[i] = order[j];
					order[j] = tmp;
				}
			}
		}

		for (int faceIndex : order) {
			int[] face = FACES[faceIndex];
			boolean allVisible = true;
			for (int corner : face) {
				if (!visible[corner]) {
					allVisible = false;
					break;
				}
			}
			if (!allVisible) {
				continue;
			}
			quad(graphics, face, fillColor);
			// Face edges
			for (int i = 0; i < 4; i++) {
				int a = face[i];
				int b = face[(i + 1) % 4];
				Render2D.line(graphics, (float) SCREEN[a][0], (float) SCREEN[a][1], (float) SCREEN[b][0], (float) SCREEN[b][1], outlineColor, thickness);
			}
		}
	}

	/** Quad rasterised as two triangles approximated by scanlines. */
	private static void quad(GuiGraphicsExtractor graphics, int[] indices, int color) {
		float[] xs = new float[4];
		float[] ys = new float[4];
		for (int i = 0; i < 4; i++) {
			xs[i] = (float) SCREEN[indices[i]][0];
			ys[i] = (float) SCREEN[indices[i]][1];
		}
		float minY = Math.min(Math.min(ys[0], ys[1]), Math.min(ys[2], ys[3]));
		float maxY = Math.max(Math.max(ys[0], ys[1]), Math.max(ys[2], ys[3]));
		int rows = Math.min(512, Math.round(maxY - minY));
		if (rows <= 0) {
			return;
		}
		for (int row = 0; row < rows; row++) {
			float y = minY + (maxY - minY) * (row + 0.5F) / rows;
			float left = Float.MAX_VALUE;
			float right = -Float.MAX_VALUE;
			for (int i = 0; i < 4; i++) {
				int j = (i + 1) % 4;
				float y1 = ys[i];
				float y2 = ys[j];
				if ((y >= y1 && y <= y2) || (y >= y2 && y <= y1)) {
					float t = Math.abs(y2 - y1) < 1.0E-4F ? 0.0F : (y - y1) / (y2 - y1);
					float x = xs[i] + (xs[j] - xs[i]) * t;
					left = Math.min(left, x);
					right = Math.max(right, x);
				}
			}
			if (right > left) {
				graphics.fill(Math.round(left), Math.round(y), Math.round(right), Math.round(y) + 1, color);
			}
		}
	}

	private static void prepareCorners(AABB box) {
		int index = 0;
		for (int i = 0; i < 8; i++) {
			CORNERS[index][0] = (i & 1) == 0 ? box.minX : box.maxX;
			CORNERS[index][1] = (i & 2) == 0 ? box.minY : box.maxY;
			CORNERS[index][2] = (i & 4) == 0 ? box.minZ : box.maxZ;
			index++;
		}
	}

	public static void tracer(GuiGraphicsExtractor graphics, double worldX, double worldY, double worldZ,
			float originX, float originY, int color, float thickness) {
		Camera.ProjectedPoint point = camera().project(worldX, worldY, worldZ, POINT);
		if (!point.visible) {
			return;
		}
		Render2D.line(graphics, originX, originY, (float) point.x, (float) point.y, color, thickness);
	}

	public static void lineToScreen(GuiGraphicsExtractor graphics, double x1, double y1, double z1,
			double x2, double y2, double z2, int color, float thickness) {
		Camera.ProjectedPoint a = camera().project(x1, y1, z1, POINTS[0]);
		Camera.ProjectedPoint b = camera().project(x2, y2, z2, POINTS[1]);
		if (!a.visible && !b.visible) {
			return;
		}
		// Clip the segment against the near plane when only one end is visible.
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
		Render2D.rect(graphics, x, y, width, height, 0xB0000000);
		float filled = height * Math.max(0.0F, Math.min(1.0F, ratio));
		Render2D.gradientV(graphics, x, y + height - filled, width, filled, Theme.SUCCESS, Theme.DANGER);
		Render2D.outline(graphics, x, y, width, height, 0x60000000, 1.0F);
	}

	/** Off-screen arrow pointing towards a world position. */
	public static void offscreenArrow(GuiGraphicsExtractor graphics, double worldX, double worldY, double worldZ, int color) {
		Camera camera = camera();
		int width = camera.screenWidth();
		int height = camera.screenHeight();
		Camera.ProjectedPoint point = camera.project(worldX, worldY, worldZ, new Camera.ProjectedPoint());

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
			// Behind the camera: point away using the relative direction.
			double relX = worldX - camera.eyeX();
			double relZ = worldZ - camera.eyeZ();
			dx = relX;
			dy = relZ;
		}

		double length = Math.hypot(dx, dy);
		if (length < 1.0E-4D) {
			return;
		}
		dx /= length;
		dy /= length;

		double radius = Math.min(width, height) * 0.32D;
		double clampedX = centerX + dx * radius;
		double clampedY = centerY + dy * radius;

		float size = 6.0F;
		Render2D.circle(graphics, (float) clampedX, (float) clampedY, size, color);
		Render2D.circle(graphics, (float) clampedX, (float) clampedY, size * 0.55F, 0xFF101018);
	}
}
