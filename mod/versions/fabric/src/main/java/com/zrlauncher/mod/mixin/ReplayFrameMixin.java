//#if MC >= 1.13
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.replay.Replays;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A replay moves on before each frame (packets, camera) and grabs it after (video export). */
@Mixin(Minecraft.class)
abstract class ReplayFrameMixin {
    //#if MC >= 26.2
    @Inject(method = "exitWorldAndClose", at = @At("HEAD"), require = 1)
    //#else
    @Inject(method = "destroy", at = @At("HEAD"), require = 1)
    //#endif
    private void zr$stopStarted(CallbackInfo ci) {
        com.zrlauncher.client.CrashDiagnostics.stopStarted();
    }

    //#if MC >= 26.2
    @Inject(method = "exitWorldAndClose", at = @At("RETURN"), require = 1)
    //#else
    @Inject(method = "destroy", at = @At(value = "INVOKE", target = "Ljava/lang/System;exit(I)V"), require = 1)
    //#endif
    private void zr$stopComplete(CallbackInfo ci) {
        com.zrlauncher.client.CrashDiagnostics.stopComplete();
    }

	//#if MC >= 1.16
	// Newer Minecraft forces a render from inside its login/respawn handler.
	//#if MC >= 1.21.9
	@Inject(method = "setScreenAndShow", at = @At("HEAD"), cancellable = true)
	//#else
	@Inject(method = "forceSetScreen", at = @At("HEAD"), cancellable = true)
	//#endif
	private void zr$seekWithoutForcedFrame(net.minecraft.client.gui.screens.Screen screen, CallbackInfo ci) {
		if (com.zrlauncher.mod.replay.ReplayPlayback.INSTANCE.deferSeekFrame(screen)) ci.cancel();
	}
	//#endif

	@Inject(method = "runTick", at = @At("HEAD"))
	private void zr$replayFrame(boolean advanceGameTime, CallbackInfo ci) {
		com.zrlauncher.client.CrashDiagnostics.frame();
		//#if DEV_SCENES
		com.zrlauncher.mod.ReplayTest.frame();
		//#endif
		Replays.frame(com.zrlauncher.mod.Compat.screen() != null);
		// A game controller moves the player and the pointer each frame.
		com.zrlauncher.client.ZrClient.frame(com.zrlauncher.mod.Compat.screen() != null);
	}

	//#if MC >= 26.1
	@Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;renderFrame(Z)V", shift = At.Shift.AFTER))
	private void zr$replayFrameDone(boolean advanceGameTime, CallbackInfo ci) {
		Replays.afterFrame();
	}
	//#endif
}
//#endif
