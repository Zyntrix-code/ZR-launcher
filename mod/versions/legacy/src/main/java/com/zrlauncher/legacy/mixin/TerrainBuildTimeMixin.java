package com.zrlauncher.legacy.mixin;

import com.zrlauncher.legacy.TerrainWork;
import net.minecraft.client.world.BuiltChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** How long this section's last build took, on whichever thread built it. */
@Mixin(BuiltChunk.class)
abstract class TerrainBuildTimeMixin implements TerrainWork.Timed {
	@Unique
	private volatile long zr$buildStart;
	@Unique
	private volatile long zr$buildNanos;

	@Inject(method = "method_10164", at = @At("HEAD"), require = 0)
	private void zr$buildStart(CallbackInfo ci) {
		zr$buildStart = System.nanoTime();
	}

	@Inject(method = "method_10164", at = @At("RETURN"), require = 0)
	private void zr$buildEnd(CallbackInfo ci) {
		zr$buildNanos = System.nanoTime() - zr$buildStart;
	}

	@Override
	public long zr$buildNanos() {
		return zr$buildNanos;
	}
}
