package com.lumin.modules.esp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.ColorSetting;
import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.render.EspRenderer;
import com.lumin.render.Render2D;
import com.lumin.utils.EntityUtil;

/**
 * Full player ESP: 2D/3D boxes, health bars, equipment, names, distance and an
 * articulated skeleton.
 */
public class PlayerEsp extends EspModule {
	private final BooleanSetting names;
	private final BooleanSetting healthBar;
	private final BooleanSetting equipment;
	private final BooleanSetting skeleton;
	private final BooleanSetting friends;
	private final ColorSetting friendColor;

	public PlayerEsp() {
		super("Player ESP", "Boxes, health, gear and skeletons for players", Category.ESP, 0x409B7BFF, 0xFF9B7BFF);
		this.names = add(new BooleanSetting("Names", "Show player names", true));
		this.healthBar = add(new BooleanSetting("Health", "Show a health bar", true));
		this.equipment = add(new BooleanSetting("Equipment", "List held items and armour", true));
		this.skeleton = add(new BooleanSetting("Skeleton", "Draw a joint skeleton", false));
		this.friends = add(new BooleanSetting("Friends", "Include friends", true));
		this.friendColor = add(new ColorSetting("Friend Colour", "Colour used for friends", Theme.CYAN, true));
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		for (Player player : mc.level.players()) {
			if (player == mc.player || !player.isAlive()) {
				continue;
			}
			boolean friend = EntityUtil.isFriend(player);
			if (friend && !friends.getValue()) {
				continue;
			}
			double distanceSq = mc.player.distanceToSqr(player);
			if (!inRange(distanceSq)) {
				continue;
			}

			AABB box = player.getBoundingBox();
			int outline = friend ? friendColor.getValue() : outlineColor.getValue();
			int fill = friend ? friendColor.withOpacity(0.3F) : dimFill();
			drawBox(graphics, box, fill, outline);

			if (healthBar.getValue()) {
				double[] screen = projectBox(box);
				if (screen != null) {
					float height = (float) (screen[3] - screen[1]);
					EspRenderer.healthBar(graphics, (float) screen[0] - 4.0F, (float) screen[1], height,
							EntityUtil.healthPercent(player), 1.5F);
				}
			}

			if (names.getValue()) {
				String label = player.getName().getString();
				if (equipment.getValue()) {
					label += " " + gear(player);
				}
				EspRenderer.tag(graphics, mc.font, label, player.getX(), box.maxY + 0.45D, player.getZ(), outline, 0x90000000, 1.0F);
				EspRenderer.tag(graphics, mc.font, String.format("%.1fm", Math.sqrt(distanceSq)),
						player.getX(), box.maxY + 0.18D, player.getZ(), Theme.TEXT_DIM, 0x70000000, 0.85F);
			}

			if (skeleton.getValue()) {
				renderSkeleton(graphics, player, outline);
			}

			drawTracer(graphics, player.getX(), player.getY() + player.getBbHeight() / 2.0D, player.getZ(), outline);
		}
	}

	private String gear(Player player) {
		StringBuilder builder = new StringBuilder();
		ItemStack main = player.getMainHandItem();
		if (!main.isEmpty()) {
			builder.append(shortName(main));
		}
		ItemStack off = player.getOffhandItem();
		if (!off.isEmpty()) {
			if (!builder.isEmpty()) {
				builder.append('/');
			}
			builder.append(shortName(off));
		}
		int armourPieces = 0;
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			if (!player.getItemBySlot(slot).isEmpty()) {
				armourPieces++;
			}
		}
		if (armourPieces > 0) {
			builder.append(" \u26E8").append(armourPieces);
		}
		return builder.toString().trim();
	}

	private String shortName(ItemStack stack) {
		String name = stack.getHoverName().getString();
		return name.length() > 14 ? name.substring(0, 13) + "\u2026" : name;
	}

	private void renderSkeleton(GuiGraphicsExtractor graphics, Player player, int color) {
		double x = player.getX();
		double y = player.getY();
		double z = player.getZ();
		double height = player.getBbHeight();
		double width = Math.max(0.4D, player.getBbWidth());
		float yaw = (float) Math.toRadians(player.getYRot());
		double sideX = Math.cos(yaw) * width * 0.5D;
		double sideZ = Math.sin(yaw) * width * 0.5D;

		double headY = y + height - 0.15D;
		double neckY = y + height * 0.78D;
		double hipY = y + height * 0.52D;
		double kneeY = y + height * 0.26D;

		Vec3 head = new Vec3(x, headY, z);
		Vec3 neck = new Vec3(x, neckY, z);
		Vec3 hip = new Vec3(x, hipY, z);
		Vec3 leftHand = new Vec3(x - sideX * 1.6D, y + height * 0.62D, z - sideZ * 1.6D);
		Vec3 rightHand = new Vec3(x + sideX * 1.6D, y + height * 0.62D, z + sideZ * 1.6D);
		Vec3 leftFoot = new Vec3(x - sideX, kneeY - height * 0.26D, z - sideZ);
		Vec3 rightFoot = new Vec3(x + sideX, kneeY - height * 0.26D, z + sideZ);
		Vec3 leftKnee = new Vec3(x - sideX * 0.8D, kneeY, z - sideZ * 0.8D);
		Vec3 rightKnee = new Vec3(x + sideX * 0.8D, kneeY, z + sideZ * 0.8D);

		line(graphics, head, neck, color);
		line(graphics, neck, hip, color);
		line(graphics, neck, leftHand, color);
		line(graphics, neck, rightHand, color);
		line(graphics, hip, leftKnee, color);
		line(graphics, hip, rightKnee, color);
		line(graphics, leftKnee, leftFoot, color);
		line(graphics, rightKnee, rightFoot, color);
		Render2D.circle(graphics, (float) projectX(head), (float) projectY(head), 2.0F, color);
	}

	private void line(GuiGraphicsExtractor graphics, Vec3 from, Vec3 to, int color) {
		EspRenderer.lineToScreen(graphics, from.x, from.y, from.z, to.x, to.y, to.z, color, 1.2F);
	}

	private double projectX(Vec3 vec) {
		var point = EspRenderer.project(vec.x, vec.y, vec.z);
		return point.visible ? point.x : 0.0D;
	}

	private double projectY(Vec3 vec) {
		var point = EspRenderer.project(vec.x, vec.y, vec.z);
		return point.visible ? point.y : 0.0D;
	}

	/** Returns {minX, minY, maxX, maxY} of the projected box, or null. */
	static double[] projectBox(AABB box) {
		double minX = Double.MAX_VALUE;
		double minY = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE;
		double maxY = -Double.MAX_VALUE;
		boolean any = false;
		for (int i = 0; i < 8; i++) {
			double x = (i & 1) == 0 ? box.minX : box.maxX;
			double y = (i & 2) == 0 ? box.minY : box.maxY;
			double z = (i & 4) == 0 ? box.minZ : box.maxZ;
			var point = EspRenderer.project(x, y, z);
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
}
