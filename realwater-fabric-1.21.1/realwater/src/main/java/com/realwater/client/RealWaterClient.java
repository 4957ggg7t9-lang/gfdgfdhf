package com.realwater.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.fluid.Fluids;

public class RealWaterClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		FluidRenderHandlerRegistry.INSTANCE.register(
			Fluids.WATER, Fluids.FLOWING_WATER, new RealisticWaterHandler());
	}
}
