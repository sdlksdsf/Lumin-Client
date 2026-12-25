package com.lumin.render;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Snapshot of the client camera for one frame, plus the world -> screen
 * projection used by every ESP module.
 *
 * <p>The projection is implemented from scratch (view basis + vertical FOV)
 * instead of pulling matrices out of the renderer, which keeps Lumin
 * independent of Minecraft's internal render pipeline changes.</p>
 */
public final class Camera {
	private static final Camera INSTANCE = new Camera();

	private double eyeX;
	private double eyeY;
	private double eyeZ;
	private double forwardX;
	private double forwardY;
	private double forwardZ;
	private double rightX;
	private double rightZ;
	private double upX;
	private double upY;
	private double upZ;
	private float focalLength;
	private int screenWidth;
	private int screenHeight;
	private boolean valid;

	private Camera() {
	}

	public static Camera get() {
		return INSTANCE;
	}

	/** Refreshes the camera snapshot. Safe to call every frame. */
	public void update(Minecraft mc, float tickDelta) {
		Player player = mc.player;
		if (player == null || mc.level == null) {
			valid = false;
			return;
		}

		Vec3 eye = player.getEyePosition(tickDelta);
		this.eyeX = eye.x;
		this.eyeY = eye.y;
		this.eyeZ = eye.z;

		double yaw = Math.toRadians(player.getViewYRot(tickDelta));
		double pitch = Math.toRadians(player.getViewXRot(tickDelta));

		double cosPitch = Math.cos(pitch);
		double sinPitch = Math.sin(pitch);
		double cosYaw = Math.cos(yaw);
		double sinYaw = Math.sin(yaw);

		// Minecraft: yaw 0 faces +Z, yaw grows clockwise seen from above.
		this.forwardX = -sinYaw * cosPitch;
		this.forwardY = -sinPitch;
		this.forwardZ = cosYaw * cosPitch;

		this.rightX = cosYaw;
		this.rightZ = sinYaw;

		// up = forward x right
		this.upX = forwardY * rightZ - forwardZ * 0.0D;
		this.upY = forwardZ * rightX - forwardX * rightZ;
		this.upZ = forwardX * 0.0D - forwardY * rightX;

		float fov = 70.0F;
		try {
			fov = mc.options.fov().get();
		} catch (Throwable ignored) {
			// fall back to the default FOV when the option is unavailable
		}
		this.focalLength = (float) (1.0D / Math.tan(Math.toRadians(fov) / 2.0D));
		this.screenWidth = mc.getWindow().getGuiScaledWidth();
		this.screenHeight = mc.getWindow().getGuiScaledHeight();
		this.valid = true;
	}

	public boolean isValid() {
		return valid;
	}

	public double eyeX() {
		return eyeX;
	}

	public double eyeY() {
		return eyeY;
	}

	public double eyeZ() {
		return eyeZ;
	}

	public int screenWidth() {
		return screenWidth;
	}

	public int screenHeight() {
		return screenHeight;
	}

	/** Squared distance from the camera to a point. */
	public double distanceSq(double x, double y, double z) {
		double dx = x - eyeX;
		double dy = y - eyeY;
		double dz = z - eyeZ;
		return dx * dx + dy * dy + dz * dz;
	}

	/**
	 * Projects a world position into GUI space.
	 *
	 * @return a reusable point holder; check {@link ProjectedPoint#visible} first.
	 */
	public ProjectedPoint project(double x, double y, double z, ProjectedPoint out) {
		double relX = x - eyeX;
		double relY = y - eyeY;
		double relZ = z - eyeZ;

		double camX = relX * rightX + relZ * rightZ;
		double camY = relX * upX + relY * upY + relZ * upZ;
		double camZ = relX * forwardX + relY * forwardY + relZ * forwardZ;

		out.depth = camZ;
		if (camZ <= 0.05D) {
			out.visible = false;
			out.x = 0.0D;
			out.y = 0.0D;
			return out;
		}

		double halfW = screenWidth / 2.0D;
		double halfH = screenHeight / 2.0D;
		out.x = halfW + (camX / camZ) * halfH * focalLength;
		out.y = halfH - (camY / camZ) * halfH * focalLength;
		out.visible = true;
		return out;
	}

	/** Mutable projection result (avoids per-frame allocation). */
	public static final class ProjectedPoint {
		public double x;
		public double y;
		public double depth;
		public boolean visible;

		public void set(double x, double y, double depth, boolean visible) {
			this.x = x;
			this.y = y;
			this.depth = depth;
			this.visible = visible;
		}
	}
}
