package com.zrlauncher.legacy.mixin;

import com.zrlauncher.legacy.LegacyCosmeticLayer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Players get Zr's cosmetics layer. */
@Mixin(PlayerEntityRenderer.class)
abstract class PlayerEntityRendererMixin {
	// RETURN, not TAIL: Mixin 0.7 (Forge 1.8.9) refuses TAIL in a constructor.
	@Inject(method = "<init>(Lnet/minecraft/client/render/entity/EntityRenderDispatcher;Z)V", at = @At("RETURN"))
	private void zr$cosmetics(EntityRenderDispatcher dispatcher, boolean slim, CallbackInfo ci) {
		// Through an invoker: a @Shadow of the inherited addFeature isn't found on the player
		// renderer at runtime, and the game didn't start.
		((LivingEntityFeatureAccess) this).zr$addFeature(new LegacyCosmeticLayer((PlayerEntityRenderer) (Object) this));
	}
}
