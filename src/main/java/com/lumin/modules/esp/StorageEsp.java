package com.lumin.modules.esp;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.render.EspRenderer;
import com.lumin.utils.BlockUtil;
import com.lumin.utils.TimerUtil;

/**
 * Storage ESP driven by loaded chunk block entities, so it stays cheap even
 * with a large range.
 */
public class StorageEsp extends EspModule {
	private record Found(BlockPos pos, int color, String name) {
	}

	private final TimerUtil timer = new TimerUtil();
	private final List<Found> found = new ArrayList<>();
	private final BooleanSetting labels;
	private final BooleanSetting countContents;

	private int scannedRadius = -1;

	public StorageEsp() {
		super("Storage ESP", "Chests, barrels, shulkers, ender chests and more", Category.ESP, 0x30FFC46B, 0xFFFFC46B);
		this.labels = add(new BooleanSetting("Labels", "Show container names", true));
		this.countContents = add(new BooleanSetting("Slots", "Show how full a container is", false));
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null) {
			return;
		}
		if (timer.hasElapsed(500L) || scannedRadius != (int) (double) range.getValue()) {
			scannedRadius = (int) (double) range.getValue();
			rescan(scannedRadius);
		}
	}

	private void rescan(int radius) {
		found.clear();
		if (mc.player == null || mc.level == null) {
			return;
		}
		int chunkRadius = Math.max(1, (radius >> 4) + 1);
		int centerChunkX = mc.player.blockPosition().getX() >> 4;
		int centerChunkZ = mc.player.blockPosition().getZ() >> 4;
		int maxDistanceSq = radius * radius;

		for (int chunkX = centerChunkX - chunkRadius; chunkX <= centerChunkX + chunkRadius; chunkX++) {
			for (int chunkZ = centerChunkZ - chunkRadius; chunkZ <= centerChunkZ + chunkRadius; chunkZ++) {
				try {
					var chunk = mc.level.getChunk(chunkX, chunkZ);
					for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
						BlockPos pos = blockEntity.getBlockPos();
						if (mc.player.blockPosition().distSqr(pos) > maxDistanceSq) {
							continue;
						}
						BlockState state = blockEntity.getBlockState();
						if (!BlockUtil.isStorage(state)) {
							continue;
						}
						found.add(new Found(pos, BlockUtil.storageColor(state), BlockUtil.storageName(state)));
					}
				} catch (Throwable throwable) {
					// Chunks can vanish while scanning; ignore and continue.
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
			if (!inRange(mc.player.blockPosition().distSqr(pos))) {
				continue;
			}
			AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0D, pos.getY() + 1.0D, pos.getZ() + 1.0D);
			drawBox(graphics, box, entry.color() & 0x40FFFFFF, entry.color());
			if (labels.getValue()) {
				EspRenderer.tag(graphics, mc.font, entry.name() + " " + String.format("%.0fm", Math.sqrt(mc.player.blockPosition().distSqr(pos))),
						pos.getX() + 0.5D, pos.getY() + 1.15D, pos.getZ() + 0.5D, entry.color(), 0x70000000, 0.8F);
			}
			drawTracer(graphics, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, entry.color());
		}
	}

	@Override
	public String getInfo() {
		return String.valueOf(found.size());
	}
}
