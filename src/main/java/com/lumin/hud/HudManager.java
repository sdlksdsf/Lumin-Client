package com.lumin.hud;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import com.lumin.LuminClient;
import com.lumin.core.ModuleManager;
import com.lumin.render.Render2D;
import com.lumin.utils.Notifications;

/**
 * Owns the two Lumin render layers:
 *
 * <ol>
 *     <li><b>lumin:world</b> - world-space overlays (ESP, tracers, arrows)</li>
 *     <li><b>lumin:hud</b> - client widgets, watermark and toasts</li>
 * </ol>
 *
 * Both are registered as vanilla HUD elements, so they respect F1, the debug
 * screen and every other vanilla visibility rule.
 */
public final class HudManager {
	private static final HudManager INSTANCE = new HudManager();

	private record OverlayEntry(com.lumin.core.Module module, WorldOverlay overlay) {
	}

	private final List<HudModule> widgets = new ArrayList<>();
	private final List<OverlayEntry> overlays = new ArrayList<>();
	private boolean registered;

	private HudManager() {
	}

	public static HudManager get() {
		return INSTANCE;
	}

	public void register() {
		if (registered) {
			return;
		}
		Identifier worldLayer = Identifier.fromNamespaceAndPath(LuminClient.MOD_ID, "world");
		Identifier hudLayer = Identifier.fromNamespaceAndPath(LuminClient.MOD_ID, "hud");

		HudElementRegistry.addLast(worldLayer, (graphics, deltaTracker) -> {
			try {
				renderWorldLayer(graphics, partialTick(deltaTracker));
			} catch (Throwable throwable) {
				LuminClient.LOGGER.error("World layer failed", throwable);
			}
		});
		HudElementRegistry.addLast(hudLayer, (graphics, deltaTracker) -> {
			try {
				renderHudLayer(graphics, partialTick(deltaTracker));
			} catch (Throwable throwable) {
				LuminClient.LOGGER.error("HUD layer failed", throwable);
			}
		});

		registered = true;
		LuminClient.LOGGER.info("HUD layers registered");
	}

	/** Vanilla HUD elements receive a {@link DeltaTracker}; ESP needs a partial tick. */
	private static float partialTick(DeltaTracker deltaTracker) {
		try {
			return deltaTracker.getGameTimeDeltaPartialTick(true);
		} catch (Throwable throwable) {
			return 1.0F;
		}
	}

	public void addWidget(HudModule widget) {
		if (!widgets.contains(widget)) {
			widgets.add(widget);
		}
	}

	/**
	 * Registers a module that draws in the world-space layer. The module's enabled
	 * state is consulted every frame, so a disabled overlay costs nothing.
	 */
	public void addOverlay(com.lumin.core.Module module, WorldOverlay overlay) {
		boolean present = overlays.stream().anyMatch(entry -> entry.overlay() == overlay);
		if (!present) {
			overlays.add(new OverlayEntry(module, overlay));
		}
	}

	public List<HudModule> getWidgets() {
		return List.copyOf(widgets);
	}

	private void renderWorldLayer(GuiGraphicsExtractor graphics, float delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || !LuminClient.isInitialised()) {
			return;
		}

		boolean anyEnabled = false;
		for (OverlayEntry entry : overlays) {
			if (entry.module().isEnabled()) {
				anyEnabled = true;
				break;
			}
		}
		if (!anyEnabled) {
			// Nothing to draw: skip the camera snapshot and the whole pass.
			return;
		}

		com.lumin.render.Camera.get().update(mc, delta);
		if (!com.lumin.render.Camera.get().isValid()) {
			return;
		}

