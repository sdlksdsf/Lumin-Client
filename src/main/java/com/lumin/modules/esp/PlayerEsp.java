package com.lumin.modules.esp;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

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
import com.lumin.render.RenderBudget;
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
	private final Map<UUID, String> labelCache = new HashMap<>();
	private final double[] screenBounds = new double[4];

	public PlayerEsp() {
		super("Player ESP", "Boxes, health, gear and skeletons for players", Category.ESP, 0x409B7BFF, 0xFF9B7BFF);
		this.names = add(new BooleanSetting("Names", "Show player names", true));
		this.healthBar = add(new BooleanSetting("Health", "Show a health bar", true));
		this.equipment = add(new BooleanSetting("Equipment", "List held items and armour", true));
		this.skeleton = add(new BooleanSetting("Skeleton", "Draw a joint skeleton", false));
		this.friends = add(new BooleanSetting("Friends", "Include friends", true));
		this.friendColor = add(new ColorSetting("Friend Colour", "Colour used for friends", Theme.CYAN, true));
	}

	/** Labels, gear and distance text are rebuilt once per tick, not per frame. */
	@Override
	public void onTick() {
		labelCache.clear();
		if (mc.player == null || mc.level == null) {
			return;
		}
		for (Player player : mc.level.players()) {
			if (player == mc.player || !player.isAlive()) {
				continue;
			}
			StringBuilder label = new StringBuilder(player.getName().getString());
			if (equipment.getValue()) {
				String gear = gear(player);
				if (!gear.isEmpty()) {
					label.append(' ').append(gear);
				}
			}
			label.append('\n').append(Math.round(Math.sqrt(mc.player.distanceToSqr(player)))).append('m');
			labelCache.put(player.getUUID(), label.toString());
		}
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		int visited = 0;
		int cap = RenderBudget.getEntityCap();
		for (Player player : mc.level.players()) {
			if (RenderBudget.isExhausted() || ++visited > cap) {
				return;
			}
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
				double[] screen = EspRenderer.silhouetteInto(box, screenBounds);
				if (screen != null) {
					float height = (float) (screen[3] - screen[1]);
					EspRenderer.healthBar(graphics, (float) screen[0] - 4.0F, (float) screen[1], height,
							EntityUtil.healthPercent(player), 1.5F);
				}
			}

			if (names.getValue()) {
				String label = labelCache.get(player.getUUID());
				if (label != null) {
					String[] parts = label.split("\n", 2);
					EspRenderer.tag(graphics, mc.font, parts[0], player.getX(), box.maxY + 0.45D, player.getZ(),
							outline, 0x90000000, 1.0F);
					if (parts.length > 1) {
						EspRenderer.tag(graphics, mc.font, parts[1], player.getX(), box.maxY + 0.18D, player.getZ(),
								Theme.TEXT_DIM, 0x70000000, 0.85F);
					}
				}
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
		double footY = kneeY - height * 0.26D;

		skeletonLine(graphics, x, headY, z, x, neckY, z, color);
		skeletonLine(graphics, x, neckY, z, x, hipY, z, color);
		skeletonLine(graphics, x, neckY, z, x - sideX * 1.6D, y + height * 0.62D, z - sideZ * 1.6D, color);
		skeletonLine(graphics, x, neckY, z, x + sideX * 1.6D, y + height * 0.62D, z + sideZ * 1.6D, color);
		skeletonLine(graphics, x, hipY, z, x - sideX * 0.8D, kneeY, z - sideZ * 0.8D, color);
		skeletonLine(graphics, x, hipY, z, x + sideX * 0.8D, kneeY, z + sideZ * 0.8D, color);
		skeletonLine(graphics, x - sideX * 0.8D, kneeY, z - sideZ * 0.8D, x - sideX, footY, z - sideZ, color);
		skeletonLine(graphics, x + sideX * 0.8D, kneeY, z + sideZ * 0.8D, x + sideX, footY, z + sideZ, color);

		var head = EspRenderer.project(x, headY, z);
		if (head.visible) {
			Render2D.circle(graphics, (float) head.x, (float) head.y, 2.0F, color);
		}
	}

	private void skeletonLine(GuiGraphicsExtractor graphics, double x1, double y1, double z1,
			double x2, double y2, double z2, int color) {
		EspRenderer.lineToScreen(graphics, x1, y1, z1, x2, y2, z2, color, 1.2F);
	}

}
