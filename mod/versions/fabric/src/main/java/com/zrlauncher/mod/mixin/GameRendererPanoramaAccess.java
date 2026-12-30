package com.zrlauncher.mod.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Before 1.17 the game renderer's panoramic mode (90 degree field of view, no hand) and block outline have no setters. */
@Mixin(GameRenderer.class)
public interface GameRendererPanoramaAccess {
	@Accessor("panoramicMode")
	void zr$panoramic(boolean on);

	@Accessor("renderBlockOutline")
	void zr$blockOutline(boolean on);
}
