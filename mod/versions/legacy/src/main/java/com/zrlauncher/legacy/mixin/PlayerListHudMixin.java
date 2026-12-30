package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Zr badge (drawn over a blank mark, see TextRendererMixin) before the names of players who are on Zr too, and their PvP tier. */
@Mixin(PlayerListHud.class)
abstract class PlayerListHudMixin {

	@Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
	private void zr$badge(PlayerListEntry entry, CallbackInfoReturnable<String> cir) {
		if (ZrClient.config().tierTab) {
			com.zrlauncher.client.tiers.Tiers.Tag tag = ZrClient.tiers().tag(entry.getProfile().getId(), entry.getProfile().getName());
			if (tag != null) {
				cir.setReturnValue(tag.formatted() + cir.getReturnValue());
			}
		}
		// Your own row, marked so it's easy to find in a long list.
		if (com.zrlauncher.client.feature.TabGlow.applies(entry.getProfile().getId())) {
			cir.setReturnValue(com.zrlauncher.client.feature.TabGlow.before() + cir.getReturnValue()
					+ com.zrlauncher.client.feature.TabGlow.after());
		}
		java.util.UUID wearer = com.zrlauncher.client.feature.TabBadge.byProfile(entry.getProfile().getId());
		if (wearer == null && com.zrlauncher.client.feature.TabBadge.fallbackPossible()) {
			// Custom tab lists show the real name in the display name or team, on a made-up profile.
			java.util.UUID rowId = entry.getProfile().getId();
			wearer = com.zrlauncher.client.feature.TabBadge.cachedByText(rowId);
			if (wearer == com.zrlauncher.client.feature.TabBadge.UNKNOWN) {
				wearer = com.zrlauncher.client.feature.TabBadge.byText(rowId, entry.getProfile().getName(), cir.getReturnValue());
			}
		}
		if (wearer != null) {
			cir.setReturnValue(com.zrlauncher.client.feature.Badge.mark(true, wearer) + cir.getReturnValue());
		}
	}

	/** The ping in milliseconds, green to red, in the place of the game's ping bars (right end of the row). */
	@Inject(method = "renderLatencyIcon", at = @At("HEAD"), cancellable = true, require = 0)
	private void zr$ping(int width, int x, int y, PlayerListEntry entry, CallbackInfo ci) {
		if (ZrClient.config().tabPing && com.zrlauncher.legacy.LegacyHooks.drawTabPing(width, x, y, entry.getLatency())) {
			ci.cancel();
		}
	}
}
