package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.feature.ChatCopy;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.zrlauncher.client.Lang;
/** Preserve message ownership when vanilla resolves inherited styles during wrapping. */
@Mixin(Style.class)
abstract class ChatCopyStyleMixin implements ChatCopy.Tagged {
	//#if MC < 1.16
	@org.spongepowered.asm.mixin.Shadow private Style parent;
	//#endif
	@Unique private ChatCopy.Data zr$copyData;
	public ChatCopy.Data zr$copyData() {
		//#if MC >= 1.16
		return zr$copyData;
		//#else
		return zr$copyData != null ? zr$copyData : ChatCopy.data(parent);
		//#endif
	}
	public void zr$copyData(ChatCopy.Data data) { zr$copyData = data; }

	//#if MC >= 1.16
	@Inject(method = "applyTo", at = @At("RETURN"), cancellable = true)
	private void zr$inherit(Style parent, CallbackInfoReturnable<Style> cir) {
		ChatCopy.Data data = zr$copyData != null ? zr$copyData : ChatCopy.data(parent);
		zr$tag(cir, data);
	}
	@Inject(method = {"withColor", "withBold", "withItalic", "withUnderlined",
			"withClickEvent", "withHoverEvent", "withInsertion", "withFont",
			"applyFormat", "applyLegacyFormat", "applyFormats"
			//#if MC >= 1.17
			, "withStrikethrough", "withObfuscated"
			//#endif
			//#if MC >= 1.21.4
			, "withShadowColor"
			//#endif
			//#if MC >= 1.21.11
			, "withoutShadow"
			//#endif
	}, at = @At("RETURN"), cancellable = true)
	private void zr$transform(CallbackInfoReturnable<Style> cir) {
		zr$tag(cir, zr$copyData);
	}

	@Unique
	private void zr$tag(CallbackInfoReturnable<Style> cir, ChatCopy.Data data) {
		if (data == null) return;
		Style result = cir.getReturnValue();
		// RESET and removal of the last attribute can return the shared singleton.
		// Give ownership its own empty style; never tag vanilla's global EMPTY.
		if (result == Style.EMPTY) {
			result = ChatCopyStyleAccess.zr$empty(null,
					//#if MC >= 1.21.4
					null,
					//#endif
					null, null, null, null, null, null, null, null, null);
			cir.setReturnValue(result);
		}
		((ChatCopy.Tagged) (Object) result).zr$copyData(data);
	}

	//#else
	@Inject(method = {"copy", "flatCopy"}, at = @At("RETURN"))
	private void zr$inherit(CallbackInfoReturnable<Style> cir) {
		((ChatCopy.Tagged) (Object) cir.getReturnValue()).zr$copyData(zr$copyData());
	}
	//#endif
	// Resolve at hover time so already received messages follow the current settings.
	@Inject(method = "getHoverEvent", at = @At("HEAD"), cancellable = true)
	private void zr$hover(CallbackInfoReturnable<net.minecraft.network.chat.HoverEvent> cir) {
		ChatCopy.Data data = zr$copyData();
		if (data == null || !data.target) return;
		if (!ChatCopy.enabled()) {
			cir.setReturnValue(null);
			return;
		}
		//#if MC >= 1.21.5
		cir.setReturnValue(new net.minecraft.network.chat.HoverEvent.ShowText(com.zrlauncher.mod.Compat.literal(Lang.t("platform.click_to_copy"))));
		//#else
		cir.setReturnValue(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
				com.zrlauncher.mod.Compat.literal(Lang.t("platform.click_to_copy"))));
		//#endif
	}

	@Inject(method = "equals", at = @At("RETURN"), cancellable = true)
	private void zr$equal(Object other, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && !java.util.Objects.equals(zr$copyData(), ChatCopy.data(other))) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "hashCode", at = @At("RETURN"), cancellable = true)
	private void zr$hash(CallbackInfoReturnable<Integer> cir) {
		ChatCopy.Data data = zr$copyData();
		if (data != null) cir.setReturnValue(31 * cir.getReturnValue() + data.hashCode());
	}
}
