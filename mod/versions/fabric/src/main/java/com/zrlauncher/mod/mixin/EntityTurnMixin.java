package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mouse look for the local player: while Freelook is held the camera turns
 * instead of the player, and while zoomed the mouse is slower.
 */
@Mixin(Entity.class)
abstract class EntityTurnMixin {
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true)
	private void zr$freelook(double yaw, double pitch, CallbackInfo ci) {
		if (isLocalPlayer() && ZrClient.features().turn(yaw, pitch)) {
			ci.cancel();
		}
	}

	@ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private double zr$zoomYaw(double yaw) {
		return isLocalPlayer() ? yaw * ZrClient.features().sensitivityMultiplier() : yaw;
	}

	@ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private double zr$zoomPitch(double pitch) {
		return isLocalPlayer() ? pitch * ZrClient.features().sensitivityMultiplier() : pitch;
	}

	private boolean isLocalPlayer() {
		return (Object) this == Minecraft.getInstance().player;
	}
}
