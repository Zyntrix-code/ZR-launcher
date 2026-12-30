package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.mod.Compat;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//#if MC >= 1.20
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif

/** A snowflake before the names of players who are on Zr too, and their PvP tier. */
@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
	//#if MC >= 1.16 && MC < 26.1
	/** The ping in milliseconds, green to red, in the place of the game's ping bars (right end of the row). */
	@Inject(method = "renderPingIcon", at = @At("HEAD"), cancellable = true, require = 0)
	//#if MC >= 1.20
	private void zr$ping(GuiGraphicsExtractor g, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
		zr$drawPing(new com.zrlauncher.mod.GfxImpl(g), width, x, y, info, ci);
	}
	//#else
	private void zr$ping(com.mojang.blaze3d.vertex.PoseStack pose, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
		zr$drawPing(com.zrlauncher.mod.GfxImpl.of(pose), width, x, y, info, ci);
	}
	//#endif

	private static void zr$drawPing(com.zrlauncher.client.gfx.Gfx g, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
		if (!ZrClient.config().tabPing) {
			return;
		}
		int ms = info.getLatency();
		if (ms < 0) {
			// Unknown: the game's own icon says so.
			return;
		}
		if (com.zrlauncher.client.ui.TabPing.draw(g, width, x, y, ms)) {
			ci.cancel();
		}
	}
	//#endif

	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void zr$badge(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		if (ZrClient.config().tierTab) {
			com.mojang.authlib.GameProfile profile = info.getProfile();
			com.zrlauncher.client.tiers.Tiers.Tag tag = ZrClient.tiers().tag(Compat.profileId(profile), Compat.profileName(profile));
			if (tag != null) {
				cir.setReturnValue(Compat.empty().append(Compat.tierTag(tag)).append(cir.getReturnValue()));
			}
		}
		// Your own row, marked so it's easy to find in a long list.
		if (com.zrlauncher.client.feature.TabGlow.applies(Compat.profileId(info.getProfile()))) {
			cir.setReturnValue(Compat.empty()
					.append(Compat.literal(com.zrlauncher.client.feature.TabGlow.before()))
					.append(cir.getReturnValue())
					.append(Compat.literal(com.zrlauncher.client.feature.TabGlow.after())));
		}
		//#if MC < 1.16 || MC >= 26.1
		// Where the ping's icon can't be swapped for the number (see below): the ping after the name.
		if (ZrClient.config().tabPing) {
			int ms = info.getLatency();
			if (ms >= 0) {
				String color = ms < 80 ? "\u00a7a" : ms < 160 ? "\u00a7e" : "\u00a7c";
				cir.setReturnValue(Compat.empty().append(cir.getReturnValue()).append(Compat.literal(" " + color + ms + "ms")));
			}
		}
		//#endif
		com.mojang.authlib.GameProfile row = info.getProfile();
		java.util.UUID wearer = com.zrlauncher.client.feature.TabBadge.byProfile(Compat.profileId(row));
		if (wearer == null && com.zrlauncher.client.feature.TabBadge.fallbackPossible()) {
			// Built at most twice a second per row, not every frame.
			java.util.UUID rowId = Compat.profileId(row);
			wearer = com.zrlauncher.client.feature.TabBadge.cachedByText(rowId);
			if (wearer == com.zrlauncher.client.feature.TabBadge.UNKNOWN) {
				wearer = com.zrlauncher.client.feature.TabBadge.byText(rowId, Compat.profileName(row), cir.getReturnValue().getString());
			}
		}
		if (wearer != null) {
			cir.setReturnValue(Compat.empty().append(Compat.zrBadgeWithGap(wearer, true)).append(cir.getReturnValue()));
		}
	}
}
