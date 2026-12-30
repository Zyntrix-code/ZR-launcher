package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.PingTags;
import com.zrlauncher.client.tiers.Tiers;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player's PvP tier ("HT3 Sword | Steve") and ping ("48ms | Steve") in front of their name tag. */
@Mixin(PlayerEntity.class)
abstract class PlayerTierMixin {
	@Inject(method = "getName()Lnet/minecraft/text/Text;", at = @At("RETURN"), cancellable = true)
	private void zr$tier(CallbackInfoReturnable<Text> cir) {
		Object self = this;
		// Players on this screen only, not the built-in server's.
		if (!(self instanceof AbstractClientPlayerEntity)) {
			return;
		}
		PlayerEntity player = (PlayerEntity) self;
		Text name = cir.getReturnValue();
		boolean changed = false;
		if (ZrClient.config().tierNametags) {
			Tiers.Tag tag = ZrClient.tiers().tag(player.getUuid(), player.getGameProfile().getName());
			if (tag != null) {
				name = new LiteralText(tag.formatted()).append(name);
				changed = true;
			}
		}
		// Other players' ping, in front of everything else.
		String ping = player == net.minecraft.client.MinecraftClient.getInstance().player ? null : PingTags.prefix(player.getUuid());
		if (ping != null) {
			name = new LiteralText(ping).append(name);
			changed = true;
		}
		// The badge of Zr players, as in the player list.
		if (com.zrlauncher.client.feature.Badge.show(false, player.getUuid())) {
			name = new LiteralText(com.zrlauncher.client.feature.Badge.mark(false, player.getUuid())).append(name);
			changed = true;
		}
		if (changed) {
			cir.setReturnValue(name);
		}
	}
}