		com.lumin.render.RenderBudget.beginFrame();
		for (OverlayEntry entry : overlays) {
			if (!entry.module().isEnabled() || com.lumin.render.RenderBudget.isExhausted()) {
				continue;
			}
			try {
				entry.overlay().renderWorld(graphics, delta);
			} catch (Throwable throwable) {
				LuminClient.LOGGER.error("World overlay '{}' failed", entry.module().getName(), throwable);
			}
		}
	}

	private void renderHudLayer(GuiGraphicsExtractor graphics, float delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !LuminClient.isInitialised()) {
			return;
		}
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();

		for (HudModule widget : widgets) {
			if (!widget.isRenderable()) {
				continue;
			}
			try {
				float widgetWidth = widget.width();
				float widgetHeight = widget.height();
				float x = widget.getAnchorX() * Math.max(0.0F, width - widgetWidth);
				float y = widget.getAnchorY() * Math.max(0.0F, height - widgetHeight);
				widget.render(graphics, x, y, delta);
			} catch (Throwable throwable) {
				LuminClient.LOGGER.error("HUD widget '{}' failed", widget.getName(), throwable);
			}
		}

		if (!Notifications.active().isEmpty()) {
			renderToasts(graphics, width, height);
		}
	}

	private void renderToasts(GuiGraphicsExtractor graphics, int width, int height) {
		List<Notifications.Toast> toasts = Notifications.active();
		if (toasts.isEmpty()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		float y = height - 44.0F;
		for (int i = toasts.size() - 1; i >= 0; i--) {
			Notifications.Toast toast = toasts.get(i);
			float age = toast.ageSeconds();
			float appear = Math.min(1.0F, age / 0.2F);
			float fade = Math.min(1.0F, Math.max(0.0F, (3.6F - age) / 0.4F));
			float alpha = Math.min(appear, fade);
			if (alpha <= 0.01F) {
				continue;
			}
			float textWidth = Math.max(mc.font.width(toast.title), mc.font.width(toast.subtitle));
			float boxWidth = Math.min(width - 12.0F, textWidth + 34.0F);
			float boxHeight = toast.subtitle.isEmpty() ? 20.0F : 28.0F;
			float x = width - boxWidth - 8.0F + (1.0F - appear) * 34.0F;

			Render2D.shadow(graphics, x, y, boxWidth, boxHeight, 6.0F, alpha);
			Render2D.roundedRect(graphics, x, y, boxWidth, boxHeight, 6.0F,
					Render2D.scaleAlpha(com.lumin.core.Theme.PANEL_GLASS, alpha));
			Render2D.roundedOutline(graphics, x, y, boxWidth, boxHeight, 6.0F,
					Render2D.scaleAlpha(toast.kind.color, alpha * 0.55F), 1.0F);
			Render2D.circle(graphics, x + 10.0F, y + 10.0F, 3.2F, Render2D.scaleAlpha(toast.kind.color, alpha));
			Render2D.text(graphics, mc.font, toast.title, x + 18.0F, y + 5.0F,
					Render2D.scaleAlpha(com.lumin.core.Theme.TEXT, alpha), true);
			if (!toast.subtitle.isEmpty()) {
				Render2D.text(graphics, mc.font, toast.subtitle, x + 18.0F, y + 15.5F,
						Render2D.scaleAlpha(com.lumin.core.Theme.TEXT_DIM, alpha), false);
			}
			// Life bar: drains over the toast's 3.6s lifetime.
			float life = Math.max(0.0F, Math.min(1.0F, 1.0F - age / 3.6F));
			Render2D.roundedRect(graphics, x + 1.0F, y + boxHeight - 2.0F, (boxWidth - 2.0F) * life, 1.5F, 0.75F,
					Render2D.scaleAlpha(toast.kind.color, alpha * 0.8F));
			y -= boxHeight + 6.0F;
		}
	}


	/** Widget currently under the cursor, used by the HUD editor. */
	public HudModule hitTest(double mouseX, double mouseY, int screenWidth, int screenHeight) {
		for (int i = widgets.size() - 1; i >= 0; i--) {
			HudModule widget = widgets.get(i);
			if (!widget.isEditorVisible()) {
				continue;
			}
			float x = widget.getAnchorX() * Math.max(0.0F, screenWidth - widget.width());
			float y = widget.getAnchorY() * Math.max(0.0F, screenHeight - widget.height());
			if (mouseX >= x && mouseX <= x + widget.width() && mouseY >= y && mouseY <= y + widget.height()) {
				return widget;
			}
		}
		return null;
	}

	/** Draws outlines for every widget while the editor is open. */
	public void renderEditor(GuiGraphicsExtractor graphics, int screenWidth, int screenHeight, HudModule selected) {
		Minecraft mc = Minecraft.getInstance();
		for (HudModule widget : widgets) {
			if (!widget.isEditorVisible() || !widget.isRenderable()) {
				continue;
			}
			float x = widget.getAnchorX() * Math.max(0.0F, screenWidth - widget.width());
			float y = widget.getAnchorY() * Math.max(0.0F, screenHeight - widget.height());
			boolean isSelected = widget == selected;
			int accent = isSelected ? com.lumin.core.Theme.ACCENT : com.lumin.core.Theme.TEXT_MUTED;

			Render2D.roundedRect(graphics, x - 3.0F, y - 3.0F, widget.width() + 6.0F, widget.height() + 6.0F, 5.0F,
					isSelected ? 0x2A9B7BFF : 0x14000000);
			Render2D.roundedOutline(graphics, x - 3.0F, y - 3.0F, widget.width() + 6.0F, widget.height() + 6.0F, 5.0F,
					isSelected ? 0xCC9B7BFF : 0x40FFFFFF, 1.0F);

			// Corner ticks make the bounds readable over busy backgrounds.
			int tick = 4;
			Render2D.rect(graphics, x - 3.0F, y - 3.0F, tick, 1.0F, accent);
			Render2D.rect(graphics, x - 3.0F, y - 3.0F, 1.0F, tick, accent);
			Render2D.rect(graphics, x + widget.width() + 3.0F - tick, y - 3.0F, tick, 1.0F, accent);
			Render2D.rect(graphics, x + widget.width() + 2.0F, y - 3.0F, 1.0F, tick, accent);
			Render2D.rect(graphics, x - 3.0F, y + widget.height() + 2.0F, tick, 1.0F, accent);
			Render2D.rect(graphics, x - 3.0F, y + widget.height() + 3.0F - tick, 1.0F, tick, accent);
			Render2D.rect(graphics, x + widget.width() + 3.0F - tick, y + widget.height() + 2.0F, tick, 1.0F, accent);
			Render2D.rect(graphics, x + widget.width() + 2.0F, y + widget.height() + 3.0F - tick, 1.0F, tick, accent);

			String label = widget.getName();
			float labelWidth = mc.font.width(label) + 10.0F;
			float labelX = x - 3.0F;
			float labelY = y - 3.0F - 12.0F;
			if (labelY < 2.0F) {
				labelY = y + widget.height() + 6.0F;
			}
			Render2D.roundedRect(graphics, labelX, labelY, labelWidth, 12.0F, 3.0F,
					isSelected ? 0xE09B7BFF : 0xC814121F);
			Render2D.text(graphics, mc.font, label, labelX + 5.0F, labelY + 2.5F,
					isSelected ? com.lumin.core.Theme.TEXT_INVERSE : com.lumin.core.Theme.TEXT_DIM, false);
		}
	}

}
