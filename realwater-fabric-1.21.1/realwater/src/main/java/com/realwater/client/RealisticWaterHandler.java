package com.realwater.client;

import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockRenderView;
import org.jetbrains.annotations.Nullable;

/** Vanilla water textures, but the colour darkens and shifts toward deep blue with column depth. */
public class RealisticWaterHandler extends SimpleFluidRenderHandler {
	private static final int DEFAULT_COLOR = 0x3F76E4;
	private static final int DEEP_COLOR = 0x04162E;
	private static final int MAX_DEPTH = 32;

	public RealisticWaterHandler() {
		super(WATER_STILL, WATER_FLOWING, WATER_OVERLAY, 0xFFFFFF);
	}

	@Override
	public int getFluidColor(@Nullable BlockRenderView view, @Nullable BlockPos pos, FluidState state) {
		if (view == null || pos == null) return DEFAULT_COLOR;

		int base = BiomeColors.getWaterColor(view, pos) & 0xFFFFFF;

		int depth = 0;
		BlockPos.Mutable m = pos.mutableCopy();
		while (depth < MAX_DEPTH && view.getFluidState(m.move(Direction.DOWN)).isIn(FluidTags.WATER)) {
			depth++;
		}

		// Beer-Lambert-style absorption: exponential approach to the deep colour.
		double t = (1.0 - Math.exp(-depth / 8.0)) * 0.8;
		return lerp(base, DEEP_COLOR, t);
	}

	private static int lerp(int a, int b, double t) {
		int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
		int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
		int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
		return (r << 16) | (g << 8) | bl;
	}
}
