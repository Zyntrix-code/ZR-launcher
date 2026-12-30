package com.zrlauncher.mod.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
//#if MC >= 1.14
import net.minecraft.client.renderer.entity.layers.RenderLayer;
//#else
import net.minecraft.client.render.entity.feature.FeatureRenderer;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets Zr add its render layers to living-entity renderers. */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererAccess {
	@SuppressWarnings({"rawtypes", "unchecked"})
	//#if MC >= 1.14
	@Invoker("addLayer")
	boolean zr$addLayer(RenderLayer layer);
	//#else
	// 1.13 calls them features.
	@Invoker("addFeature")
	boolean zr$addLayer(FeatureRenderer layer);
	//#endif
}
