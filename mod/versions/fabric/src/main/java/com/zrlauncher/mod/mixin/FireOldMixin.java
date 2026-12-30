//#if MC < 1.15
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Low fire on 1.14, where the burning overlay is drawn by the hand renderer (see ScreenEffectRendererMixin). */
@Mixin(ItemInHandRenderer.class)
abstract class FireOldMixin {
	@Inject(method = "renderFire()V", at = @At("HEAD"))
	private void zr$lowerFire(CallbackInfo ci) {
		GlStateManager.pushMatrix();
		if (ZrClient.config().lowFire) {
			GlStateManager.translatef(0f, -0.3f, 0f);
		}
	}

	@Inject(method = "renderFire()V", at = @At("RETURN"))
	private void zr$restore(CallbackInfo ci) {
		GlStateManager.popMatrix();
	}
}
//#endif
