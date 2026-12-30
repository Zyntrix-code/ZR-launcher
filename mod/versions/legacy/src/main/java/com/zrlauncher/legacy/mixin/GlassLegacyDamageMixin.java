package com.zrlauncher.legacy.mixin;
import com.zrlauncher.legacy.LegacyGlassCtm;
import net.minecraft.client.render.block.BlockRenderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Keep CTM off while vanilla emits its destroy overlay. */
@Mixin(BlockRenderManager.class)
abstract class GlassLegacyDamageMixin {
	@Inject(method = "renderDamage", at = @At("HEAD"))
	private void zr$damageBegin(CallbackInfo ci) { LegacyGlassCtm.beginDamage(); }
	@Inject(method = "renderDamage", at = @At("RETURN"))
	private void zr$damageEnd(CallbackInfo ci) { LegacyGlassCtm.endDamage(); }
}
