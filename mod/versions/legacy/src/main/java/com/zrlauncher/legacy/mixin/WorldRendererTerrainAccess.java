package com.zrlauncher.legacy.mixin;

import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What the panorama capture needs to know whether terrain meshing is still going on. */
@Mixin(WorldRenderer.class)
public interface WorldRendererTerrainAccess {
	@Accessor("chunksToRebuild")
	java.util.Set<?> zr$chunksToRebuild();

	@Accessor("chunkBuilder")
	ChunkBuilder zr$chunkBuilder();
}
