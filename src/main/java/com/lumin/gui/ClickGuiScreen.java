package com.lumin.gui;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import com.lumin.config.ConfigManager;
import com.lumin.config.Setting;
import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.ColorSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.config.settings.EnumSetting;
import com.lumin.config.settings.IntSetting;
import com.lumin.config.settings.StringSetting;
import com.lumin.core.Category;
import com.lumin.core.Input;
import com.lumin.core.Module;
import com.lumin.core.ModuleManager;
import com.lumin.core.Theme;
import com.lumin.render.Render2D;

/**
 * Lumin's click GUI.
 *
 * <pre>
 *  +--------------------------------------------------------------+
 *  |  brand            [ search ]                        v1.0.2 x |
 *  +--------+---------------------+-------------------------------+
 *  | RAIL   |  module list        |  inspector                    |
 *  | combat |  [ ] Auto Clicker   |  Player ESP        [ toggle ] |
 *  | esp    |  [x] Player ESP     |  description …                |
 *  +--------+---------------------+-------------------------------+
 *  | profile          panic  hud  save  reload      3 enabled      |
 *  +--------------------------------------------------------------+
 * </pre>
 *
 * Delegates every shape to {@link UiKit} so the visuals stay consistent with the
 * HUD widgets and the editor.
 */
public class ClickGuiScreen extends Screen {
	private static final int WINDOW_WIDTH = 560;
	private static final int WINDOW_HEIGHT = 352;
	private static final int HEADER = 38;
	private static final int FOOTER = 28;
	private static final int RAIL = 108;
	private static final int LIST = 206;
	private static final float ROW = 21.0F;
	private static final float SETTING_ROW = 19.0F;
	private static final float TOGGLE_W = 18.0F;
	private static final float TOGGLE_H = 9.0F;

	private final Set<Setting<?>> expandedColors = new HashSet<>();
	private final List<Module> filtered = new ArrayList<>();

	private long openedAt;
	private Category category = Category.COMBAT;
	private Module selected;
	private String search = "";
	private boolean searchFocused;
	private int listScroll;
	private int settingScroll;

	private Module listening;
	private StringSetting editingSetting;
	private String editBuffer = "";
	private Setting<?> draggingSetting;
	private ColorSetting draggingColor;
	private int draggingChannel = -1;
	private String tooltipTitle;
	private String tooltipBody;

	public ClickGuiScreen() {
		super(Component.literal("Lumin"));
	}

