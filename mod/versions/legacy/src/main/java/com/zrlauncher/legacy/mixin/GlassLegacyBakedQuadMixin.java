package com.zrlauncher.legacy.mixin;
import com.zrlauncher.legacy.LegacyGlassCtm;
import com.zrlauncher.legacy.GlassQuad;
import com.zrlauncher.legacy.ZrLegacy;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.render.model.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(BakedQuad.class)
abstract class GlassLegacyBakedQuadMixin implements GlassQuad {
	@Unique private LegacyGlassCtm.Variants zr$variants;
	@Unique private static final AtomicBoolean zr$ctmFailureLogged = new AtomicBoolean();
	@Inject(method = "<init>", at = @At("RETURN"))
	private void zr$bake(CallbackInfo ci) {
		try {
			zr$variants = LegacyGlassCtm.prepare((BakedQuad) (Object) this);
		} catch (RuntimeException e) {
			zr$variants = null;
			if (zr$ctmFailureLogged.compareAndSet(false, true))
				ZrLegacy.LOG.warn("Connected glass could not prepare a quad; using its original appearance", e);
		}
	}
	@Override public LegacyGlassCtm.Variants zr$ctm() { return zr$variants; }
}
