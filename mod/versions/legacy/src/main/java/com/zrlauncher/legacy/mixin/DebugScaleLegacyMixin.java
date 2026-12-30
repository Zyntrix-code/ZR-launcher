package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.DebugStyle;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.gui.hud.DebugHud;
import net.minecraft.client.util.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Debug Screen text size: each column of F3 is drawn inside a scale that keeps it in its corner. */
@Mixin(DebugHud.class)
abstract class DebugScaleLegacyMixin {
	private static boolean zr$scaled;

	private static void zr$begin(float shiftWidth) {
		float factor = DebugStyle.scale(ZrClient.config());
		zr$scaled = factor != 1f;
		if (zr$scaled) {
			GlStateManager.pushMatrix();
			GlStateManager.translate(shiftWidth * (1f - factor), 0f, 0f);
			GlStateManager.scale(factor, factor, 1f);
		}
	}

	private static void zr$finish() {
		if (zr$scaled) {
			zr$scaled = false;
			GlStateManager.popMatrix();
		}
	}

	@Inject(method = "renderLeftText", at = @At("HEAD"), require = 0)
	private void zr$leftStart(CallbackInfo ci) {
		zr$begin(0f);
	}

	@Inject(method = "renderLeftText", at = @At("RETURN"), require = 0)
	private void zr$leftEnd(CallbackInfo ci) {
		zr$finish();
	}

	@Inject(method = "renderRightText", at = @At("HEAD"), require = 0)
	private void zr$rightStart(Window window, CallbackInfo ci) {
		zr$begin(window.getWidth());
	}

	@Inject(method = "renderRightText", at = @At("RETURN"), require = 0)
	private void zr$rightEnd(Window window, CallbackInfo ci) {
		zr$finish();
	}
}
