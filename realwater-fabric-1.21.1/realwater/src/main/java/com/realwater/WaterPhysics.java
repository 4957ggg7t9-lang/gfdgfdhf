package com.realwater;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.FlyingEntity;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.passive.BatEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class WaterPhysics {
	private WaterPhysics() {}

	private record Surface(double y, boolean still) {}

	private static final String[] HEAVY = {
		"ingot", "nugget", "ore", "diamond", "emerald", "netherite", "sword", "pickaxe", "axe", "shovel",
		"hoe", "helmet", "chestplate", "leggings", "boots", "stone", "cobble", "deepslate", "gravel", "sand",
		"dirt", "brick", "anvil", "iron", "gold", "copper", "coal", "obsidian", "glass"
	};

	/** Called from EntityMixin at the end of Entity#baseTick (client and server). */
	public static void apply(Entity e) {
		boolean living = e instanceof LivingEntity;
		boolean item = e instanceof ItemEntity;
		if (!living && !item) return;

		World w = e.getWorld();
		// Players are client-authoritative for movement: simulate on the client only.
		if (!w.isClient && e instanceof PlayerEntity) return;
		if (e.isSpectator() || e.hasVehicle() || e.hasNoGravity()) return;
		if (e instanceof PlayerEntity p && p.getAbilities().flying) return;
		if (e instanceof WaterCreatureEntity || e instanceof FlyingEntity || e instanceof BatEntity) return;
		if (!e.isTouchingWater()) return;

		Box box = e.getBoundingBox();
		double cx = (box.minX + box.maxX) * 0.5;
		double cz = (box.minZ + box.maxZ) * 0.5;

		Surface s = surface(w, cx, box.minY + 0.02, cz);
		if (s == null) s = surface(w, cx, (box.minY + box.maxY) * 0.5, cz);
		if (s == null) return;

		double surfaceY = s.y();
		if (s.still()) surfaceY += wave(cx, cz, w.getTime()) * WaterConfig.WAVE_AMPLITUDE;

		double height = box.getLengthY();
		double f = MathHelper.clamp((surfaceY - box.minY) / height, 0.0, 1.0);
		if (f <= 0.0) return;

		double rho = density(e);
		double g = item ? 0.04 : 0.08;          // vanilla gravity (blocks/tick^2)
		double vanillaNet = item ? 0.0005 : -0.005; // what vanilla already does in water

		// Archimedes: net accel = g * (rho_w * f / rho - 1). Subtract what vanilla applies already.
		double ay = g * (WaterConfig.WATER_DENSITY * f / rho - 1.0) - vanillaNet;
		if (ay < 0 && e.isOnGround()) ay = 0;

		Vec3d v = e.getVelocity().add(0, ay, 0);

		// Quadratic drag: F = 0.5 * rho_w * Cd * A * v^2
		double bboxVol = box.getLengthX() * box.getLengthY() * box.getLengthZ();
		double mass = rho * (living ? bboxVol * 0.12 : bboxVol); // living bodies fill ~12% of their hitbox
		double area = 0.6 * e.getWidth() * e.getHeight();
		double speed = v.length();
		if (speed > 1.0e-4 && mass > 1.0e-6) {
			double vms = speed * 20.0; // m/s
			double a = 0.5 * WaterConfig.WATER_DENSITY * WaterConfig.DRAG_COEFFICIENT * area * f * vms * vms / mass;
			double dv = a / 400.0 * WaterConfig.DRAG_SCALE; // m/s^2 -> blocks/tick per tick
			dv = Math.min(dv, speed * 0.6);
			v = v.multiply(1.0 - dv / speed);
		}
		e.setVelocity(v);

		if (w.isClient && WaterConfig.ENABLE_RIPPLES) {
			double hs = Math.hypot(v.x, v.z);
			if (f < 1.0 && hs > 0.04 && e.age % 3 == 0) {
				w.addParticle(ParticleTypes.SPLASH, cx, surfaceY, cz,
					(w.random.nextDouble() - 0.5) * 0.05, 0.02, (w.random.nextDouble() - 0.5) * 0.05);
			}
			if (f >= 1.0 && speed > 0.06 && e.age % 2 == 0) {
				w.addParticle(ParticleTypes.BUBBLE,
					cx + (w.random.nextDouble() - 0.5) * e.getWidth(),
					box.minY + w.random.nextDouble() * height,
					cz + (w.random.nextDouble() - 0.5) * e.getWidth(), 0, 0.02, 0);
			}
		}
	}

	/** Sum of three travelling sine waves, in blocks. Shared so visuals/physics can stay in sync. */
	public static double wave(double x, double z, long time) {
		double t = time;
		return 0.020 * Math.sin(0.9 * x + 0.6 * z - 0.15 * t)
			+ 0.012 * Math.sin(1.7 * x - 1.1 * z - 0.23 * t)
			+ 0.007 * Math.sin(2.9 * x + 2.3 * z - 0.40 * t);
	}

	private static Surface surface(World w, double x, double y, double z) {
		BlockPos.Mutable p = new BlockPos.Mutable(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z));
		if (!w.getFluidState(p).isIn(FluidTags.WATER)) return null;
		for (int i = 0; i < 64; i++) {
			p.move(Direction.UP);
			if (!w.getFluidState(p).isIn(FluidTags.WATER)) {
				p.move(Direction.DOWN);
				break;
			}
		}
		FluidState top = w.getFluidState(p);
		return new Surface(p.getY() + top.getHeight(w, p), top.isStill());
	}

	private static double density(Entity e) {
		if (e instanceof ItemEntity ie) return itemDensity(ie.getStack());
		if (e.getType().isIn(EntityTypeTags.UNDEAD)) return WaterConfig.UNDEAD_DENSITY;
		return WaterConfig.LIVING_DENSITY;
	}

	private static double itemDensity(ItemStack stack) {
		String p = Registries.ITEM.getId(stack.getItem()).getPath();
		if (p.startsWith("wooden_")) return 700.0;
		for (String h : HEAVY) {
			if (p.contains(h)) return 2400.0;
		}
		if (stack.getItem() instanceof BlockItem) return 800.0;
		return 700.0;
	}
}
