package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.replay.Replays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.CameraView;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A missing renderer must only suppress that entity, and only in a replay. */
@Mixin(EntityRenderDispatcher.class)
abstract class ReplayEntityRendererMixin {
	@Unique
	private final Set<Class<?>> zr$missingReplayRenderers = new HashSet<Class<?>>();

	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void zr$skipMissingReplayRenderer(Entity entity, CameraView frustum, double x, double y, double z,
			CallbackInfoReturnable<Boolean> cir) {
		if (!Replays.watching()) {
			zr$missingReplayRenderers.clear();
			return;
		}
		if (((EntityRenderDispatcher) (Object) this).getRenderer(entity) == null) {
			if (zr$missingReplayRenderers.add(entity.getClass())) {
				com.zrlauncher.legacy.ZrLegacy.LOG.warn("replay: skipping entity without renderer: {} ({}); check resources and recording mods/registries",
						entity, entity.getClass().getName());
			}
			cir.setReturnValue(false);
		}
	}
}
