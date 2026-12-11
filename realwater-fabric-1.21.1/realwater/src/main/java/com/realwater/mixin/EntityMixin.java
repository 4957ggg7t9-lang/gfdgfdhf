package com.realwater.mixin;

import com.realwater.WaterPhysics;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
	@Inject(method = "baseTick", at = @At("TAIL"))
	private void realwater$applyWaterPhysics(CallbackInfo ci) {
		WaterPhysics.apply((Entity) (Object) this);
	}
}
