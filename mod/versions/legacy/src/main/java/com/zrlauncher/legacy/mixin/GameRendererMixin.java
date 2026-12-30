package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.legacy.LegacyHooks;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom narrows the view; Freelook turns the camera, not the player. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void zr$zoom(float tickDelta, boolean changing, CallbackInfoReturnable<Float> cir) {
		if (com.zrlauncher.legacy.LegacyPanorama.capturing) {
			cir.setReturnValue(90.0F);
			return;
		}
		float replay = com.zrlauncher.legacy.replay.LegacyReplayView.fov;
		if (replay > 0 && changing) {
			cir.setReturnValue(replay);
		}
		if (ZrClient.features() != null) {
			cir.setReturnValue(cir.getReturnValue() * ZrClient.features().fovMultiplier());
		}
		if (changing) {
			LegacyHooks.worldFov = cir.getReturnValue();
		}
	}

	@Inject(method = "transformCamera", at = @At("HEAD"))
	private void zr$freelookStart(float tickDelta, CallbackInfo ci) {
		LegacyHooks.freelookCamera(true);
		LegacyHooks.noteCamera(tickDelta);
	}

	@Inject(method = "transformCamera", at = @At("RETURN"))
	private void zr$freelookEnd(float tickDelta, CallbackInfo ci) {
		LegacyHooks.freelookCamera(false);
		LegacyHooks.refreshVisibleChunks();
	}

	/** Motion blur: after the world, before the HUD. */
	@Inject(method = "render(FJ)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/render/WorldRenderer;drawEntityOutlineFramebuffer()V", shift = At.Shift.AFTER))
	private void zr$motionBlur(float tickDelta, long nanoTime, CallbackInfo ci) {
		com.zrlauncher.legacy.LegacyMotionBlur.apply();
	}
}
