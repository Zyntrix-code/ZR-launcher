//#if MC >= 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.DebugStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
//#if MC >= 1.20
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.zrlauncher.mod.GfxImpl;
//#elif MC >= 1.16
import com.zrlauncher.mod.GfxImpl;
import com.mojang.blaze3d.vertex.PoseStack;
//#elif MC >= 1.15
import com.mojang.blaze3d.systems.RenderSystem;
//#else
import com.mojang.blaze3d.platform.GlStateManager;
//#endif
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Debug Screen text size: each column of the F3 screen is drawn inside a scale, the left one grown from its top-left
 * corner and the right one from its top-right, so both stay in their corners.
 */
@Mixin(DebugScreenOverlay.class)
abstract class DebugScaleMixin {
	/** Whether the column being drawn was scaled (so it is put back). */
	private static boolean zr$scaled;

	private static float zr$factor() {
		return DebugStyle.scale(ZrClient.config());
	}

	private static float zr$shift(float factor, boolean left) {
		return left ? 0f : Minecraft.getInstance().getWindow().getGuiScaledWidth() * (1f - factor);
	}

	//#if MC >= 1.21.9
	@Inject(method = "extractLines", at = @At("HEAD"), require = 0)
	//#if MC >= 26.3
	private void zr$start(GuiGraphicsExtractor g, List<String> lines, boolean left, int top, CallbackInfo ci) {
	//#else
	private void zr$start(GuiGraphicsExtractor g, List<String> lines, boolean left, CallbackInfo ci) {
	//#endif
		zr$begin(new GfxImpl(g), left);
	}

	@Inject(method = "extractLines", at = @At("RETURN"), require = 0)
	//#if MC >= 26.3
	private void zr$end(GuiGraphicsExtractor g, List<String> lines, boolean left, int top, CallbackInfo ci) {
	//#else
	private void zr$end(GuiGraphicsExtractor g, List<String> lines, boolean left, CallbackInfo ci) {
	//#endif
		zr$finish(new GfxImpl(g));
	}
	//#elif MC >= 1.20
	@Inject(method = "drawGameInformation", at = @At("HEAD"), require = 0)
	private void zr$leftStart(GuiGraphicsExtractor g, CallbackInfo ci) {
		zr$begin(new GfxImpl(g), true);
	}

	@Inject(method = "drawGameInformation", at = @At("RETURN"), require = 0)
	private void zr$leftEnd(GuiGraphicsExtractor g, CallbackInfo ci) {
		zr$finish(new GfxImpl(g));
	}

	@Inject(method = "drawSystemInformation", at = @At("HEAD"), require = 0)
	private void zr$rightStart(GuiGraphicsExtractor g, CallbackInfo ci) {
		zr$begin(new GfxImpl(g), false);
	}

	@Inject(method = "drawSystemInformation", at = @At("RETURN"), require = 0)
	private void zr$rightEnd(GuiGraphicsExtractor g, CallbackInfo ci) {
		zr$finish(new GfxImpl(g));
	}
	//#elif MC >= 1.16
	@Inject(method = "drawGameInformation", at = @At("HEAD"), require = 0)
	private void zr$leftStart(PoseStack pose, CallbackInfo ci) {
		zr$begin(GfxImpl.of(pose), true);
	}

	@Inject(method = "drawGameInformation", at = @At("RETURN"), require = 0)
	private void zr$leftEnd(PoseStack pose, CallbackInfo ci) {
		zr$finish(GfxImpl.of(pose));
	}

	@Inject(method = "drawSystemInformation", at = @At("HEAD"), require = 0)
	private void zr$rightStart(PoseStack pose, CallbackInfo ci) {
		zr$begin(GfxImpl.of(pose), false);
	}

	@Inject(method = "drawSystemInformation", at = @At("RETURN"), require = 0)
	private void zr$rightEnd(PoseStack pose, CallbackInfo ci) {
		zr$finish(GfxImpl.of(pose));
	}
	//#else
	@Inject(method = "drawGameInformation", at = @At("HEAD"), require = 0)
	private void zr$leftStart(CallbackInfo ci) {
		zr$beginGl(true);
	}

	@Inject(method = "drawGameInformation", at = @At("RETURN"), require = 0)
	private void zr$leftEnd(CallbackInfo ci) {
		zr$finishGl();
	}

	@Inject(method = "drawSystemInformation", at = @At("HEAD"), require = 0)
	private void zr$rightStart(CallbackInfo ci) {
		zr$beginGl(false);
	}

	@Inject(method = "drawSystemInformation", at = @At("RETURN"), require = 0)
	private void zr$rightEnd(CallbackInfo ci) {
		zr$finishGl();
	}
	//#endif

	//#if MC >= 1.16
	private static void zr$begin(GfxImpl g, boolean left) {
		float factor = zr$factor();
		zr$scaled = factor != 1f;
		if (zr$scaled) {
			g.push();
			g.translate(zr$shift(factor, left), 0f);
			g.scale(factor);
		}
	}

	private static void zr$finish(GfxImpl g) {
		if (zr$scaled) {
			zr$scaled = false;
			g.pop();
		}
	}
	//#else
	private static void zr$beginGl(boolean left) {
		float factor = zr$factor();
		zr$scaled = factor != 1f;
		if (zr$scaled) {
			//#if MC >= 1.15
			RenderSystem.pushMatrix();
			RenderSystem.translatef(zr$shift(factor, left), 0f, 0f);
			RenderSystem.scalef(factor, factor, 1f);
			//#else
			GlStateManager.pushMatrix();
			GlStateManager.translatef(zr$shift(factor, left), 0f, 0f);
			GlStateManager.scalef(factor, factor, 1f);
			//#endif
		}
	}

	private static void zr$finishGl() {
		if (zr$scaled) {
			zr$scaled = false;
			//#if MC >= 1.15
			RenderSystem.popMatrix();
			//#else
			GlStateManager.popMatrix();
			//#endif
		}
	}
	//#endif
}
//#endif
