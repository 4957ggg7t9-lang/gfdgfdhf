package com.realwater;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RealWaterMod implements ModInitializer {
	public static final String MOD_ID = "realwater";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Physics is injected into Entity#baseTick via EntityMixin.
		LOGGER.info("RealWater loaded");
	}
}
