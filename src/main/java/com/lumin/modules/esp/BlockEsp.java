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
import com.lumin.render.RenderBudget;
import com.lumin.utils.BlockUtil;
import com.lumin.utils.TimerUtil;

/**
 * Highlights ore veins around the player.
 *
 * <p>The scan is sliced across ticks: at most {@link RenderBudget#getScanSlice()}
 * block lookups (and ~1 ms) per tick, so even a fresh 16-block-radius scan never
 * shows up as a stutter. Results are sorted by distance and only the nearest
 * {@link #MAX_BOXES} are ever drawn.</p>
 */
public class BlockEsp extends EspModule {
	private static final int MAX_BOXES = 200;
	private static final int PENDING_CAP = 300;

	private record Found(BlockPos pos, int color, String name, double distanceSq) {
	}

	private final TimerUtil timer = new TimerUtil();
	private final List<Found> found = new ArrayList<>();
	private final List<Found> pending = new ArrayList<>();
	private final BooleanSetting ores;
	private final BooleanSetting crystalBases;
	private final BooleanSetting labels;

	private boolean scanning;
	private int cursor;
	private int total;
	private int side;
	private int perColumn;
	private int vertical;
	private BlockPos origin;

	public BlockEsp() {
		super("Block ESP", "Ore and crystal-base highlighting", Category.ESP, 0x30FF5D7E, 0xFFFF5D7E);
		this.ores = add(new BooleanSetting("Ores", "Highlight ore blocks", true));
		this.crystalBases = add(new BooleanSetting("Crystal Bases", "Obsidian and bedrock", false));
		this.labels = add(new BooleanSetting("Labels", "Show block names", false));
	}

	@Override
	public void onDisable() {
		found.clear();
		pending.clear();
		scanning = false;
		cursor = 0;
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null) {
			found.clear();
			pending.clear();
			scanning = false;
			return;
		}
		if (!scanning) {
			if (!timer.hasElapsed(3000L)) {
				return;
			}
			beginScan();
		}
		scanSlice();
	}

	private void beginScan() {
		int radius = Math.max(4, Math.min(16, (int) (double) range.getValue()));
		this.vertical = Math.max(2, Math.min(6, radius / 2));
		this.side = radius * 2 + 1;
		this.perColumn = vertical * 2 + 1;
		this.total = side * side * perColumn;
		this.cursor = 0;
		this.origin = mc.player.blockPosition();
		this.scanning = true;
		this.pending.clear();
	}

	private void scanSlice() {
		if (mc.level == null) {
			scanning = false;
			return;
		}
		int slice = RenderBudget.getScanSlice();
		long deadline = System.nanoTime() + 1_000_000L;
		int processed = 0;
		int radius = side / 2;

		while (cursor < total && processed < slice) {
			int column = cursor / perColumn;
			int dy = cursor % perColumn - vertical;
			cursor++;
			processed++;

			int dx = column % side - radius;
			int dz = column / side - radius;
			if (dx * dx + dz * dz > radius * radius) {
				continue;
			}

			BlockPos pos = origin.offset(dx, dy, dz);
			BlockState state = mc.level.getBlockState(pos);
			if (state.isAir()) {
				continue;
			}

			int color;
			if (ores.getValue() && BlockUtil.isOre(state)) {
				color = 0xFF7DE2D1;
			} else if (crystalBases.getValue() && BlockUtil.isCrystalBase(state)) {
				color = 0xFF9B7BFF;
			} else {
				continue;
			}

			double px = pos.getX() + 0.5D - mc.player.getX();
			double py = pos.getY() + 0.5D - mc.player.getY();
			double pz = pos.getZ() + 0.5D - mc.player.getZ();
			String name = labels.getValue() ? state.getBlock().getName().getString() : null;
			pending.add(new Found(pos, color, name, px * px + py * py + pz * pz));
			if (pending.size() >= PENDING_CAP) {
				break;
			}
		}

		if (cursor >= total || pending.size() >= PENDING_CAP || System.nanoTime() > deadline) {
			if (cursor >= total || pending.size() >= PENDING_CAP) {
				publish();
			}
		}
	}

	private void publish() {
		pending.sort((a, b) -> Double.compare(a.distanceSq(), b.distanceSq()));
		found.clear();
		int limit = Math.min(pending.size(), MAX_BOXES);
		for (int i = 0; i < limit; i++) {
			found.add(pending.get(i));
		}
		pending.clear();
		scanning = false;
		timer.reset();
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
			drawBox(graphics, box, entry.color() & 0x30FFFFFF, entry.color());
			if (entry.name() != null) {
				EspRenderer.tag(graphics, mc.font, entry.name(),
						pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D,
						entry.color(), 0x70000000, 0.75F);
			}
		}
	}

	@Override
	public String getInfo() {
		return String.valueOf(found.size());
	}
}
