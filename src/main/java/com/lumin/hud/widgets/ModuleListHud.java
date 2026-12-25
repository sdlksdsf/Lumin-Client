package com.lumin.hud.widgets;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.core.ModuleManager;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;

/**
 * Classic "array list" of active modules with animated slide-in and category
 * accent colours.
 */
public class ModuleListHud extends HudModule {
	private final Map<Module, Long> enabledAt = new HashMap<>();
	private List<Module> cache = List.of();
	private int cacheTick = Integer.MIN_VALUE;

	public ModuleListHud() {
		super("Module List", "Displays every enabled module", Category.HUD);
		setAnchor(0.995F, 0.02F);
	}

	/**
	 * Filtering, label building and sorting cost real time, so the list is
	 * rebuilt on tick and every query (width, height, render) reuses it.
	 */
	private List<Module> activeModules() {
		int tick = mc.player == null ? 0 : mc.player.tickCount;
		if (tick != cacheTick) {
			cacheTick = tick;
			List<Module> modules = new ArrayList<>();
			for (Module module : ModuleManager.get().getModules()) {
				if (module != this && module.isEnabled() && !(module instanceof HudModule)) {
					modules.add(module);
				}
			}
			modules.sort(Comparator.comparingInt((Module module) -> -mc.font.width(label(module)))
					.thenComparing(Module::getName));
			cache = modules;
		}
		return cache;
	}

	private String label(Module module) {
		String info = module.getInfo();
		return info == null || info.isEmpty() ? module.getName() : module.getName() + " " + info;
	}

	@Override
	public float width() {
		int width = 0;
		for (Module module : activeModules()) {
			width = Math.max(width, mc.font.width(label(module)));
		}
		return width + 10.0F;
	}

	@Override
	public float height() {
		return Math.max(8.0F, activeModules().size() * 10.0F);
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		List<Module> modules = activeModules();
		long now = System.currentTimeMillis();
		for (Module module : modules) {
			enabledAt.putIfAbsent(module, now);
		}
		enabledAt.keySet().removeIf(module -> !module.isEnabled());

		float rowY = y;
		float width = width();
		for (Module module : modules) {
			String label = label(module);
			float progress = Math.min(1.0F, (now - enabledAt.getOrDefault(module, now)) / 160.0F);
			float slide = (1.0F - progress) * 18.0F;
			float rowWidth = mc.font.width(label) + 9.0F;
			float rowX = x + (width - rowWidth) + slide;

			int accent = module.getCategory().getAccentColor();
			Render2D.roundedRect(graphics, rowX, rowY, rowWidth, 10.0F, 3.0F,
					Render2D.scaleAlpha(Theme.mix(Theme.PANEL, accent, 0.12F), progress * 0.94F));
			Render2D.roundedOutline(graphics, rowX, rowY, rowWidth, 10.0F, 3.0F,
					Render2D.scaleAlpha(accent, progress * 0.35F), 1.0F);
			Render2D.glowBar(graphics, rowX + rowWidth - 2.4F, rowY + 2.0F, 1.6F, 6.0F,
					Render2D.scaleAlpha(accent, progress));
			Render2D.text(graphics, mc.font, label, rowX + 4.5F, rowY + 1.5F,
					Render2D.scaleAlpha(Theme.TEXT, progress), true);
			rowY += 10.0F;
		}
	}
}
