package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.PingTags;
import com.zrlauncher.client.tiers.Tiers;
import com.zrlauncher.mod.Compat;
import com.zrlauncher.mod.NameTagDecor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A player's PvP tier ("HT3 Sword | Steve"), ping ("48ms | Steve") and the Zr badge in front of their name
 * tag. From 26.2 this is added to the name tag's finished text (see {@link NameTagDecor}), before it to the
 * player's display name.
 */
//#if MC >= 26.2
@Mixin(net.minecraft.client.renderer.entity.EntityRenderer.class)
abstract class PlayerTierMixin {
	@Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true)
	private void zr$tier(net.minecraft.world.entity.Entity entity, CallbackInfoReturnable<Component> cir) {
		// Players on this screen only, not the built-in server's.
		if (!(entity instanceof AbstractClientPlayer)) {
			return;
		}
		Component name = cir.getReturnValue();
		Component decorated = NameTagDecor.decorate((Player) entity, name);
		if (decorated != name) {
			cir.setReturnValue(decorated);
		}
	}
}
//#else
@Mixin(Player.class)
abstract class PlayerTierMixin {
	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
	private void zr$tier(CallbackInfoReturnable<Component> cir) {
		Object self = this;
		// Players on this screen only, not the built-in server's.
		if (!(self instanceof AbstractClientPlayer)) {
			return;
		}
		Player player = (Player) self;
		Component name = cir.getReturnValue();
		boolean changed = false;
		if (ZrClient.config().tierNametags) {
			Tiers.Tag tag = ZrClient.tiers().tag(player.getUUID(), player.getScoreboardName());
			if (tag != null) {
				name = Compat.empty().append(Compat.tierTag(tag)).append(name);
				changed = true;
			}
		}
		// Other players' ping, in front of everything else.
		String ping = player == net.minecraft.client.Minecraft.getInstance().player ? null : PingTags.prefix(player.getUUID());
		if (ping != null) {
			name = Compat.empty().append(Compat.literal(ping)).append(name);
			changed = true;
		}
		// The badge of other Zr players, as in the player list.
		if (com.zrlauncher.client.feature.Badge.show(false, player.getUUID())) {
			name = Compat.empty().append(Compat.zrBadgeWithGap(player.getUUID(), false)).append(name);
			changed = true;
		}
		if (changed) {
			cir.setReturnValue(name);
		}
	}
}
//#endif
