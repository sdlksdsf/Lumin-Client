package com.lumin;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lumin Client bootstrap.
 *
 * <p>Toolchain probe build: this class only validates that the Gradle/Loom
 * configuration resolves against Minecraft 26.3 and that the client entrypoint
 * plus the HUD rendering surface compile. The full client is layered on top of
 * this entrypoint.</p>
 */
public class LuminClient implements ClientModInitializer {
	public static final String MOD_ID = "lumin";
	public static final Logger LOGGER = LoggerFactory.getLogger("Lumin");

	@Override
	public void onInitializeClient() {
		LOGGER.info("Lumin Client booting for Minecraft 26.3");
	}
}
