package com.zrlauncher.mod.mixin;

//#if MC >= 1.21.9
import com.zrlauncher.client.ZrClient;
import com.zrlauncher.mod.cosmetic.AvatarIdentity;
import com.zrlauncher.mod.cosmetic.CosmeticsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Players get Zr's cosmetics layer, and a speaker on their name tag while talking. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	/** How long a player's looks found for its render state stay good. */
	private static final long LOOK_REFRESH_MS = 250;

	@SuppressWarnings({"unchecked", "rawtypes"})
	@Inject(method = "<init>", at = @At("TAIL"))
	private void zr$cosmetics(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
		AvatarRenderer renderer = (AvatarRenderer) (Object) this;
		((LivingEntityRendererAccess) this).zr$addLayer(new CosmeticsLayer(renderer));
	}

	/** Who this is, kept on the state (see {@link AvatarIdentity}), and seen for emote updates. */
	@Inject(method = "extractRender" + "State(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL"))
	private void zr$identify(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		// Only players can be Zr players: mannequins and other player-shaped
		// entities skip the looks, emotes and cosmetics work (a crowd of them adds up).
		java.util.UUID id = entity instanceof net.minecraft.world.entity.player.Player ? entity.getUUID() : null;
		AvatarIdentity identity = (AvatarIdentity) state;
		long now = System.currentTimeMillis();
		// Performance mods may keep a player's state from frame to frame: then its looks needn't be looked up every frame.
		boolean fresh = id == null || !id.equals(identity.zr$uuid()) || now - identity.zr$lookedAt() > LOOK_REFRESH_MS;
		identity.zr$setUuid(id);
		if (fresh) {
			identity.zr$setLook(id != null && ZrClient.looks() != null ? ZrClient.looks().lookFor(id) : null);
			identity.zr$lookedAt(now);
			if (id != null && ZrClient.looks() != null) {
				ZrClient.looks().cosmetics().watch(id);
			}
		}
	}

	//#if MC >= 26.1
	/** A speaker before the name of a player talking in voice chat. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL"))
	private void zr$speaking(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		com.zrlauncher.mod.cosmetic.SpeakerBadge.apply(entity, state);
	}
	//#endif
}
//#endif
