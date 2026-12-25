package com.lumin.modules;

import com.lumin.core.Module;
import com.lumin.core.ModuleManager;
import com.lumin.hud.HudManager;
import com.lumin.hud.HudModule;
import com.lumin.hud.WorldOverlay;
import com.lumin.hud.widgets.ArmorHud;
import com.lumin.hud.widgets.CompassHud;
import com.lumin.hud.widgets.CoordinatesHud;
import com.lumin.hud.widgets.HitTimingHud;
import com.lumin.hud.widgets.KeystrokesHud;
import com.lumin.hud.widgets.ModuleListHud;
import com.lumin.hud.widgets.ReachHud;
import com.lumin.hud.widgets.StatsHud;
import com.lumin.hud.widgets.TargetHud;
import com.lumin.hud.widgets.TotemHud;
import com.lumin.hud.widgets.VelocityHud;
import com.lumin.hud.widgets.WatermarkHud;
import com.lumin.modules.combat.AimAssist;
import com.lumin.modules.combat.AutoClicker;
import com.lumin.modules.combat.CrystalInfo;
import com.lumin.modules.combat.InventoryManager;
import com.lumin.modules.combat.TotemManager;
import com.lumin.modules.esp.BlockEsp;
import com.lumin.modules.esp.DirectionalArrows;
import com.lumin.modules.esp.EntityEsp;
import com.lumin.modules.esp.ItemEsp;
import com.lumin.modules.esp.PlayerEsp;
import com.lumin.modules.esp.StorageEsp;
import com.lumin.modules.esp.Tracers;
import com.lumin.modules.misc.Performance;
import com.lumin.modules.visuals.CustomCrosshair;
import com.lumin.modules.visuals.Fullbright;
import com.lumin.modules.visuals.Trajectory;
import com.lumin.modules.visuals.Zoom;

/**
 * Central list of everything Lumin ships with. Keeping registration in one
 * place makes it trivial to audit what the client exposes.
 */
public final class ModuleRegistry {
	private ModuleRegistry() {
	}

	public static void registerAll(ModuleManager manager) {
		// --- HUD widgets --------------------------------------------------
		HudModule[] widgets = {
				new WatermarkHud(),
				new ModuleListHud(),
				new StatsHud(),
				new CoordinatesHud(),
				new CompassHud(),
				new KeystrokesHud(),
				new ArmorHud(),
				new TotemHud(),
				new TargetHud(),
				new ReachHud(),
				new VelocityHud(),
				new HitTimingHud(),
				new CustomCrosshair()
		};
		for (HudModule widget : widgets) {
			manager.register(widget);
			HudManager.get().addWidget(widget);
		}

		// --- World overlays (ESP / visualisers) ---------------------------
		Module[] overlays = {
				new PlayerEsp(),
				new EntityEsp(),
				new ItemEsp(),
				new StorageEsp(),
				new BlockEsp(),
				new DirectionalArrows(),
				new Tracers(),
				new CrystalInfo(),
				new Trajectory()
		};
		for (Module module : overlays) {
			manager.register(module);
			if (module instanceof WorldOverlay overlay) {
				HudManager.get().addOverlay(module, overlay);
			}
		}

		// --- Tick driven features ----------------------------------------
		Module[] features = {
				new AimAssist(),
				new AutoClicker(),
				new TotemManager(),
				new InventoryManager(),
				new Zoom(),
				new Fullbright(),
				new Performance(),
				new MacroModule()
		};
		for (Module module : features) {
			manager.register(module);
		}
	}
}
