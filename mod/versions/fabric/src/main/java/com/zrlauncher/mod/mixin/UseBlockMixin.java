//#if MC >= 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.feature.DurabilityWatch;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC >= 1.18
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//#endif

/**
 * Durability Protect: the attack / mine / use click does nothing while the tool or weapon in hand is at or
 * below the warning level (and the "block use" switch is on). Cancelled before anything is sent to the server.
 */
@Mixin(Minecraft.class)
abstract class UseBlockMixin {
	// startAttack returns a boolean (whether it swung) from 1.18, a void before.
	//#if MC >= 1.18
	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true, require = 0)
	private void zr$attack(CallbackInfoReturnable<Boolean> cir) {
		if (DurabilityWatch.useBlocked()) {
			cir.setReturnValue(false);
		}
	}
	//#else
	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true, require = 0)
	private void zr$attack(CallbackInfo ci) {
		if (DurabilityWatch.useBlocked()) {
			ci.cancel();
		}
	}
	//#endif

	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true, require = 0)
	private void zr$mine(boolean down, CallbackInfo ci) {
		if (DurabilityWatch.useBlocked()) {
			ci.cancel();
		}
	}

	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true, require = 0)
	private void zr$use(CallbackInfo ci) {
		if (DurabilityWatch.useBlocked()) {
			ci.cancel();
		}
	}
}
//#endif
