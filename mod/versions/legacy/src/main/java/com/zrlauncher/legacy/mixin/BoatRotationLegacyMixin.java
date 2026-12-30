package com.zrlauncher.legacy.mixin;

//#if MC >= 1.9
import com.zrlauncher.client.ZrClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.BoatEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Boat rotation (1.9 to 1.12.2): vanilla keeps a rider's yaw within 105 degrees either side of
 * the boat (copyEntityData, from onPassengerLookAround and updatePassengerPosition). For the
 * local player, with the setting on, that clamp is lifted. The boat steers from the keys, so it is unchanged.
 * A chainable wrap, not an exclusive redirect, so other mods can hook the same call.
 */
@Mixin(BoatEntity.class)
abstract class BoatRotationLegacyMixin {
	/** The passenger copyEntityData is working on (the clamp call below can't see its arguments). */
	@Unique
	private Entity zr$rider;

	@Inject(method = "copyEntityData", at = @At("HEAD"))
	private void zr$rider(Entity rider, CallbackInfo ci) {
		zr$rider = rider;
	}

	@WrapOperation(method = "copyEntityData", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/MathHelper;clamp(FFF)F"))
	private float zr$noClamp(float value, float min, float max, Operation<Float> original) {
		Entity rider = zr$rider;
		zr$rider = null;
		if (rider != null && rider == MinecraftClient.getInstance().player
				&& ZrClient.config() != null && ZrClient.config().boatRotation) {
			return value;
		}
		return original.call(value, min, max);
	}
}
//#endif
