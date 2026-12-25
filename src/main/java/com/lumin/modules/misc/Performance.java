package com.lumin.modules.misc;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.IntSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.render.RenderBudget;

/**
 * Runtime safety valve for the renderer.
 *
 * <p>This module never draws anything; it only moves the ceilings that keep ESP
 * from stalling a frame. It ships enabled so that the defaults apply even to
 * players who never open the GUI, and it exposes three knobs for weak hardware:</p>
 * <ul>
 *     <li><b>Frame Budget</b> - total primitives the overlay pass may draw per frame.</li>
 *     <li><b>Entity Cap</b> - how many entities each ESP module may consider per frame.</li>
 *     <li><b>Scan Slice</b> - block lookups per tick for incremental world scans.</li>
 * </ul>
 */
public class Performance extends Module {
	private static final int DEFAULT_BUDGET = 8_000;
	private static final int LOW_BUDGET = 3_000;

	private final BooleanSetting lowEnd;
	private final IntSetting frameBudget;
	private final IntSetting entityCap;
	private final IntSetting scanSlice;

	public Performance() {
		super("Performance", "Draw budget, entity cap and scan slice", Category.MISC);
		this.lowEnd = add(new BooleanSetting("Low-End Mode", "Aggressive ceilings for very weak PCs", false));
		this.frameBudget = add(new IntSetting("Frame Budget", "Maximum overlay primitives per frame", DEFAULT_BUDGET, 1_000, 40_000, ""));
		this.entityCap = add(new IntSetting("Entity Cap", "Entities considered per frame by each ESP", 128, 16, 512, " ents"));
		this.scanSlice = add(new IntSetting("Scan Slice", "Block lookups per tick while scanning", 1_200, 128, 8_000, " /tick"));
		setEnabled(true, true);
	}

	@Override
	public void onEnable() {
		apply();
	}

	@Override
	public void onTick() {
		apply();
	}

	private void apply() {
		if (lowEnd.getValue()) {
			RenderBudget.setLimit(Math.min(LOW_BUDGET, frameBudget.getValue()));
			RenderBudget.setEntityCap(Math.min(48, entityCap.getValue()));
			RenderBudget.setScanSlice(Math.min(600, scanSlice.getValue()));
		} else {
			RenderBudget.setLimit(frameBudget.getValue());
			RenderBudget.setEntityCap(entityCap.getValue());
			RenderBudget.setScanSlice(scanSlice.getValue());
		}
	}

	@Override
	public String getInfo() {
		return (RenderBudget.used() / 100) / 10.0D + "k/" + (RenderBudget.getLimit() / 1000) + "k";
	}
}
