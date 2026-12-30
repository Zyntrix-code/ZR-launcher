package com.zrlauncher.legacy.mixin;

import java.util.List;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.config.ClientConfig;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Scrollable Tooltips: a tooltip taller than the screen (a long lore) moves with the mouse wheel, so every line can
 * be read. Shorter tooltips are drawn as always.
 */
@Mixin(Screen.class)
abstract class TooltipScrollLegacyMixin {
	@Unique
	private static final int LINE_HEIGHT = 10;
	@Unique
	private static final int STEP = 20;
	/** A tooltip not drawn for this long (ms) starts at its top again. */
	@Unique
	private static final long FORGET_MS = 250;

	@Shadow
	public int height;

	@Unique
	private static int zr$offset;
	@Unique
	private static int zr$max;
	@Unique
	private static long zr$seen;
	@Unique
	private static boolean zr$pushed;

	@Inject(method = "renderTooltip(Ljava/util/List;II)V", at = @At("HEAD"))
	private void zr$begin(List<String> lines, int x, int y, CallbackInfo ci) {
		ClientConfig c = ZrClient.config();
		if (c == null || !c.tooltipScroll || lines == null) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now - zr$seen > FORGET_MS) {
			zr$offset = 0;
		}
		int tall = lines.size() * LINE_HEIGHT + 8;
		zr$max = Math.max(0, tall - height + 12);
		if (zr$max == 0) {
			zr$offset = 0;
			return;
		}
		zr$seen = now;
		zr$offset = Math.min(zr$offset, zr$max);
		GlStateManager.pushMatrix();
		GlStateManager.translate(0f, (float) zr$offset, 0f);
		zr$pushed = true;
	}

	@Inject(method = "renderTooltip(Ljava/util/List;II)V", at = @At("RETURN"))
	private void zr$end(List<String> lines, int x, int y, CallbackInfo ci) {
		if (zr$pushed) {
			zr$pushed = false;
			GlStateManager.popMatrix();
		}
	}

	@Inject(method = "handleMouse", at = @At("HEAD"))
	private void zr$wheel(CallbackInfo ci) {
		ClientConfig c = ZrClient.config();
		if (c == null || !c.tooltipScroll || zr$max == 0 || System.currentTimeMillis() - zr$seen > FORGET_MS) {
			return;
		}
		int wheel = org.lwjgl.input.Mouse.getEventDWheel();
		if (wheel != 0) {
			zr$offset = Math.max(0, Math.min(zr$max, zr$offset + (wheel > 0 ? STEP : -STEP)));
		}
	}
}
