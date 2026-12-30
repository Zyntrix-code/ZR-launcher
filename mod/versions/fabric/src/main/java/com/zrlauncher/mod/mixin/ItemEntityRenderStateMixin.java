//#if MC >= 1.21.2
package com.zrlauncher.mod.mixin;

import com.zrlauncher.mod.ItemPhysicsState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** See {@link ItemPhysicsState}. */
@Mixin(ItemEntityRenderState.class)
abstract class ItemEntityRenderStateMixin implements ItemPhysicsState {
	@Unique
	private int zr$place;

	@Override
	public int zr$place() {
		return zr$place;
	}

	@Override
	public void zr$setPlace(int place) {
		zr$place = place;
	}

	@Unique
	private float zr$tilt;

	@Override
	public float zr$tilt() {
		return zr$tilt;
	}

	@Override
	public void zr$setTilt(float tilt) {
		zr$tilt = tilt;
	}

	@Unique
	private float zr$lift;

	@Override
	public float zr$lift() {
		return zr$lift;
	}

	@Override
	public void zr$setLift(float lift) {
		zr$lift = lift;
	}
}
//#endif
