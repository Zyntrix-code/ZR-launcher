package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.feature.QuickMessages;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {x} {y} {z} and friends are filled in when you send chat or a command. */
@Mixin(ClientPlayerEntity.class)
abstract class ClientPlayerEntityMixin {
	@Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true)
	private void zr$alias(String text, CallbackInfo ci) {
		if (text.startsWith("/") && com.zrlauncher.client.ZrClient.typedAlias(text)) {
			ci.cancel();
		}
	}

	@ModifyVariable(method = "sendChatMessage", at = @At("HEAD"), argsOnly = true)
	private String zr$fill(String text) {
		return QuickMessages.fillTyped(text);
	}
}
