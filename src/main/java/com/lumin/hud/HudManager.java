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
		float y = height - 40.0F;
		for (int i = toasts.size() - 1; i >= 0; i--) {
			Notifications.Toast toast = toasts.get(i);
			float age = toast.ageSeconds();
			float appear = Math.min(1.0F, age / 0.18F);
			float fade = Math.min(1.0F, Math.max(0.0F, (3.6F - age) / 0.4F));
			float alpha = Math.min(appear, fade);
			float textWidth = Math.max(mc.font.width(toast.title), mc.font.width(toast.subtitle));
			float boxWidth = textWidth + 26.0F;
			float boxHeight = toast.subtitle.isEmpty() ? 16.0F : 24.0F;
			float x = width - boxWidth - 6.0F + (1.0F - appear) * 30.0F;

			Render2D.roundedRect(graphics, x, y, boxWidth, boxHeight, 4.0F, Render2D.scaleAlpha(com.lumin.core.Theme.PANEL, alpha));
			Render2D.roundedRect(graphics, x, y + 2.0F, 2.5F, boxHeight - 4.0F, 1.5F, Render2D.scaleAlpha(toast.kind.color, alpha));
			Render2D.text(graphics, mc.font, toast.title, x + 10.0F, y + 4.0F, Render2D.scaleAlpha(com.lumin.core.Theme.TEXT, alpha), true);
			if (!toast.subtitle.isEmpty()) {
				Render2D.text(graphics, mc.font, toast.subtitle, x + 10.0F, y + 13.0F,
						Render2D.scaleAlpha(com.lumin.core.Theme.TEXT_DIM, alpha), false);
			}
			y -= boxHeight + 4.0F;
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
		for (HudModule widget : widgets) {
			if (!widget.isEditorVisible() || !widget.isRenderable()) {
				continue;
			}
			float x = widget.getAnchorX() * Math.max(0.0F, screenWidth - widget.width());
			float y = widget.getAnchorY() * Math.max(0.0F, screenHeight - widget.height());
			boolean isSelected = widget == selected;
			Render2D.outline(graphics, x - 2.0F, y - 2.0F, widget.width() + 4.0F, widget.height() + 4.0F,
					isSelected ? com.lumin.core.Theme.ACCENT : 0x40FFFFFF, 1.0F);
		}
	}
}
