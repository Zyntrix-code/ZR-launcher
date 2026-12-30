package com.zrlauncher.mod.mixin;
import com.zrlauncher.mod.GlassCtm;
import com.zrlauncher.mod.GlassQuad;
import com.zrlauncher.mod.ZrMod;
import java.util.concurrent.atomic.AtomicBoolean;
//#if MC >= 26.1
import net.minecraft.client.resources.model.geometry.BakedQuad;
//#else
import net.minecraft.client.renderer.block.model.BakedQuad;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(BakedQuad.class)
abstract class GlassBakedQuadMixin implements GlassQuad {
	@Unique private GlassCtm.Variants zr$variants;
	@Unique private static final AtomicBoolean zr$ctmFailureLogged = new AtomicBoolean();
	@Inject(method = "<init>", at = @At("RETURN"))
	private void zr$bake(CallbackInfo ci) {
		try {
			zr$variants = GlassCtm.prepare((BakedQuad) (Object) this);
		} catch (RuntimeException e) {
			zr$variants = null;
			if (zr$ctmFailureLogged.compareAndSet(false, true))
				ZrMod.LOG.warn("Connected glass could not prepare a quad; using its original appearance", e);
		}
	}
	@Override public GlassCtm.Variants zr$ctm() { return zr$variants; }
}
