package com.zrlauncher.mod.mixin;

import com.zrlauncher.mod.ItemPhysicsState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** See {@link ItemPhysicsState.Motion}: the tilt lives on the entity so it carries on from frame to frame. */
@Mixin(ItemEntity.class)
abstract class ItemEntityMotionMixin implements ItemPhysicsState.Motion {
	@Unique
	private float zr$tilt;
	@Unique
	private long zr$tiltAt;

	@Override
	public float zr$tilt() {
		return zr$tilt;
	}

	@Override
	public long zr$tiltAt() {
		return zr$tiltAt;
	}

	@Override
	public void zr$setTilt(float tilt, long at) {
		zr$tilt = tilt;
		zr$tiltAt = at;
	}

	@Unique
	private double zr$airY;
	@Unique
	private long zr$airAt;

	@Override
	public double zr$airY() {
		return zr$airY;
	}

	@Override
	public long zr$airAt() {
		return zr$airAt;
	}

	@Override
	public void zr$setAir(double y, long at) {
		zr$airY = y;
		zr$airAt = at;
	}
}
