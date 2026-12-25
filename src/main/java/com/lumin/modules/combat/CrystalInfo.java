package com.lumin.modules.combat;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.AABB;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.core.Theme;
import com.lumin.hud.WorldOverlay;
import com.lumin.render.EspRenderer;
import com.lumin.utils.BlockUtil;
import com.lumin.utils.TimerUtil;

/**
 * Crystal PvP information overlay.
 *
 * <p>Highlights end crystals and the obsidian/bedrock positions where a crystal
 * can be placed. Purely informational - it never places or breaks anything.</p>
 */
public class CrystalInfo extends Module implements WorldOverlay {
	private final DoubleSetting range = add(new DoubleSetting("Range", "Scan radius", 12.0D, 4.0D, 32.0D, 1.0D, "m"));
	private final BooleanSetting crystals = add(new BooleanSetting("Crystals", "Highlight existing end crystals", true));
	private final BooleanSetting spots = add(new BooleanSetting("Placement Spots", "Highlight valid crystal positions", true));
	private final BooleanSetting danger = add(new BooleanSetting("Danger Rings", "Mark crystals close enough to hurt you", true));
	private final DoubleSetting dangerRange = add(new DoubleSetting("Danger Radius", "Damage radius used for the danger rings", 6.0D, 2.0D, 16.0D, 0.5D, "m"));

	/** Vanilla survival reach; crystals inside this radius can be broken. */
	private static final double REACH = 4.5D;

	private final TimerUtil timer = new TimerUtil();
	private final List<BlockPos> spotCache = new ArrayList<>();

	public CrystalInfo() {
		super("Crystal Info", "Crystal PvP visualisation and information", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null) {
			return;
		}
		if (!spots.getValue()) {
			spotCache.clear();
			return;
		}
		if (timer.hasElapsed(1000L)) {
			scanSpots();
		}
	}

	private void scanSpots() {
		spotCache.clear();
		if (mc.player == null || mc.level == null) {
			return;
		}
		int radius = (int) (double) range.getValue();
		BlockPos origin = mc.player.blockPosition();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -4; dy <= 3; dy++) {
					BlockPos pos = origin.offset(dx, dy, dz);
					if (!mc.level.getBlockState(pos).isAir()) {
						continue;
					}
					BlockPos below = pos.below();
					if (BlockUtil.isCrystalBase(mc.level.getBlockState(below))) {
						spotCache.add(pos);
						if (spotCache.size() > 512) {
							return;
						}
					}
				}
			}
		}
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		double maxDistance = range.getValue();

		if (crystals.getValue()) {
			for (EndCrystal crystal : mc.level.getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(maxDistance))) {
				AABB box = crystal.getBoundingBox().inflate(0.35D, 0.1D, 0.35D);
				boolean dangerous = danger.getValue() && mc.player.distanceTo(crystal) <= dangerRange.getValue();
				int color = dangerous ? Theme.DANGER : Theme.ACCENT;
				EspRenderer.box3D(graphics, box, (color & 0x00FFFFFF) | 0x30000000, color, 1.5F);
				double crystalDistance = mc.player.distanceTo(crystal);
				String label = String.format("Crystal %.1fm%s", crystalDistance,
						crystalDistance <= REACH ? "  BREAK OK" : "");
				EspRenderer.tag(graphics, mc.font, label, crystal.getX(), box.maxY + 0.4D, crystal.getZ(), color, 0x70000000, 0.85F);
			}
		}

		if (spots.getValue()) {
			for (BlockPos pos : spotCache) {
				AABB box = new AABB(pos.getX() + 0.05D, pos.getY(), pos.getZ() + 0.05D,
						pos.getX() + 0.95D, pos.getY() + 0.05D, pos.getZ() + 0.95D);
				EspRenderer.box3D(graphics, box, 0x209B7BFF, Theme.ACCENT_SOFT, 1.0F);
			}
		}
	}

	@Override
	public String getInfo() {
		return spots.getValue() ? String.valueOf(spotCache.size()) : "";
	}
}
