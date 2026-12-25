package com.lumin.hud.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

import com.lumin.core.Category;
import com.lumin.core.Theme;
import com.lumin.hud.HudModule;
import com.lumin.render.Render2D;

/**
 * FPS, ping and loaded-entity counters.
 */
public class StatsHud extends HudModule {
	public StatsHud() {
		super("Stats", "FPS, ping and entity counters", Category.HUD);
		setAnchor(0.008F, 0.02F);
		setEnabled(true, true);
	}

	private int ping() {
		if (mc.player == null || mc.getConnection() == null) {
			return -1;
		}
		PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		return info == null ? -1 : info.getLatency();
	}

	private int entities() {
		int count = 0;
		if (mc.level != null) {
			for (var ignored : mc.level.entitiesForRendering()) {
				count++;
			}
		}
		return count;
	}

	private String line() {
		int ping = ping();
		return "FPS " + mc.getFps() + "   PING " + (ping < 0 ? "--" : ping + "ms") + "   ENT " + entities();
	}

	@Override
	public float width() {
		return mc.font.width(line()) + 8.0F;
	}

	@Override
	public float height() {
		return 14.0F;
	}

	@Override
	public void render(GuiGraphicsExtractor graphics, float x, float y, float delta) {
		Render2D.roundedRect(graphics, x, y, width(), height(), 4.0F, Theme.PANEL);
		Render2D.roundedRect(graphics, x, y, 2.0F, height(), 1.0F, Theme.SUCCESS);
		Render2D.text(graphics, mc.font, line(), x + 6.0F, y + 3.5F, Theme.TEXT_DIM, true);
	}
}
