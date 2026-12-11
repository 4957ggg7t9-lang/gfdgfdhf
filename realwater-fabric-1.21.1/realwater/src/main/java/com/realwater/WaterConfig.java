package com.realwater;

/** Tuning constants. Units: 1 block = 1 m, 1 tick = 0.05 s. */
public final class WaterConfig {
	private WaterConfig() {}

	public static final double WATER_DENSITY = 1000.0;   // kg/m^3
	public static final double LIVING_DENSITY = 900.0;   // living bodies float (lungs); lower = floats higher
	public static final double UNDEAD_DENSITY = 1050.0;  // zombies, skeletons etc. sink slowly
	public static final double DRAG_COEFFICIENT = 1.0;
	/** Vanilla already damps movement in water, so scale our drag down to avoid double-dipping. */
	public static final double DRAG_SCALE = 0.35;
	/** 0 disables waves; 1 is default. */
	public static final double WAVE_AMPLITUDE = 1.0;
	public static final boolean ENABLE_RIPPLES = true;
}
