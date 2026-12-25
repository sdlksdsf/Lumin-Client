package com.lumin.gui;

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
 * Lumin's click GUI: category rail, module list and a contextual settings
 * inspector, all drawn through the vanilla GUI layer.
 */
public class ClickGuiScreen extends Screen {
	private static final int PANEL_WIDTH = 512;
	private static final int PANEL_HEIGHT = 300;
	private static final int HEADER_HEIGHT = 30;
	private static final int FOOTER_HEIGHT = 20;
	private static final int RAIL_WIDTH = 96;
	private static final int LIST_WIDTH = 182;
	private static final int ROW = 17;
	private static final int SETTING_ROW = 15;

	private final Set<Setting<?>> expandedColors = new HashSet<>();

	private long openedAt;
	private Category category = Category.COMBAT;
	private Module selected;
	private int listScroll;
	private int settingScroll;

	private Module listening;
	private StringSetting editingSetting;
	private String editBuffer = "";
	private Setting<?> draggingSetting;
	private ColorSetting draggingColor;
	private int draggingChannel = -1;

	public ClickGuiScreen() {
		super(Component.literal("Lumin"));
	}

	@Override
	protected void init() {
		openedAt = System.currentTimeMillis();
		if (selected == null) {
			List<Module> modules = ModuleManager.get().byCategory(category);
			selected = modules.isEmpty() ? null : modules.get(0);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ------------------------------------------------------------------
	// Layout helpers
	// ------------------------------------------------------------------
	private int panelX() {
		return (this.width - PANEL_WIDTH) / 2;
	}

	private int panelY() {
		return (this.height - PANEL_HEIGHT) / 2;
	}

	private int bodyTop() {
		return panelY() + HEADER_HEIGHT;
	}

	private int bodyBottom() {
		return panelY() + PANEL_HEIGHT - FOOTER_HEIGHT;
	}

	private int listX() {
		return panelX() + RAIL_WIDTH;
	}

	private int settingsX() {
		return listX() + LIST_WIDTH + 6;
	}

	private int settingsWidth() {
		return PANEL_WIDTH - RAIL_WIDTH - LIST_WIDTH - 12;
	}

	private float animation() {
		return Math.min(1.0F, (System.currentTimeMillis() - openedAt) / 170.0F);
	}

	private boolean inside(double mouseX, double mouseY, float x, float y, float width, float height) {
		return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
	}

	// ------------------------------------------------------------------
	// Rendering
	// ------------------------------------------------------------------
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		float animation = animation();
		Render2D.dim(graphics, this.width, this.height, 0.55F * animation);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		float animation = animation();
		float slide = (1.0F - animation) * 10.0F;
		int x0 = panelX();
		int y0 = (int) (panelY() + slide);

		// Panel shadow + body
		Render2D.roundedRect(graphics, x0 + 3.0F, y0 + 4.0F, PANEL_WIDTH, PANEL_HEIGHT, 8.0F, 0x50000000);
		Render2D.roundedRect(graphics, x0, y0, PANEL_WIDTH, PANEL_HEIGHT, 8.0F, Render2D.scaleAlpha(Theme.PANEL, animation));
		Render2D.outline(graphics, x0, y0, PANEL_WIDTH, PANEL_HEIGHT, Render2D.scaleAlpha(Theme.OUTLINE, animation), 1.0F);

		drawHeader(graphics, x0, y0, mouseX, mouseY);
		drawRail(graphics, x0, y0, mouseX, mouseY);
		drawModules(graphics, x0, y0, mouseX, mouseY);
		drawSettings(graphics, x0, y0, mouseX, mouseY);
		drawFooter(graphics, x0, y0, mouseX, mouseY);
	}

	private void drawHeader(GuiGraphicsExtractor graphics, int x0, int y0, int mouseX, int mouseY) {
		Render2D.roundedRect(graphics, x0, y0, PANEL_WIDTH, HEADER_HEIGHT, 8.0F, Theme.PANEL_HEADER);
		Render2D.rect(graphics, x0, y0 + HEADER_HEIGHT - 1.0F, PANEL_WIDTH, 1.0F, 0x33FFFFFF);

		Render2D.gradientText(graphics, this.font, "LUMIN", x0 + 12.0F, y0 + 8.0F, Theme.ACCENT, Theme.CYAN, true);
		Render2D.text(graphics, this.font, "v" + com.lumin.LuminClient.VERSION, x0 + 58.0F, y0 + 9.0F, Theme.TEXT_MUTED, false);

		String subtitle = category.getDisplayName() + "  \u2022  " + ModuleManager.get().byCategory(category).size() + " modules";
		Render2D.textRight(graphics, this.font, subtitle, x0 + PANEL_WIDTH - 12.0F, y0 + 9.0F, Theme.TEXT_DIM, false);
	}

	private void drawRail(GuiGraphicsExtractor graphics, int x0, int y0, int mouseX, int mouseY) {
		Render2D.rect(graphics, x0 + 1.0F, bodyTop(), RAIL_WIDTH - 1.0F, bodyBottom() - bodyTop(), 0x22000000);
		float rowY = bodyTop() + 6.0F;
		for (Category value : Category.values()) {
			boolean active = value == category;
			boolean hovered = inside(mouseX, mouseY, x0 + 5.0F, rowY, RAIL_WIDTH - 12.0F, ROW - 2.0F);
			float left = x0 + 6.0F;
			float width = RAIL_WIDTH - 14.0F;

			if (active || hovered) {
				Render2D.roundedRect(graphics, left, rowY, width, ROW - 3.0F, 4.0F,
						active ? Render2D.scaleAlpha(value.getAccentColor(), 0.24F) : 0x18FFFFFF);
			}
			if (active) {
				Render2D.roundedRect(graphics, left, rowY + 1.0F, 2.0F, ROW - 5.0F, 1.0F, value.getAccentColor());
			}
			Render2D.text(graphics, this.font, value.getDisplayName(), left + 7.0F, rowY + 3.0F,
					active ? Theme.TEXT : hovered ? Theme.TEXT_DIM : Theme.TEXT_MUTED, true);

			int count = ModuleManager.get().byCategory(value).size();
			Render2D.textRight(graphics, this.font, String.valueOf(count), left + width - 5.0F, rowY + 3.0F, Theme.TEXT_MUTED, false);
			rowY += ROW - 1.0F;
		}
	}

	private void drawModules(GuiGraphicsExtractor graphics, int x0, int y0, int mouseX, int mouseY) {
		float left = listX();
		float top = bodyTop() + 4.0F;
		float width = LIST_WIDTH - 6.0F;
		int visibleRows = (bodyBottom() - bodyTop() - 10) / ROW;

		Render2D.text(graphics, this.font, category.getDisplayName().toUpperCase(), left + 2.0F, top - 1.0F, Theme.TEXT_MUTED, false);
		float rowY = top + 11.0F;
		List<Module> modules = ModuleManager.get().byCategory(category);

		int maxScroll = Math.max(0, modules.size() - visibleRows);
		listScroll = Math.max(0, Math.min(maxScroll, listScroll));

		for (int index = listScroll; index < Math.min(modules.size(), listScroll + visibleRows); index++) {
			Module module = modules.get(index);
			boolean hovered = inside(mouseX, mouseY, left, rowY, width, ROW - 2.0F);
			boolean active = module == selected;

			int background = active ? 0x309B7BFF : hovered ? 0x14FFFFFF : 0x00000000;
			if ((background >>> 24) != 0) {
				Render2D.roundedRect(graphics, left, rowY, width, ROW - 3.0F, 3.0F, background);
			}
			if (module.isEnabled()) {
				Render2D.circle(graphics, left + 6.0F, rowY + 6.5F, 2.2F, module.getCategory().getAccentColor());
			}
			Render2D.text(graphics, this.font, module.getName(), left + 13.0F, rowY + 3.0F,
					module.isEnabled() ? Theme.TEXT : Theme.TEXT_DIM, true);

			String info = module.getInfo();
			if (!info.isEmpty()) {
				Render2D.textRight(graphics, this.font, info, left + width - 6.0F, rowY + 3.0F, Theme.TEXT_MUTED, false);
			}
			if (module.getKeyCode() > 0) {
				Render2D.textRight(graphics, this.font, Input.keyName(module.getKeyCode()),
						left + width - 6.0F, rowY - 4.0F, 0x50FFFFFF, false);
			}
			rowY += ROW;
		}

		if (modules.isEmpty()) {
			Render2D.text(graphics, this.font, "No modules", left + 4.0F, top + 12.0F, Theme.TEXT_MUTED, false);
		}
		if (maxScroll > 0) {
			float trackHeight = bodyBottom() - top - 24.0F;
			float thumbHeight = Math.max(18.0F, trackHeight * (visibleRows / (float) modules.size()));
			float offset = (trackHeight - thumbHeight) * (listScroll / (float) maxScroll);
			Render2D.scrollbar(graphics, left + LIST_WIDTH - 4.0F, top + 12.0F, trackHeight, offset, thumbHeight, 0x22000000, Theme.ACCENT);
		}
	}

	private void drawSettings(GuiGraphicsExtractor graphics, int x0, int y0, int mouseX, int mouseY) {
		float left = settingsX();
		float top = bodyTop() + 4.0F;
		float width = settingsWidth();

		Render2D.roundedRect(graphics, left - 3.0F, top - 3.0F, width + 4.0F, bodyBottom() - top - 1.0F, 5.0F, 0x1E000000);

		if (selected == null) {
			Render2D.textCentered(graphics, this.font, "Select a module", left + width / 2.0F, top + 30.0F, Theme.TEXT_MUTED, false);
			return;
		}

		Render2D.text(graphics, this.font, selected.getName(), left + 3.0F, top + 1.0F, Theme.TEXT, true);
		Render2D.textRight(graphics, this.font, selected.isEnabled() ? "ENABLED" : "DISABLED", left + width - 3.0F, top + 1.0F,
				selected.isEnabled() ? Theme.SUCCESS : Theme.TEXT_MUTED, false);

		String description = selected.getDescription();
		if (description.length() > 44) {
			description = description.substring(0, 43) + "\u2026";
		}
		Render2D.text(graphics, this.font, description, left + 3.0F, top + 11.0F, Theme.TEXT_MUTED, false);
		Render2D.rect(graphics, left + 3.0F, top + 21.0F, width - 6.0F, 1.0F, Theme.DIVIDER);

		// Keybind row
		float rowY = top + 26.0F;
		boolean bindHovered = inside(mouseX, mouseY, left + 3.0F, rowY, width - 6.0F, SETTING_ROW);
		Render2D.roundedRect(graphics, left + 3.0F, rowY, width - 6.0F, SETTING_ROW, 3.0F, bindHovered ? 0x1AFFFFFF : 0x0E000000);
		Render2D.text(graphics, this.font, "Bind", left + 6.0F, rowY + 4.0F, Theme.TEXT_DIM, false);
		String bindText = listening == selected ? "press a key\u2026" : Input.keyName(selected.getKeyCode());
		Render2D.textRight(graphics, this.font, bindText, left + width - 7.0F, rowY + 4.0F,
				listening == selected ? Theme.ACCENT : Theme.TEXT, true);
		rowY += SETTING_ROW + 2.0F;

		List<Setting<?>> settings = selected.getSettings().stream().filter(Setting::isVisible).toList();
		int visibleRows = (int) ((bodyBottom() - rowY - 4.0F) / SETTING_ROW);
		int maxScroll = Math.max(0, settings.size() - Math.max(1, visibleRows));
		settingScroll = Math.max(0, Math.min(maxScroll, settingScroll));

		for (int index = settingScroll; index < Math.min(settings.size(), settingScroll + Math.max(1, visibleRows)); index++) {
			Setting<?> setting = settings.get(index);
			drawSettingRow(graphics, setting, left + 3.0F, rowY, width - 6.0F, mouseX, mouseY);
			rowY += SETTING_ROW;
			if (setting instanceof ColorSetting color && expandedColors.contains(setting)) {
				rowY += 4 * 9.0F + 2.0F;
			}
		}

		if (maxScroll > 0) {
			float trackHeight = bodyBottom() - rowY + 20.0F;
			Render2D.scrollbar(graphics, left + width - 2.0F, rowY - 4.0F, Math.max(12.0F, trackHeight), 0.0F, 12.0F, 0x22000000, Theme.ACCENT);
		}
	}

	private void drawSettingRow(GuiGraphicsExtractor graphics, Setting<?> setting, float x, float y, float width, int mouseX, int mouseY) {
		boolean hovered = inside(mouseX, mouseY, x, y, width, SETTING_ROW);
		Render2D.roundedRect(graphics, x, y, width, SETTING_ROW, 3.0F, hovered ? 0x1AFFFFFF : 0x0C000000);
		Render2D.text(graphics, this.font, setting.getName(), x + 4.0F, y + 4.0F, Theme.TEXT_DIM, false);

		if (setting instanceof BooleanSetting toggle) {
			boolean on = toggle.getValue();
			float switchWidth = 16.0F;
			float switchX = x + width - switchWidth - 4.0F;
			Render2D.roundedRect(graphics, switchX, y + 3.5F, switchWidth, 8.0F, 4.0F,
					on ? Render2D.scaleAlpha(Theme.ACCENT, 0.9F) : 0x40FFFFFF);
			Render2D.circle(graphics, on ? switchX + switchWidth - 4.0F : switchX + 4.0F, y + 7.5F, 3.0F,
					on ? 0xFFFFFFFF : 0xFFB0AAC8);
		} else if (setting instanceof DoubleSetting number) {
			drawSlider(graphics, x, y, width, number.getFraction(), number.displayValue());
		} else if (setting instanceof IntSetting number) {
			drawSlider(graphics, x, y, width, number.getFraction(), number.displayValue());
		} else if (setting instanceof EnumSetting<?> enumSetting) {
			Render2D.textRight(graphics, this.font, enumSetting.displayValue(), x + width - 4.0F, y + 4.0F, Theme.ACCENT_SOFT, true);
			Render2D.text(graphics, this.font, "\u2039 \u203A", x + width - 62.0F, y + 4.0F, Theme.TEXT_MUTED, false);
		} else if (setting instanceof ColorSetting color) {
			float size = 8.0F;
			float swatchX = x + width - size - 4.0F;
			Render2D.roundedRect(graphics, swatchX, y + 3.5F, size, size, 2.0F, color.getValue() | 0xFF000000);
			Render2D.outline(graphics, swatchX, y + 3.5F, size, size, 0x50FFFFFF, 1.0F);
			if (expandedColors.contains(setting)) {
				drawColorChannels(graphics, color, x + 4.0F, y + SETTING_ROW, width - 8.0F);
			}
		} else if (setting instanceof StringSetting text) {
			boolean editing = editingSetting == text;
			String shown = editing ? editBuffer : text.getValue();
			if (shown.isEmpty()) {
				shown = editing ? "" : "(empty)";
			}
			if (shown.length() > 24) {
				shown = "\u2026" + shown.substring(shown.length() - 23);
			}
			Render2D.textRight(graphics, this.font, shown + (editing ? "|" : ""), x + width - 4.0F, y + 4.0F,
					editing ? Theme.ACCENT : Theme.TEXT_MUTED, true);
		} else {
			Render2D.textRight(graphics, this.font, setting.displayValue(), x + width - 4.0F, y + 4.0F, Theme.TEXT_MUTED, false);
		}
	}

	private void drawSlider(GuiGraphicsExtractor graphics, float x, float y, float width, double fraction, String value) {
		float labelWidth = this.font.width(value) + 8.0F;
		float trackX = x + 4.0F;
		float trackWidth = width - labelWidth - 12.0F;
		Render2D.rect(graphics, trackX, y + 6.0F, trackWidth, 3.0F, 0x40000000);
		Render2D.rect(graphics, trackX, y + 6.0F, (float) (trackWidth * fraction), 3.0F, Theme.ACCENT);
		Render2D.circle(graphics, (float) (trackX + trackWidth * fraction), y + 7.5F, 3.2F, 0xFFFFFFFF);
		Render2D.textRight(graphics, this.font, value, x + width - 4.0F, y + 4.0F, Theme.TEXT, true);
	}

	private void drawColorChannels(GuiGraphicsExtractor graphics, ColorSetting color, float x, float y, float width) {
		String[] labels = {"R", "G", "B", "A"};
		int[] values = color.getRgba();
		for (int channel = 0; channel < 4; channel++) {
			float rowY = y + channel * 9.0F;
			Render2D.text(graphics, this.font, labels[channel], x, rowY + 1.0F, Theme.TEXT_MUTED, false);
			float trackX = x + 10.0F;
			float trackWidth = width - 34.0F;
			Render2D.rect(graphics, trackX, rowY + 3.0F, trackWidth, 3.0F, 0x40000000);
			int channelColor = switch (channel) {
				case 0 -> 0xFFFF5D5D;
				case 1 -> 0xFF54E39B;
				case 2 -> 0xFF6FB6FF;
				default -> 0xFFB0AAC8;
			};
			Render2D.rect(graphics, trackX, rowY + 3.0F, trackWidth * (values[channel] / 255.0F), 3.0F, channelColor);
			Render2D.textRight(graphics, this.font, String.valueOf(values[channel]), x + width, rowY + 1.0F, Theme.TEXT_DIM, false);
		}
	}

	private void drawFooter(GuiGraphicsExtractor graphics, int x0, int y0, int mouseX, int mouseY) {
		float top = bodyBottom();
		Render2D.rect(graphics, x0 + 1.0F, top, PANEL_WIDTH - 2.0F, 1.0F, Theme.DIVIDER);
		Render2D.text(graphics, this.font, "profile: " + ConfigManager.get().getActiveProfile(),
				x0 + 10.0F, top + 6.0F, Theme.TEXT_MUTED, false);

		float buttonWidth = 46.0F;
		float buttonY = top + 3.0F;
		float hudX = x0 + PANEL_WIDTH - buttonWidth * 3 - 22.0F;
		float saveX = x0 + PANEL_WIDTH - buttonWidth * 2 - 16.0F;
		drawButton(graphics, hudX, buttonY, buttonWidth, 14.0F, "HUD", inside(mouseX, mouseY, hudX, buttonY, buttonWidth, 14.0F));
		drawButton(graphics, saveX, buttonY, buttonWidth, 14.0F, "Save", inside(mouseX, mouseY, saveX, buttonY, buttonWidth, 14.0F));
		drawButton(graphics, saveX + buttonWidth + 6.0F, buttonY, buttonWidth, 14.0F, "Reload",
				inside(mouseX, mouseY, saveX + buttonWidth + 6.0F, buttonY, buttonWidth, 14.0F));
	}

	private void drawButton(GuiGraphicsExtractor graphics, float x, float y, float width, float height, String label, boolean hovered) {
		Render2D.roundedRect(graphics, x, y, width, height, 3.0F, hovered ? 0x409B7BFF : 0x1AFFFFFF);
		Render2D.textCentered(graphics, this.font, label, x + width / 2.0F, y + 3.5F, hovered ? Theme.TEXT : Theme.TEXT_DIM, true);
	}

	// ------------------------------------------------------------------
	// Input
	// ------------------------------------------------------------------
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = GuiInput.mouseX(event);
		double mouseY = GuiInput.mouseY(event);
		int x0 = panelX();
		int y0 = panelY();

		// Category rail
		float rowY = bodyTop() + 6.0F;
		for (Category value : Category.values()) {
			if (inside(mouseX, mouseY, x0 + 6.0F, rowY, RAIL_WIDTH - 14.0F, ROW - 3.0F)) {
				commitEdit();
				category = value;
				listScroll = 0;
				settingScroll = 0;
				List<Module> modules = ModuleManager.get().byCategory(value);
				selected = modules.isEmpty() ? null : modules.get(0);
				return true;
			}
			rowY += ROW - 1.0F;
		}

		// Module list
		List<Module> modules = ModuleManager.get().byCategory(category);
		float listTop = bodyTop() + 15.0F;
		float listLeft = listX();
		for (int index = listScroll; index < modules.size(); index++) {
			float y = listTop + (index - listScroll) * ROW;
			if (y > bodyBottom() - ROW) {
				break;
			}
			if (inside(mouseX, mouseY, listLeft, y, LIST_WIDTH - 6.0F, ROW - 3.0F)) {
				Module module = modules.get(index);
				if (GuiInput.isRightClick(event)) {
					commitEdit();
					selected = module;
				} else {
					module.toggle();
				}
				return true;
			}
		}

		// Settings
		if (selected != null) {
			float left = settingsX();
			float width = settingsWidth();
			float settingsTop = bodyTop() + 30.0F;
			if (inside(mouseX, mouseY, left + 3.0F, settingsTop, width - 6.0F, SETTING_ROW)) {
				listening = listening == selected ? null : selected;
				return true;
			}

			List<Setting<?>> settings = selected.getSettings().stream().filter(Setting::isVisible).toList();
			float rowY2 = settingsTop + SETTING_ROW + 2.0F;
			for (Setting<?> setting : settings) {
				if (rowY2 > bodyBottom()) {
					break;
				}
				if (inside(mouseX, mouseY, left + 3.0F, rowY2, width - 6.0F, SETTING_ROW)) {
					handleSettingClick(setting, mouseX, left + 3.0F, width - 6.0F, GuiInput.isRightClick(event));
					return true;
				}
				rowY2 += SETTING_ROW;
				if (setting instanceof ColorSetting color && expandedColors.contains(color)) {
					float channelsTop = rowY2;
					int channel = (int) ((mouseY - channelsTop) / 9.0F);
					if (channel >= 0 && channel < 4 && mouseY >= channelsTop && mouseY <= channelsTop + 36.0F) {
						draggingColor = color;
						draggingChannel = channel;
						updateColorDrag(color, channel, mouseX, left + 3.0F, width - 6.0F);
						return true;
					}
					rowY2 += 4 * 9.0F + 2.0F;
				}
			}
		}

		// Footer buttons
		float top = bodyBottom();
		float buttonWidth = 46.0F;
		float hudX = x0 + PANEL_WIDTH - buttonWidth * 3 - 22.0F;
		float saveX = x0 + PANEL_WIDTH - buttonWidth * 2 - 16.0F;
		if (inside(mouseX, mouseY, hudX, top + 3.0F, buttonWidth, 14.0F)) {
			ConfigManager.get().save();
			this.minecraft.gui.setScreen(new HudEditorScreen());
			return true;
		}
		if (inside(mouseX, mouseY, saveX, top + 3.0F, buttonWidth, 14.0F)) {
			ConfigManager.get().save();
			com.lumin.utils.Notifications.success("Config saved");
			return true;
		}
		if (inside(mouseX, mouseY, saveX + buttonWidth + 6.0F, top + 3.0F, buttonWidth, 14.0F)) {
			ConfigManager.get().loadProfile(ConfigManager.get().getActiveProfile());
			com.lumin.utils.Notifications.info("Config reloaded");
			return true;
		}
		return super.mouseClicked(event, doubleClick);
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
		float valueLabelWidth = 34.0F;
		float trackX = x + 4.0F;
		float trackWidth = Math.max(10.0F, width - valueLabelWidth - 12.0F);
		return (mouseX - trackX) / trackWidth;
	}

	private void updateColorDrag(ColorSetting color, int channel, double mouseX, float x, float width) {
		float trackX = x + 10.0F;
		float trackWidth = Math.max(10.0F, width - 34.0F);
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
		float x = settingsX() + 3.0F;
		float width = settingsWidth() - 6.0F;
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
		if (mouseX >= settingsX()) {
			settingScroll -= (int) Math.signum(verticalAmount);
		} else if (mouseX >= listX()) {
			listScroll -= (int) Math.signum(verticalAmount);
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
		if (editingSetting != null) {
			int key = GuiInput.key(event);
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
			int key = GuiInput.key(event);
			if (key == 256) {
				listening.clearKeyCode();
			} else {
				listening.setKeyCode(key);
			}
			listening = null;
			return true;
		}
		if (GuiInput.key(event) == 256) {
			onClose();
			return true;
		}
		if (GuiInput.key(event) == 265) {
			listScroll--;
			return true;
		}
		if (GuiInput.key(event) == 264) {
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
