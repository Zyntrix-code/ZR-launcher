package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.legacy.LegacyCapsLock;
import com.zrlauncher.legacy.LegacyKeys;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every key and mouse press while playing (no screen) passes here (mouse
 * buttons as -100 + n): clicks count for CPS, Right Shift opens the menu.
 */
@Mixin(KeyBinding.class)
abstract class KeyBindingMixin {
	private static final int MOUSE_OFFSET = -100;

	@Inject(method = "setKeyPressed", at = @At("HEAD"), cancellable = true)
	private static void zr$capsLockDown(int code, boolean pressed, CallbackInfo ci) {
		if (code == Keyboard.KEY_CAPITAL && pressed && LegacyCapsLock.blocksKeyEvent()) {
			ci.cancel();
		}
	}

	@Inject(method = "onKeyPressed", at = @At("HEAD"), cancellable = true)
	private static void zr$press(int code, CallbackInfo ci) {
		if (code == Keyboard.KEY_CAPITAL && LegacyCapsLock.blocksKeyEvent()) {
			ci.cancel();
			return;
		}
		if (code < 0) {
			ZrClient.mousePressed(LegacyKeys.coreMouse(code - MOUSE_OFFSET));
			return;
		}
		if (MinecraftClient.getInstance().currentScreen == null && ZrClient.keyPressed(LegacyKeys.core(code))) {
			LegacyKeys.used(code, org.lwjgl.input.Keyboard.getEventNanoseconds());
			ci.cancel();
		}
	}
}
