package com.lumin.modules.esp;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.core.Category;
import com.lumin.render.EspRenderer;
import com.lumin.utils.BlockUtil;
import com.lumin.utils.TimerUtil;

/**
 * Highlights ore veins around the player with a budgeted, throttled scan.
 */
public class BlockEsp extends EspModule {
	private record Found(BlockPos pos, int color) {
	}

	private final TimerUtil timer = new TimerUtil();
	private final List<Found> found = new ArrayList<>();
	private final BooleanSetting ores;
	private final BooleanSetting crystalBases;
	private final BooleanSetting labels;

	public BlockEsp() {
		super("Block ESP", "Ore and crystal-base highlighting", Category.ESP, 0x30FF5D7E, 0xFFFF5D7E);
		this.ores = add(new BooleanSetting("Ores", "Highlight ore blocks", true));
		this.crystalBases = add(new BooleanSetting("Crystal Bases", "Obsidian and bedrock", false));
		this.labels = add(new BooleanSetting("Labels", "Show block names", false));
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null) {
			return;
		}
		if (timer.hasElapsed(1200L)) {
			scan();
		}
	}

	private void scan() {
		found.clear();
		if (mc.player == null || mc.level == null) {
			return;
		}
		int radius = Math.min(24, (int) (double) range.getValue());
		BlockPos origin = mc.player.blockPosition();
		int vertical = Math.min(10, radius / 2);
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz > radius * radius) {
					continue;
				}
				for (int dy = -vertical; dy <= vertical; dy++) {
					BlockPos pos = origin.offset(dx, dy, dz);
					BlockState state = mc.level.getBlockState(pos);
					if (state.isAir()) {
						continue;
					}
					if (ores.getValue() && BlockUtil.isOre(state)) {
						found.add(new Found(pos, 0xFF7DE2D1));
					} else if (crystalBases.getValue() && BlockUtil.isCrystalBase(state)) {
						found.add(new Found(pos, 0xFF9B7BFF));
					}
					if (found.size() > 4000) {
						return;
					}
				}
			}
		}
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		if (mc.player == null) {
			return;
		}
		for (Found entry : found) {
			BlockPos pos = entry.pos();
			AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0D, pos.getY() + 1.0D, pos.getZ() + 1.0D);
			drawBox(graphics, box, entry.color() & 0x30FFFFFF, entry.color());
			if (labels.getValue()) {
				BlockState state = mc.level == null ? null : mc.level.getBlockState(pos);
				if (state != null) {
					EspRenderer.tag(graphics, mc.font, state.getBlock().getName().getString(),
							pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, entry.color(), 0x70000000, 0.75F);
				}
			}
		}
	}

	@Override
	public String getInfo() {
		return String.valueOf(found.size());
	}
}
