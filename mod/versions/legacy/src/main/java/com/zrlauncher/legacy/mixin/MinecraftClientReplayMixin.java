package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.replay.Replays;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Each frame: queued game-thread work runs, a replay moves on, and the frame
 * is grabbed (for video) just before it's shown.
 */
@Mixin(MinecraftClient.class)
abstract class MinecraftClientReplayMixin {
	@Shadow
	private boolean paused;

	/** This tick runs with the replay's clock standing still: input only, the world stays as it is. */
	@Unique
	private boolean zr$frozenTick;

    @Inject(method = "stop", at = @At("HEAD"), require = 0)
    private void zr$stopStarted(CallbackInfo ci) {
        com.zrlauncher.client.CrashDiagnostics.stopStarted();
    }

    @Inject(method = "stop", at = @At(value = "INVOKE", target = "Ljava/lang/System;exit(I)V"), require = 0)
    private void zr$stopComplete(CallbackInfo ci) {
        com.zrlauncher.client.CrashDiagnostics.stopComplete();
    }

	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
	private void zr$keepReplayView(net.minecraft.client.gui.screen.Screen screen, CallbackInfo ci) {
		if (com.zrlauncher.legacy.replay.LegacyReplayPlayback.INSTANCE.suppressSeekScreen(screen)) ci.cancel();
	}

	@Inject(method = "runGameLoop", at = @At("HEAD"))
	private void zr$replayFrame(CallbackInfo ci) {
		com.zrlauncher.client.CrashDiagnostics.frame();
		// Outside a tick the hold is never on: let go of one a throwing tick left behind.
		zr$releaseHold();
		com.zrlauncher.legacy.LegacyHooks.runQueued();
		com.zrlauncher.legacy.LegacyGlintTint.tick();
		Replays.frame(((MinecraftClient) (Object) this).currentScreen != null);
		// A game controller moves the player and the pointer each frame.
		com.zrlauncher.client.ZrClient.frame(((net.minecraft.client.MinecraftClient) (Object) this).currentScreen != null);
	}

	/**
	 * A paused or finished replay still ticks (keys, mouse, chat and screens are read only in
	 * a tick here), held like the singleplayer pause menu: no entity, world, particle or
	 * renderer ticks, so the scene stays exactly where the replay stopped.
	 *
	 * <p>The hold lasts one tick. A tick that throws skips RETURN, so it is also let go at the
	 * next tick's HEAD and at the start of every frame; and it is only taken while a replay is
	 * open and frozen, so once a replay ends normal play can never stay paused.
	 */
	@Inject(method = "tick", at = @At("HEAD"))
	private void zr$holdReplayWorld(CallbackInfo ci) {
		zr$releaseHold();
		if (!paused && com.zrlauncher.client.replay.ReplayClock.frozen()) {
			zr$frozenTick = true;
			paused = true;
		}
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void zr$releaseReplayWorld(CallbackInfo ci) {
		zr$releaseHold();
	}

	/** Undo a hold this mixin took (never a pause the game set itself). */
	@Unique
	private void zr$releaseHold() {
		if (zr$frozenTick) {
			zr$frozenTick = false;
			paused = false;
		}
	}

	@Inject(method = "updateDisplay", at = @At("HEAD"))
	private void zr$replayFrameDone(CallbackInfo ci) {
		Replays.afterFrame();
	}
}