	@Override
	protected void init() {
		openedAt = System.currentTimeMillis();
		refreshFilter();
		if (selected == null || !filtered.contains(selected)) {
			selected = filtered.isEmpty() ? null : filtered.get(0);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ------------------------------------------------------------------
	// Geometry
	// ------------------------------------------------------------------
	private int windowX() {
		return (this.width - WINDOW_WIDTH) / 2;
	}

	private int windowY() {
		return (this.height - WINDOW_HEIGHT) / 2;
	}

	private float bodyTop() {
		return windowY() + HEADER;
	}

	private float bodyBottom() {
		return windowY() + WINDOW_HEIGHT - FOOTER;
	}

	private float listX() {
		return windowX() + RAIL;
	}

	private float inspectorX() {
		return listX() + LIST + 8.0F;
	}

	private float inspectorWidth() {
		return WINDOW_WIDTH - RAIL - LIST - 20.0F;
	}

	private float listRowY(int index) {
		return bodyTop() + 30.0F + (index - listScroll) * ROW;
	}

	private int visibleRows() {
		return Math.max(1, (int) ((bodyBottom() - bodyTop() - 34.0F) / ROW));
	}

	private float animation() {
		return UiKit.easeOut((System.currentTimeMillis() - openedAt) / 180.0F);
	}

	private void refreshFilter() {
		filtered.clear();
		String query = search.trim().toLowerCase();
		for (Module module : ModuleManager.get().getModules()) {
			if (!query.isEmpty()) {
				boolean matches = module.getName().toLowerCase().contains(query)
						|| module.getCategory().getDisplayName().toLowerCase().contains(query);
				if (!matches) {
					continue;
				}
			} else if (module.getCategory() != category) {
				continue;
			}
			filtered.add(module);
		}
	}

	// ------------------------------------------------------------------
	// Render
	// ------------------------------------------------------------------
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		float animation = animation();
		Render2D.dim(graphics, this.width, this.height, 0.62F * animation);
		// Ambient accent wash, gives the glass something to sit on.
		Render2D.fadeV(graphics, 0.0F, 0.0F, this.width, this.height * 0.5F,
				Theme.withAlpha(Theme.ACCENT_DEEP, 0.30F * animation), 0x00000000);
		Render2D.fadeV(graphics, 0.0F, this.height * 0.55F, this.width, this.height * 0.45F,
				0x00000000, Theme.withAlpha(Theme.CYAN_DEEP, 0.22F * animation));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		float animation = animation();
		tooltipTitle = null;
		tooltipBody = null;

		float scale = 0.965F + 0.035F * animation;
		float x0 = windowX();
		float y0 = windowY();
		float centreX = x0 + WINDOW_WIDTH / 2.0F;
		float centreY = y0 + WINDOW_HEIGHT / 2.0F;
		boolean scaled = scale < 0.999F;

		if (scaled) {
			graphics.pose().pushMatrix();
			graphics.pose().translate(centreX, centreY);
			graphics.pose().scale(scale, scale);
			graphics.pose().translate(-centreX, -centreY);
		}

		UiKit.window(graphics, x0, y0, WINDOW_WIDTH, WINDOW_HEIGHT, UiKit.RADIUS + 3.0F);
		drawHeader(graphics, x0, y0, mouseX, mouseY);
		drawRail(graphics, x0, y0, mouseX, mouseY);
		drawList(graphics, mouseX, mouseY);
		drawInspector(graphics, mouseX, mouseY);
		drawFooter(graphics, x0, y0, mouseX, mouseY);

		if (scaled) {
			graphics.pose().popMatrix();
		}

		if (tooltipTitle != null) {
			UiKit.tooltip(graphics, this.font, tooltipTitle, tooltipBody == null ? "" : tooltipBody,
					mouseX, mouseY, this.width, this.height);
		}
	}

	private void drawHeader(GuiGraphicsExtractor graphics, float x0, float y0, int mouseX, int mouseY) {
		Render2D.gradientV(graphics, x0 + 1.0F, y0 + 1.0F, WINDOW_WIDTH - 2.0F, HEADER - 1.0F,
				Theme.PANEL_HEADER, Theme.PANEL_HEADER_DIM);
		Render2D.rect(graphics, x0 + 1.0F, y0 + HEADER - 1.0F, WINDOW_WIDTH - 2.0F, 1.0F, Theme.DIVIDER);

		// Brand mark: a glowing accent diamond built from circles.
		float markX = x0 + 18.0F;
		float markY = y0 + HEADER / 2.0F;
		Render2D.circle(graphics, markX, markY, 6.5F, Theme.withAlpha(Theme.ACCENT, 0.25F));
		Render2D.circle(graphics, markX, markY, 3.6F, Theme.ACCENT);
		Render2D.circle(graphics, markX - 1.0F, markY - 1.0F, 1.4F, 0xFFFFFFFF);

		Render2D.gradientText(graphics, this.font, "LUMIN", x0 + 30.0F, y0 + 10.0F, Theme.ACCENT_SOFT, Theme.CYAN, true);
		Render2D.text(graphics, this.font, "v" + com.lumin.LuminClient.VERSION, x0 + 30.0F, y0 + 21.0F,
				Theme.TEXT_MUTED, false);

		float searchWidth = 172.0F;
		float searchX = x0 + WINDOW_WIDTH - searchWidth - 44.0F;
		UiKit.searchField(graphics, this.font, searchX, y0 + 10.0F, searchWidth, 18.0F, search, searchFocused, search.isEmpty());

		boolean closeHover = UiKit.inside(mouseX, mouseY, x0 + WINDOW_WIDTH - 32.0F, y0 + 9.0F, 22.0F, 20.0F);
		Render2D.roundedRect(graphics, x0 + WINDOW_WIDTH - 32.0F, y0 + 9.0F, 22.0F, 20.0F, 5.0F,
				closeHover ? Theme.withAlpha(Theme.DANGER, 0.28F) : Theme.ROW);
		Render2D.line(graphics, x0 + WINDOW_WIDTH - 25.0F, y0 + 16.0F, x0 + WINDOW_WIDTH - 17.0F, y0 + 24.0F,
				closeHover ? Theme.DANGER : Theme.TEXT_DIM, 1.4F);
		Render2D.line(graphics, x0 + WINDOW_WIDTH - 17.0F, y0 + 16.0F, x0 + WINDOW_WIDTH - 25.0F, y0 + 24.0F,
				closeHover ? Theme.DANGER : Theme.TEXT_DIM, 1.4F);
	}

	private void drawRail(GuiGraphicsExtractor graphics, float x0, float y0, int mouseX, int mouseY) {
		float railHeight = bodyBottom() - bodyTop();
		Render2D.fadeV(graphics, x0 + 1.0F, bodyTop(), RAIL - 1.0F, railHeight, 0x26000000, 0x12000000);
		Render2D.rect(graphics, x0 + RAIL - 1.0F, bodyTop(), 1.0F, railHeight, Theme.DIVIDER);

		float rowY = bodyTop() + 8.0F;
		for (Category value : Category.values()) {
			boolean active = value == category && search.isEmpty();
			boolean hovered = UiKit.inside(mouseX, mouseY, x0 + 8.0F, rowY, RAIL - 20.0F, 22.0F);
			float left = x0 + 9.0F;
			float width = RAIL - 22.0F;

			if (active || hovered) {
				Render2D.roundedRect(graphics, left, rowY, width, 22.0F, 5.0F,
						active ? Theme.withAlpha(value.getAccentColor(), 0.20F) : Theme.ROW);
				Render2D.roundedOutline(graphics, left, rowY, width, 22.0F, 5.0F,
						active ? Theme.withAlpha(value.getAccentColor(), 0.55F) : Theme.OUTLINE_SOFT, 1.0F);
			}
			if (active) {
				Render2D.glowBar(graphics, left + 1.0F, rowY + 5.0F, 2.0F, 12.0F, value.getAccentColor());
			}

			int tint = active ? value.getAccentColor() : hovered ? Theme.TEXT_DIM : Theme.TEXT_MUTED;
			Glyphs.draw(graphics, value, left + 7.0F, rowY + 6.0F, 10.0F, tint);
			Render2D.text(graphics, this.font, value.getDisplayName(), left + 23.0F, rowY + 7.0F,
					active ? Theme.TEXT : hovered ? Theme.TEXT_DIM : Theme.TEXT_MUTED, true);

			int enabled = 0;
			for (Module module : ModuleManager.get().byCategory(value)) {
				if (module.isEnabled()) {
					enabled++;
				}
			}
			if (enabled > 0) {
				Render2D.textRight(graphics, this.font, String.valueOf(enabled), left + width - 6.0F, rowY + 7.0F,
						Theme.withAlpha(value.getAccentColor(), 0.9F), false);
			}
			rowY += 24.0F;
		}

		// Enabled counter at the bottom of the rail.
		int total = 0;
		for (Module module : ModuleManager.get().getModules()) {
			if (module.isEnabled()) {
				total++;
			}
		}
		Render2D.text(graphics, this.font, total + " enabled", x0 + 14.0F, bodyBottom() - 13.0F, Theme.TEXT_MUTED, false);
	}

	private void drawList(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		float left = listX() + 6.0F;
		float width = LIST - 14.0F;
		float top = bodyTop() + 8.0F;

		String heading = search.isEmpty() ? category.getDisplayName().toUpperCase() : "RESULTS";
		Render2D.text(graphics, this.font, heading, left, top, Theme.TEXT_MUTED, false);
		String count = filtered.size() + (search.isEmpty() ? "" : " of " + ModuleManager.get().getModules().size());
		Render2D.textRight(graphics, this.font, count, left + width - 2.0F, top, Theme.TEXT_MUTED, false);
		Render2D.rect(graphics, left, top + 11.0F, width - 2.0F, 1.0F, Theme.DIVIDER);

		int maxScroll = Math.max(0, filtered.size() - visibleRows());
		listScroll = Math.max(0, Math.min(maxScroll, listScroll));

		for (int index = listScroll; index < filtered.size(); index++) {
			float rowY = listRowY(index);
			if (rowY > bodyBottom() - ROW) {
				break;
			}
			Module module = filtered.get(index);
			boolean hovered = UiKit.inside(mouseX, mouseY, left, rowY, width, ROW - 2.0F);
			boolean active = module == selected;
			int accent = module.getCategory().getAccentColor();

			if (active) {
				Render2D.roundedRect(graphics, left, rowY, width, ROW - 2.0F, 5.0F, Theme.ROW_ACTIVE);
				Render2D.roundedOutline(graphics, left, rowY, width, ROW - 2.0F, 5.0F, Theme.withAlpha(accent, 0.65F), 1.0F);
				Render2D.glowBar(graphics, left + 1.5F, rowY + 4.0F, 2.0F, ROW - 10.0F, accent);
			} else if (hovered) {
				Render2D.roundedRect(graphics, left, rowY, width, ROW - 2.0F, 5.0F, Theme.ROW_HOVER);
			}

			if (module.isEnabled()) {
				Render2D.circle(graphics, left + 8.0F, rowY + (ROW - 2.0F) / 2.0F, 2.2F, accent);
			} else {
				Render2D.circle(graphics, left + 8.0F, rowY + (ROW - 2.0F) / 2.0F, 2.0F, 0x40FFFFFF);
			}

			float textX = left + 15.0F;
			float available = width - (TOGGLE_W + 22.0F) - (textX - left);
			int textColor = module.isEnabled() ? Theme.TEXT : Theme.TEXT_DIM;
			Render2D.text(graphics, this.font, UiKit.ellipsize(this.font, module.getName(), available), textX,
					rowY + 5.5F, textColor, true);

			String info = module.getInfo();
			if (!info.isEmpty() && module.isEnabled()) {
				float chipX = textX + this.font.width(module.getName()) + 6.0F;
				if (chipX + UiKit.chipWidth(this.font, info) < left + width - TOGGLE_W - 10.0F) {
					UiKit.chip(graphics, this.font, chipX, rowY + 5.0F, info, accent);
				}
			}
			if (module.getKeyCode() > 0) {
				String key = Input.keyName(module.getKeyCode());
				Render2D.textRight(graphics, this.font, key, left + width - TOGGLE_W - 12.0F, rowY + 5.5F,
						0x60FFFFFF, false);
			}

			UiKit.toggle(graphics, left + width - TOGGLE_W - 5.0F, rowY + (ROW - 2.0F - TOGGLE_H) / 2.0F,
					TOGGLE_W, TOGGLE_H, module.isEnabled() ? 1.0F : 0.0F, accent);

			if (hovered) {
				tooltipTitle = module.getName();
				tooltipBody = module.getDescription();
			}
		}

		if (filtered.isEmpty()) {
			Render2D.textCentered(graphics, this.font, "No modules match that search", left + width / 2.0F,
					bodyTop() + 52.0F, Theme.TEXT_MUTED, false);
		}
		if (maxScroll > 0) {
			float trackHeight = bodyBottom() - (bodyTop() + 30.0F) - 8.0F;
			float thumbHeight = Math.max(18.0F, trackHeight * (visibleRows() / (float) filtered.size()));
			float offset = (trackHeight - thumbHeight) * (listScroll / (float) maxScroll);
			Render2D.scrollbar(graphics, left + width - 1.0F, bodyTop() + 30.0F, trackHeight, offset, thumbHeight,
					Theme.withAlpha(Theme.ACCENT, 0.10F), Theme.withAlpha(Theme.ACCENT, 0.75F));
		}
	}

	private void drawInspector(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		float left = inspectorX();
		float width = inspectorWidth();
		float top = bodyTop() + 8.0F;
		float height = bodyBottom() - top - 6.0F;

		UiKit.card(graphics, left, top, width, height, 7.0F, 0x99100E1A);

		if (selected == null) {
			Render2D.textCentered(graphics, this.font, "Select a module", left + width / 2.0F, top + height / 2.0F - 6.0F,
					Theme.TEXT_MUTED, false);
			return;
		}

		int accent = selected.getCategory().getAccentColor();
		Glyphs.draw(graphics, selected.getCategory(), left + 9.0F, top + 9.0F, 11.0F, accent);
		Render2D.text(graphics, this.font, selected.getName(), left + 26.0F, top + 8.0F, Theme.TEXT, true);
		UiKit.toggle(graphics, left + width - TOGGLE_W - 10.0F, top + 7.0F, TOGGLE_W, TOGGLE_H,
				selected.isEnabled() ? 1.0F : 0.0F, accent);

		for (int i = 0; i < 2; i++) {
			List<String> lines = UiKit.wrap(this.font, selected.getDescription(), (int) (width - 24.0F));
			if (i < lines.size()) {
				Render2D.text(graphics, this.font, lines.get(i), left + 9.0F, top + 21.0F + i * 10.0F, Theme.TEXT_MUTED, false);
			}
		}
		Render2D.textRight(graphics, this.font, selected.isEnabled() ? "ENABLED" : "DISABLED",
				left + width - 10.0F, top + 21.0F, selected.isEnabled() ? accent : Theme.TEXT_MUTED, false);
		Render2D.rect(graphics, left + 8.0F, top + 40.0F, width - 16.0F, 1.0F, Theme.DIVIDER);

		// Bind row
		float rowY = top + 45.0F;
		boolean bindHovered = UiKit.inside(mouseX, mouseY, left + 6.0F, rowY, width - 12.0F, SETTING_ROW);
		Render2D.roundedRect(graphics, left + 6.0F, rowY, width - 12.0F, SETTING_ROW, 4.0F,
				bindHovered ? Theme.ROW_HOVER : Theme.ROW);
		Render2D.text(graphics, this.font, "Keybind", left + 10.0F, rowY + 5.5F, Theme.TEXT_DIM, false);
		String bind = listening == selected ? "press a key\u2026"
				: selected.getKeyCode() > 0 ? Input.keyName(selected.getKeyCode()) : "unbound";
		Render2D.textRight(graphics, this.font, bind, left + width - 11.0F, rowY + 5.5F,
				listening == selected ? Theme.CYAN : Theme.TEXT, true);
		rowY += SETTING_ROW + 3.0F;

		List<Setting<?>> settings = new ArrayList<>();
		for (Setting<?> setting : selected.getSettings()) {
			if (setting.isVisible()) {
				settings.add(setting);
			}
		}
		if (settings.isEmpty()) {
			Render2D.text(graphics, this.font, "No settings", left + 10.0F, rowY + 5.0F, Theme.TEXT_MUTED, false);
			return;
		}

		float bottom = bodyBottom() - 8.0F;
		float usable = bottom - rowY;
		int rows = 0;
		float cursor = rowY;
		for (int index = settingScroll; index < settings.size(); index++) {
			Setting<?> setting = settings.get(index);
			float needed = SETTING_ROW + (setting instanceof ColorSetting color && expandedColors.contains(color) ? 4 * 11.0F : 0.0F);
			if (cursor + needed > bottom) {
				break;
			}
			cursor += needed;
			rows++;
		}
		int maxScroll = Math.max(0, settings.size() - rows);
		settingScroll = Math.max(0, Math.min(maxScroll, settingScroll));

		float drawY = rowY;
		for (int index = settingScroll; index < settings.size(); index++) {
			Setting<?> setting = settings.get(index);
			float needed = SETTING_ROW + (setting instanceof ColorSetting color && expandedColors.contains(color) ? 4 * 11.0F : 0.0F);
			if (drawY + needed > bottom) {
				break;
			}
			drawSettingRow(graphics, setting, left + 6.0F, drawY, width - 12.0F, accent, mouseX, mouseY);
			drawY += needed;
		}

		if (maxScroll > 0) {
			float thumbHeight = Math.max(16.0F, usable * (rows / (float) settings.size()));
			float offset = (usable - thumbHeight) * (settingScroll / (float) maxScroll);
			Render2D.scrollbar(graphics, left + width - 3.0F, rowY, usable - 2.0F, offset, thumbHeight,
					Theme.withAlpha(accent, 0.10F), Theme.withAlpha(accent, 0.75F));
		}
	}

	private void drawSettingRow(GuiGraphicsExtractor graphics, Setting<?> setting, float x, float y, float width,
			int accent, int mouseX, int mouseY) {
		boolean hovered = UiKit.inside(mouseX, mouseY, x, y, width, SETTING_ROW);
		Render2D.roundedRect(graphics, x, y, width, SETTING_ROW, 4.0F, hovered ? Theme.ROW_HOVER : Theme.ROW);
		Render2D.text(graphics, this.font, UiKit.ellipsize(this.font, setting.getName(), width * 0.46F),
				x + 4.0F, y + 5.5F, Theme.TEXT_DIM, false);

		float right = x + width - 4.0F;
		if (setting instanceof BooleanSetting toggle) {
			UiKit.toggle(graphics, right - TOGGLE_W, y + (SETTING_ROW - TOGGLE_H) / 2.0F, TOGGLE_W, TOGGLE_H,
					toggle.getValue() ? 1.0F : 0.0F, accent);
		} else if (setting instanceof DoubleSetting number) {
			float valueWidth = this.font.width(number.displayValue()) + 6.0F;
			float trackWidth = Math.max(24.0F, width * 0.48F - valueWidth);
			float trackX = right - valueWidth - trackWidth;
			UiKit.slider(graphics, trackX, y + SETTING_ROW / 2.0F, trackWidth, (float) number.getFraction(), accent,
					draggingSetting == setting || hovered);
			Render2D.textRight(graphics, this.font, number.displayValue(), right, y + 5.5F, Theme.TEXT, true);
		} else if (setting instanceof IntSetting number) {
			float valueWidth = this.font.width(number.displayValue()) + 6.0F;
			float trackWidth = Math.max(24.0F, width * 0.48F - valueWidth);
			float trackX = right - valueWidth - trackWidth;
			UiKit.slider(graphics, trackX, y + SETTING_ROW / 2.0F, trackWidth, (float) number.getFraction(), accent,
					draggingSetting == setting || hovered);
			Render2D.textRight(graphics, this.font, number.displayValue(), right, y + 5.5F, Theme.TEXT, true);
		} else if (setting instanceof EnumSetting<?> enumSetting) {
			String label = enumSetting.displayValue();
			float chipWidth = UiKit.chipWidth(this.font, label);
			UiKit.chip(graphics, this.font, right - chipWidth, y + (SETTING_ROW - 10.0F) / 2.0F, label, accent);
		} else if (setting instanceof ColorSetting color) {
			float size = 11.0F;
			float swatchX = right - size;
			Render2D.roundedRect(graphics, swatchX, y + (SETTING_ROW - size) / 2.0F, size, size, 3.0F, color.getValue() | 0xFF000000);
			Render2D.roundedOutline(graphics, swatchX, y + (SETTING_ROW - size) / 2.0F, size, size, 3.0F, 0x66FFFFFF, 1.0F);
			if (expandedColors.contains(color)) {
				drawColorChannels(graphics, color, x + 6.0F, y + SETTING_ROW, width - 12.0F);
			}
		} else if (setting instanceof StringSetting text) {
			boolean editing = editingSetting == text;
			String shown = editing ? editBuffer : text.getValue();
			if (shown.isEmpty()) {
				shown = editing ? "" : "(empty)";
			}
			Render2D.textRight(graphics, this.font, UiKit.ellipsize(this.font, shown + (editing ? "|" : ""), width * 0.5F),
					right, y + 5.5F, editing ? Theme.CYAN : Theme.TEXT_MUTED, true);
		} else {
			Render2D.textRight(graphics, this.font, setting.displayValue(), right, y + 5.5F, Theme.TEXT_MUTED, false);
		}

		if (hovered && !setting.getDescription().isEmpty()) {
			tooltipTitle = setting.getName();
			tooltipBody = setting.getDescription();
		}
	}

	/** RGBA channel sliders with gradient tracks and numeric read-outs. */
	private void drawColorChannels(GuiGraphicsExtractor graphics, ColorSetting color, float x, float y, float width) {
		String[] labels = {"R", "G", "B", "A"};
		int[] values = color.getRgba();
		int[] tracks = {0xFFFF5D5D, 0xFF54E39B, 0xFF6FB6FF, 0xFFB0AAC8};
		for (int channel = 0; channel < 4; channel++) {
			float rowY = y + channel * 11.0F;
			Render2D.text(graphics, this.font, labels[channel], x, rowY + 1.0F, tracks[channel], false);
			float trackX = x + 11.0F;
			float trackWidth = width - 42.0F;
			Render2D.roundedRect(graphics, trackX, rowY + 3.0F, trackWidth, 4.0F, 2.0F, 0x55000000);
			Render2D.roundedRect(graphics, trackX, rowY + 3.0F, trackWidth * (values[channel] / 255.0F), 4.0F, 2.0F, tracks[channel]);
			Render2D.circle(graphics, trackX + trackWidth * (values[channel] / 255.0F), rowY + 5.0F, 2.6F, 0xFFFFFFFF);
			Render2D.textRight(graphics, this.font, String.valueOf(values[channel]), x + width, rowY + 1.0F,
					Theme.TEXT_DIM, false);
		}
	}

	private void drawFooter(GuiGraphicsExtractor graphics, float x0, float y0, int mouseX, int mouseY) {
		float top = bodyBottom();
		Render2D.rect(graphics, x0 + 1.0F, top, WINDOW_WIDTH - 2.0F, 1.0F, Theme.DIVIDER);

		float chipY = top + 8.0F;
		String profile = ConfigManager.get().getActiveProfile();
		float profileWidth = Math.max(64.0F, UiKit.chipWidth(this.font, "profile: " + profile));
		boolean profileHover = UiKit.inside(mouseX, mouseY, x0 + 12.0F, chipY, profileWidth, 12.0F);
		UiKit.chip(graphics, this.font, x0 + 12.0F, chipY, "profile: " + profile,
				profileHover ? Theme.ACCENT_SOFT : Theme.TEXT_MUTED);

		float buttonWidth = 50.0F;
		float buttonHeight = 15.0F;
		float buttonY = top + 6.5F;
		float right = x0 + WINDOW_WIDTH - 12.0F;
		UiKit.button(graphics, this.font, right - buttonWidth, buttonY, buttonWidth, buttonHeight, "Reload",
				UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight), Theme.CYAN);
		right -= buttonWidth + 6.0F;
		UiKit.button(graphics, this.font, right - buttonWidth, buttonY, buttonWidth, buttonHeight, "Save",
				UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight), Theme.SUCCESS);
		right -= buttonWidth + 6.0F;
		UiKit.button(graphics, this.font, right - buttonWidth, buttonY, buttonWidth, buttonHeight, "HUD",
				UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight), Theme.ACCENT);
		right -= buttonWidth + 6.0F;
		UiKit.button(graphics, this.font, right - buttonWidth, buttonY, buttonWidth, buttonHeight, "Panic",
				UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, buttonHeight), Theme.DANGER);
	}

	// ------------------------------------------------------------------
	// Input
	// ------------------------------------------------------------------
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = GuiInput.mouseX(event);
		double mouseY = GuiInput.mouseY(event);
		int x0 = windowX();
		int y0 = windowY();

		// Close button
		if (UiKit.inside(mouseX, mouseY, x0 + WINDOW_WIDTH - 32.0F, y0 + 9.0F, 22.0F, 20.0F)) {
			onClose();
			return true;
		}
		// Search field
		float searchWidth = 172.0F;
		float searchX = x0 + WINDOW_WIDTH - searchWidth - 44.0F;
		if (UiKit.inside(mouseX, mouseY, searchX, y0 + 10.0F, searchWidth, 18.0F)) {
			commitEdit();
			searchFocused = true;
			return true;
		}
		searchFocused = false;

		// Rail
		float rowY = bodyTop() + 8.0F;
		for (Category value : Category.values()) {
			if (UiKit.inside(mouseX, mouseY, x0 + 9.0F, rowY, RAIL - 22.0F, 22.0F)) {
				commitEdit();
				category = value;
				search = "";
				listScroll = 0;
				settingScroll = 0;
				refreshFilter();
				selected = filtered.isEmpty() ? null : filtered.get(0);
				return true;
			}
			rowY += 24.0F;
		}

		// Module list
		float left = listX() + 6.0F;
		float width = LIST - 14.0F;
		for (int index = listScroll; index < filtered.size(); index++) {
			float y = listRowY(index);
			if (y > bodyBottom() - ROW) {
				break;
			}
			if (UiKit.inside(mouseX, mouseY, left, y, width, ROW - 2.0F)) {
				Module module = filtered.get(index);
				boolean toggled = UiKit.inside(mouseX, mouseY, left + width - TOGGLE_W - 5.0F,
						y + (ROW - 2.0F - TOGGLE_H) / 2.0F, TOGGLE_W, TOGGLE_H);
				if (GuiInput.isRightClick(event) || toggled) {
					commitEdit();
					selected = module;
					module.toggle();
				} else if (module == selected) {
					module.toggle();
				} else {
					commitEdit();
					selected = module;
					settingScroll = 0;
				}
				return true;
			}
		}

		// Inspector
		if (selected != null) {
			float inspectorLeft = inspectorX();
			float inspectorW = inspectorWidth();
			float top = bodyTop() + 8.0F;
			int accent = selected.getCategory().getAccentColor();

			if (UiKit.inside(mouseX, mouseY, inspectorLeft + inspectorW - TOGGLE_W - 10.0F, top + 7.0F, TOGGLE_W, TOGGLE_H)) {
				selected.toggle();
				return true;
			}
			float bindY = top + 45.0F;
			if (UiKit.inside(mouseX, mouseY, inspectorLeft + 6.0F, bindY, inspectorW - 12.0F, SETTING_ROW)) {
				listening = listening == selected ? null : selected;
				return true;
			}

			float rowY2 = bindY + SETTING_ROW + 3.0F;
			float bottom = bodyBottom() - 8.0F;
			List<Setting<?>> settings = new ArrayList<>();
			for (Setting<?> setting : selected.getSettings()) {
				if (setting.isVisible()) {
					settings.add(setting);
				}
			}
			for (int index = settingScroll; index < settings.size(); index++) {
				Setting<?> setting = settings.get(index);
				float needed = SETTING_ROW + (setting instanceof ColorSetting color && expandedColors.contains(color) ? 4 * 11.0F : 0.0F);
				if (rowY2 + needed > bottom) {
					break;
				}
				if (UiKit.inside(mouseX, mouseY, inspectorLeft + 6.0F, rowY2, inspectorW - 12.0F, SETTING_ROW)) {
					handleSettingClick(setting, mouseX, inspectorLeft + 6.0F, inspectorW - 12.0F, GuiInput.isRightClick(event));
					return true;
				}
				if (setting instanceof ColorSetting color && expandedColors.contains(color)) {
					float channelsTop = rowY2 + SETTING_ROW;
					float channelY = (float) mouseY - channelsTop;
					int channel = (int) (channelY / 11.0F);
					if (channel >= 0 && channel < 4 && channelY >= 0.0F) {
						draggingColor = color;
						draggingChannel = channel;
						updateColorDrag(color, channel, mouseX, inspectorLeft + 6.0F, inspectorW - 12.0F);
						return true;
					}
				}
				rowY2 += needed;
			}
			// consume clicks inside the inspector so they never fall through
			if (UiKit.inside(mouseX, mouseY, inspectorLeft, bodyTop() + 8.0F, inspectorW, bodyBottom() - bodyTop())) {
				return true;
			}
		}

		// Footer
		float top = bodyBottom();
		float buttonWidth = 50.0F;
		float buttonY = top + 6.5F;
		float right = x0 + WINDOW_WIDTH - 12.0F;
		if (UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, 15.0F)) {
			ConfigManager.get().loadProfile(ConfigManager.get().getActiveProfile());
			com.lumin.utils.Notifications.info("Config reloaded");
			return true;
		}
		right -= buttonWidth + 6.0F;
		if (UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, 15.0F)) {
			ConfigManager.get().save();
			com.lumin.utils.Notifications.success("Config saved");
			return true;
		}
		right -= buttonWidth + 6.0F;
		if (UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, 15.0F)) {
			ConfigManager.get().save();
			this.minecraft.gui.setScreen(new HudEditorScreen());
			return true;
		}
		right -= buttonWidth + 6.0F;
		if (UiKit.inside(mouseX, mouseY, right - buttonWidth, buttonY, buttonWidth, 15.0F)) {
			for (Module module : ModuleManager.get().getModules()) {
				if (module.isEnabled()) {
					module.setEnabled(false);
				}
			}
			com.lumin.utils.Notifications.warn("Panic", "Every module disabled");
			return true;
		}
		String profile = ConfigManager.get().getActiveProfile();
		float profileWidth = Math.max(64.0F, UiKit.chipWidth(this.font, "profile: " + profile));
		if (UiKit.inside(mouseX, mouseY, x0 + 12.0F, top + 8.0F, profileWidth, 12.0F)) {
			cycleProfile();
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	private void cycleProfile() {
		List<String> profiles = ConfigManager.get().availableProfiles();
		if (profiles.isEmpty()) {
			return;
		}
		int current = profiles.indexOf(ConfigManager.get().getActiveProfile());
		String next = profiles.get((current + 1) % profiles.size());
		ConfigManager.get().loadProfile(next);
		refreshFilter();
		com.lumin.utils.Notifications.info("Profile: " + next);
	}

	private void handleSettingClick(Setting<?> setting, double mouseX, float x, float width, boolean rightClick) {
		if (setting instanceof BooleanSetting toggle) {
			toggle.toggle();
		} else if (setting instanceof DoubleSetting number) {
			number.setFraction(sliderFraction(mouseX, x, width));
			draggingSetting = setting;
		} else if (setting instanceof IntSetting number) {
			number.setFraction(sliderFraction(mouseX, x, width));
			draggingSetting = setting;
		} else if (setting instanceof EnumSetting<?> enumSetting) {
			cycleEnum(enumSetting, rightClick ? -1 : 1);
		} else if (setting instanceof ColorSetting color) {
			if (!expandedColors.remove(color)) {
				expandedColors.add(color);
			}
		} else if (setting instanceof StringSetting text) {
			commitEdit();
			editingSetting = text;
			editBuffer = text.getValue();
		}
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private void cycleEnum(EnumSetting setting, int direction) {
		setting.cycle(direction);
	}

	private double sliderFraction(double mouseX, float x, float width) {
		float valueWidth = 34.0F;
		float trackWidth = Math.max(10.0F, width * 0.48F - valueWidth);
		float trackX = x + width - 4.0F - valueWidth - trackWidth;
		return (mouseX - trackX) / trackWidth;
	}

	private void updateColorDrag(ColorSetting color, int channel, double mouseX, float x, float width) {
		float trackX = x + 11.0F;
		float trackWidth = Math.max(10.0F, width - 42.0F);
		int value = (int) Math.round(255.0D * Math.max(0.0D, Math.min(1.0D, (mouseX - trackX) / trackWidth)));
		int[] rgba = color.getRgba();
		rgba[channel] = value;
		color.setValue((rgba[3] << 24) | (rgba[0] << 16) | (rgba[1] << 8) | rgba[2]);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		draggingSetting = null;
		draggingColor = null;
		draggingChannel = -1;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		double mouseX = GuiInput.mouseX(event);
		float x = inspectorX() + 6.0F;
		float width = inspectorWidth() - 12.0F;
		if (draggingSetting instanceof DoubleSetting number) {
			number.setFraction(sliderFraction(mouseX, x, width));
			return true;
		}
		if (draggingSetting instanceof IntSetting number) {
			number.setFraction(sliderFraction(mouseX, x, width));
			return true;
		}
		if (draggingColor != null && draggingChannel >= 0) {
			updateColorDrag(draggingColor, draggingChannel, mouseX, x, width);
			return true;
		}
		return super.mouseDragged(event, deltaX, deltaY);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		int step = (int) Math.signum(verticalAmount);
		if (mouseX >= inspectorX()) {
			settingScroll -= step;
		} else if (mouseX >= listX()) {
			listScroll -= step;
		} else {
			return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
		}
		return true;
	}

	private void commitEdit() {
		if (editingSetting != null) {
			editingSetting.setValue(editBuffer);
			editingSetting = null;
			editBuffer = "";
		}
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (searchFocused) {
			String typed = event.codepointAsString();
			if (typed != null && !typed.isEmpty() && search.length() < 32) {
				search += typed;
				listScroll = 0;
				refreshFilter();
			}
			return true;
		}
		if (editingSetting != null) {
			String typed = event.codepointAsString();
			if (typed != null && !typed.isEmpty() && editBuffer.length() < editingSetting.getMaxLength()) {
				editBuffer += typed;
			}
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = GuiInput.key(event);
		if (searchFocused) {
			if (key == 256) {
				if (!search.isEmpty()) {
					search = "";
					refreshFilter();
				} else {
					searchFocused = false;
				}
				return true;
			}
			if (key == 259 && !search.isEmpty()) {
				search = search.substring(0, search.length() - 1);
				refreshFilter();
				return true;
			}
			if (key == 257) {
				searchFocused = false;
				return true;
			}
			return true;
		}
		if (editingSetting != null) {
			if (key == 256) {
				editingSetting = null;
				editBuffer = "";
				return true;
			}
			if (key == 257 || key == 335) {
				commitEdit();
				return true;
			}
			if (key == 259 && !editBuffer.isEmpty()) {
				editBuffer = editBuffer.substring(0, editBuffer.length() - 1);
				return true;
			}
			return true;
		}
		if (listening != null) {
			if (key == 256) {
				listening.clearKeyCode();
			} else {
				listening.setKeyCode(key);
			}
			listening = null;
			return true;
		}
		if (key == 256) {
			onClose();
			return true;
		}
		if (key == 265) {
			listScroll--;
			return true;
		}
		if (key == 264) {
			listScroll++;
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		commitEdit();
		ConfigManager.get().save();
		super.onClose();
	}
}
