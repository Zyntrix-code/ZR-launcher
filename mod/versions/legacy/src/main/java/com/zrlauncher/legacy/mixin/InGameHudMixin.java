package com.zrlauncher.legacy.mixin;

import com.zrlauncher.legacy.LegacyHooks;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zr's HUD widgets (and its crosshair, instead of the game's when on). */
@Mixin(InGameHud.class)
abstract class InGameHudMixin {
	/** Hide titles: the big title and subtitle never show. */
	@Inject(method = "setTitles", at = @At("HEAD"), cancellable = true)
	private void zr$noTitle(CallbackInfo ci) {
		com.zrlauncher.client.config.ClientConfig c = com.zrlauncher.client.ZrClient.config();
		if (c != null && c.hideTitles) {
			ci.cancel();
		}
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void zr$hud(float tickDelta, CallbackInfo ci) {
		LegacyHooks.renderHud();
	}

	//#if MC >= 1.9
	/** 1.9+ draws the crosshair (and the attack indicator under it) here. */
	@Inject(method = "method_12164", at = @At("HEAD"), cancellable = true)
	private void zr$crosshair(CallbackInfo ci) {
		if (LegacyHooks.ownCrosshair()) {
			ci.cancel();
		}
	}
	//#else
	@Inject(method = "showCrosshair", at = @At("RETURN"), cancellable = true)
	private void zr$crosshair(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && LegacyHooks.ownCrosshair()) {
			cir.setReturnValue(false);
		}
	}
	//#endif
}
