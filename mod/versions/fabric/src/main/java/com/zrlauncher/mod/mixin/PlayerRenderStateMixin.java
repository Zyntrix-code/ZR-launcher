package com.zrlauncher.mod.mixin;

//#if MC >= 1.21.2 && MC < 1.21.9
import com.zrlauncher.mod.cosmetic.AvatarIdentity;
import java.util.UUID;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** See {@link AvatarIdentity}. */
@Mixin(PlayerRenderState.class)
abstract class PlayerRenderStateMixin implements AvatarIdentity {
	@Unique
	private UUID zr$uuid;

	@Override
	public UUID zr$uuid() {
		return zr$uuid;
	}

	@Override
	public void zr$setUuid(UUID uuid) {
		zr$uuid = uuid;
	}

	@Unique
	private com.zrlauncher.client.looks.Look zr$look;

	@Override
	public com.zrlauncher.client.looks.Look zr$look() {
		return zr$look;
	}

	@Override
	public void zr$setLook(com.zrlauncher.client.looks.Look look) {
		zr$look = look;
	}

	@Unique
	private long zr$lookedAt;

	@Override
	public long zr$lookedAt() {
		return zr$lookedAt;
	}

	@Override
	public void zr$lookedAt(long millis) {
		zr$lookedAt = millis;
	}
}
//#endif
