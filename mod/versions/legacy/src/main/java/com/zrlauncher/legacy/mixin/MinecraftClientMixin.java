package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.WindowsCapsLock;
import com.zrlauncher.legacy.LegacyCapsLock;
import com.zrlauncher.legacy.LegacyHooks;
import com.zrlauncher.legacy.LegacyPageScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.world.ClientWorld;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game tick drives Zr; only a replay's pause screen is replaced by its playback controls. */
@Mixin(MinecraftClient.class)
abstract class MinecraftClientMixin {
	@Shadow
	public Screen currentScreen;
	@Shadow
	public ClientWorld world;

	@Inject(method = "tick", at = @At("HEAD"))
	private void zr$beginCameraTick(CallbackInfo ci) {
		ZrClient.beginCameraTick();
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void zr$tick(CallbackInfo ci) {
		LegacyHooks.tick(currentScreen != null);
		com.zrlauncher.legacy.LegacyGlassCtm.tick();
		com.zrlauncher.legacy.ServerMenus.tick();
		LegacyCapsLock.refresh();
	}

	@Inject(method = "setScreen", at = @At("RETURN"))
	private void zr$inputContext(CallbackInfo ci) {
		LegacyCapsLock.refresh();
	}

	//#if MC < 1.9
	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;next()Z"))
	//#else
	@Redirect(method = "tickKeyboard", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;next()Z"))
	//#endif
	private boolean zr$nextKeyEvent() {
		return LegacyCapsLock.nextKeyEvent();
	}

	@Inject(method = "stop", at = @At("HEAD"))
	private void zr$stopCapsLockHook(CallbackInfo ci) {
		WindowsCapsLock.shutdown();
	}

	@Inject(method = "handleKeyInput", at = @At("HEAD"), cancellable = true)
	private void zr$capsLockShortcut(CallbackInfo ci) {
		if (Keyboard.getEventKey() == Keyboard.KEY_CAPITAL && LegacyCapsLock.blocksKeyEvent()) {
			ci.cancel();
		}
	}

	/** Durability Protect: no attack, mining or use click with a tool or weapon at or below the warning level. */
	@Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
	private void zr$durabilityAttack(CallbackInfo ci) {
		if (com.zrlauncher.client.feature.DurabilityWatch.useBlocked()) {
			ci.cancel();
		}
	}

	@Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
	private void zr$durabilityMine(boolean breaking, CallbackInfo ci) {
		if (com.zrlauncher.client.feature.DurabilityWatch.useBlocked()) {
			ci.cancel();
		}
	}

	@Inject(method = "doUse", at = @At("HEAD"), cancellable = true)
	private void zr$durabilityUse(CallbackInfo ci) {
		if (com.zrlauncher.client.feature.DurabilityWatch.useBlocked()) {
			ci.cancel();
		}
	}

	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
	private void zr$serverMenus(Screen screen, CallbackInfo ci) {
		if (com.zrlauncher.legacy.ServerMenus.intercept(screen)) {
			ci.cancel();
		}
	}

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen zr$title(Screen screen) {
		if (screen instanceof net.minecraft.client.gui.screen.GameMenuScreen && com.zrlauncher.client.replay.Replays.watching()) {
			// A replay's pause menu is its own controls.
			return new LegacyPageScreen(new com.zrlauncher.client.replay.ReplayMenu(), null);
		}
		return screen;
	}
}
