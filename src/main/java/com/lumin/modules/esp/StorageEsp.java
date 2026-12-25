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
import com.lumin.render.EspRenderer;
import com.lumin.render.RenderBudget;
import com.lumin.utils.BlockUtil;
import com.lumin.utils.TimerUtil;

/**
 * Storage ESP driven by loaded chunk block entities, so it stays cheap even
 * with a large range. Labels and distances are computed once per scan instead of
 * once per frame, and only the nearest {@link #MAX_BOXES} containers are drawn.
 */
public class StorageEsp extends EspModule {
	private static final int MAX_BOXES = 128;
	private static final long SCAN_INTERVAL_MS = 1_500L;

	private record Found(BlockPos pos, int color, String label, double distanceSq) {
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
	public void onDisable() {
		found.clear();
		scannedRadius = -1;
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null) {
			found.clear();
			return;
		}
		int radius = (int) (double) range.getValue();
		if (radius != scannedRadius || timer.hasElapsed(SCAN_INTERVAL_MS)) {
			scannedRadius = radius;
			rescan(radius);
		}
	}

	private void rescan(int radius) {
		found.clear();
		if (mc.player == null || mc.level == null) {
			return;
		}
		BlockPos center = mc.player.blockPosition();
		int chunkRadius = Math.max(1, (radius >> 4) + 1);
		int centerChunkX = center.getX() >> 4;
		int centerChunkZ = center.getZ() >> 4;
		int maxDistanceSq = radius * radius;
		int cap = Math.max(32, RenderBudget.getEntityCap());

		outer:
		for (int chunkX = centerChunkX - chunkRadius; chunkX <= centerChunkX + chunkRadius; chunkX++) {
			for (int chunkZ = centerChunkZ - chunkRadius; chunkZ <= centerChunkZ + chunkRadius; chunkZ++) {
				try {
					var chunk = mc.level.getChunk(chunkX, chunkZ);
					for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
						BlockPos pos = blockEntity.getBlockPos();
						double distanceSq = center.distSqr(pos);
						if (distanceSq > maxDistanceSq) {
							continue;
						}
						BlockState state = blockEntity.getBlockState();
						if (!BlockUtil.isStorage(state)) {
							continue;
						}
						String label = labels.getValue()
								? BlockUtil.storageName(state) + " " + Math.round(Math.sqrt(distanceSq)) + "m"
								: null;
						found.add(new Found(pos, BlockUtil.storageColor(state), label, distanceSq));
						if (found.size() >= cap) {
							break outer;
						}
					}
				} catch (Throwable throwable) {
					// Chunks can unload mid-scan; ignore and continue.
				}
			}
		}

		found.sort((a, b) -> Double.compare(a.distanceSq(), b.distanceSq()));
		if (found.size() > MAX_BOXES) {
			found.subList(MAX_BOXES, found.size()).clear();
		}
	}

	@Override
	public void renderWorld(GuiGraphicsExtractor graphics, float delta) {
		if (mc.player == null || found.isEmpty()) {
			return;
		}
		for (Found entry : found) {
			if (RenderBudget.isExhausted()) {
				return;
			}
			BlockPos pos = entry.pos();
			AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(),
					pos.getX() + 1.0D, pos.getY() + 1.0D, pos.getZ() + 1.0D);
			drawBox(graphics, box, entry.color() & 0x40FFFFFF, entry.color());
			if (entry.label() != null) {
				EspRenderer.tag(graphics, mc.font, entry.label(),
						pos.getX() + 0.5D, pos.getY() + 1.15D, pos.getZ() + 0.5D,
						entry.color(), 0x70000000, 0.8F);
			}
			drawTracer(graphics, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, entry.color());
		}
	}

	@Override
	public String getInfo() {
		return String.valueOf(found.size());
	}
}
