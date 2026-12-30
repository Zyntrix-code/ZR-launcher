package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.feature.ChatCopy;
import net.minecraft.text.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.zrlauncher.client.Lang;
/** Legacy setters (including color changes) mutate this style.
 * Only copy/deepCopy allocate a replacement, so both must snapshot ownership.
 */
@Mixin(Style.class)
abstract class ChatCopyStyleMixin implements ChatCopy.Tagged {
	@Shadow private Style parent;
	@Unique private ChatCopy.Data zr$copyData;
	public ChatCopy.Data zr$copyData() {
		return zr$copyData != null ? zr$copyData : ChatCopy.data(parent);
	}
	public void zr$copyData(ChatCopy.Data data) { zr$copyData = data; }

	@Inject(method = {"copy", "deepCopy"}, at = @At("RETURN"))
	private void zr$inherit(CallbackInfoReturnable<Style> cir) {
		((ChatCopy.Tagged) cir.getReturnValue()).zr$copyData(zr$copyData());
	}
	// Resolve at hover time so already received messages follow the current settings.
	@Inject(method = "getHoverEvent", at = @At("HEAD"), cancellable = true)
	private void zr$hover(CallbackInfoReturnable<net.minecraft.text.HoverEvent> cir) {
		ChatCopy.Data data = zr$copyData();
		if (data == null || !data.target) return;
		if (!ChatCopy.enabled()) {
			cir.setReturnValue(null);
			return;
		}
		cir.setReturnValue(new net.minecraft.text.HoverEvent(net.minecraft.text.HoverEvent.Action.SHOW_TEXT,
				new net.minecraft.text.LiteralText(Lang.t("platform.click_to_copy"))));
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
