package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.feature.PersistentChat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Mixin applies lower priorities first. MixinExtras inserts each modifier directly after
// the constant, so default-priority expression modifiers run before Zr at runtime.
@Mixin(value = ChatHud.class, priority = 900)
abstract class ChatHistoryLimitMixin {
	@ModifyExpressionValue(method = "addMessage(Lnet/minecraft/text/Text;IIZ)V", at = @At(value = "CONSTANT", args = "intValue=100"))
	private int zr$history(int limit) {
		return FabricLoader.getInstance().isModLoaded("morechathistory")
				? limit : ((PersistentChat.Hud) this).zr$historyLimit(limit);
	}

	/** Keep a larger up-arrow history while chat is saved to disk. */
	@ModifyExpressionValue(method = "addToMessageHistory", at = @At(value = "CONSTANT", args = "intValue=100"), require = 0)
	private int zr$sentLimit(int limit) {
		ClientConfig c = ZrClient.config();
		return limit == 100 && c != null && c.chatPersistent
				&& !FabricLoader.getInstance().isModLoaded("morechathistory")
				? PersistentChat.MAX_HUD_LINES : limit;
	}
}
