package com.zrlauncher.mod;

/**
 * Polarium (the crowd performance mod) works most players' poses out
 * directly, skipping the model's setupAnim; it asks this whether Zr
 * poses a player this frame (an emote playing), so those still go through
 * setupAnim and its emote hook (PlayerModelEmoteMixin). A plain JDK
 * interface, so neither mod depends on the other. Called on Polarium's
 * helper threads: only reads.
 */
public final class PolariumPosing implements java.util.function.Predicate<Object> {
	@Override
	public boolean test(Object state) {
		//#if MC >= 26.1
		if (!(state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState avatar)
				|| com.zrlauncher.client.ZrClient.looks() == null) {
			return false;
		}
		java.util.UUID id = com.zrlauncher.mod.cosmetic.CosmeticsLayer.player(avatar);
		return id != null && com.zrlauncher.client.ZrClient.looks().cosmetics().playingFor(id) != null;
		//#else
		return false;
		//#endif
	}
}
