package com.lumin.modules.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import com.lumin.config.settings.BooleanSetting;
import com.lumin.config.settings.DoubleSetting;
import com.lumin.core.Category;
import com.lumin.core.Module;
import com.lumin.utils.MathUtil;
import com.lumin.utils.TargetUtil;

/**
 * Smoothly pulls the camera towards the best target inside a configurable cone.
 *
 * <p><b>Authorised use only.</b> Lumin is a private-world and testing client:
 * this module is off by default and is intended for singleplayer mechanics
 * testing, trainer maps and consented PvP practice servers.</p>
 */
public class AimAssist extends Module {
	private final DoubleSetting range = add(new DoubleSetting("Range", "Maximum aim distance", 4.5D, 1.0D, 12.0D, 0.1D, "m"));
	private final DoubleSetting fov = add(new DoubleSetting("FOV", "Cone the aim assist may lock onto", 60.0D, 5.0D, 180.0D, 1.0D, "\u00B0"));
	private final DoubleSetting speed = add(new DoubleSetting("Speed", "How quickly the camera follows the target", 35.0D, 1.0D, 100.0D, 1.0D, "%"));
	private final DoubleSetting maxStep = add(new DoubleSetting("Max Step", "Maximum rotation per tick", 18.0D, 1.0D, 45.0D, 1.0D, "\u00B0"));
	private final BooleanSetting vertical = add(new BooleanSetting("Vertical", "Also adjust pitch", true));
	private final BooleanSetting playersOnly = add(new BooleanSetting("Players Only", "Ignore non-player entities", true));
	private final BooleanSetting ignoreFriends = add(new BooleanSetting("Ignore Friends", "Never aim at friends", true));
	private final BooleanSetting requireClick = add(new BooleanSetting("On Click", "Only aim while attacking", true));

	private LivingEntity target;

	public AimAssist() {
		super("Aim Assist", "Smooth camera assistance (private / authorised testing)", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null) {
			target = null;
			return;
		}
		if (requireClick.getValue() && !mc.options.keyAttack.isDown()) {
			target = null;
			return;
		}

		target = TargetUtil.findTarget(range.getValue(), fov.getValue(), playersOnly.getValue(), ignoreFriends.getValue());
		if (target == null) {
			return;
		}
		TargetUtil.setLastTarget(target);

		Vec3 eye = mc.player.getEyePosition(1.0F);
		Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D);
		double dx = center.x - eye.x;
		double dy = center.y - eye.y;
		double dz = center.z - eye.z;
		double horizontal = Math.hypot(dx, dz);

		float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));

		float strength = (float) (speed.getValue() / 100.0D);
		float yawStep = MathUtil.angleDifference(mc.player.getYRot(), targetYaw) * strength;
		yawStep = (float) MathUtil.clamp(yawStep, -maxStep.getValue(), maxStep.getValue());
		mc.player.setYRot(mc.player.getYRot() + yawStep);

		if (vertical.getValue()) {
			float pitchStep = MathUtil.angleDifference(mc.player.getXRot(), targetPitch) * strength;
			pitchStep = (float) MathUtil.clamp(pitchStep, -maxStep.getValue(), maxStep.getValue());
			mc.player.setXRot((float) MathUtil.clamp(mc.player.getXRot() + pitchStep, -89.0D, 89.0D));
		}
	}

	@Override
	public String getInfo() {
		return target != null ? String.format("%.1fm", TargetUtil.distanceTo(target)) : "";
	}
}
