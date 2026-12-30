package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.feature.PersistentChat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Mixin applies lower priorities first. MixinExtras inserts each modifier directly after
// the constant, so default-priority expression modifiers run before Zr at runtime.
@Mixin(value = ChatComponent.class, priority = 900)
abstract class ChatHistoryLimitMixin {
	@ModifyExpressionValue(
			//#if MC >= 1.20.6
			method = {"addMessageToDisplayQueue", "addMessageToQueue"},
			//#elif MC >= 1.19
			method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",
			//#else
			method = "addMessage(Lnet/minecraft/network/chat/Component;IIZ)V",
			//#endif
			at = @At(value = "CONSTANT", args = "intValue=100"))
	private int zr$history(int limit) {
		return FabricLoader.getInstance().isModLoaded("morechathistory")
				? limit : ((PersistentChat.Hud) this).zr$historyLimit(limit);
	}

	/** Keep a larger up-arrow history while chat is saved to disk. */
	@ModifyExpressionValue(method = "addRecentChat", at = @At(value = "CONSTANT", args = "intValue=100"), require = 0)
	private int zr$sentLimit(int limit) {
		ClientConfig c = ZrClient.config();
		return limit == 100 && c != null && c.chatPersistent
				&& !FabricLoader.getInstance().isModLoaded("morechathistory")
				? PersistentChat.MAX_HUD_LINES : limit;
	}
}
