package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.DebugStyle;
import java.util.List;
import net.minecraft.client.gui.hud.DebugHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Debug Screen mod: the F3 screen's two columns of text, with colored labels and values. */
@Mixin(DebugHud.class)
abstract class DebugHudMixin {
	@Inject(method = "getLeftText", at = @At("RETURN"), cancellable = true, require = 0)
	private void zr$left(CallbackInfoReturnable<List<String>> cir) {
		cir.setReturnValue(DebugStyle.apply(cir.getReturnValue(), ZrClient.config()));
	}

	@Inject(method = "getRightText", at = @At("RETURN"), cancellable = true, require = 0)
	private void zr$right(CallbackInfoReturnable<List<String>> cir) {
		cir.setReturnValue(DebugStyle.apply(cir.getReturnValue(), ZrClient.config()));
	}
}
