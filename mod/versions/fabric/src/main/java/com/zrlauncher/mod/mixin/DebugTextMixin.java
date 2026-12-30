//#if MC >= 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.DebugStyle;
import java.util.List;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//#if MC < 1.21.9
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//#else
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//#endif

/** The Debug Screen mod: the F3 screen's two columns of text, with colored labels and values. */
@Mixin(DebugScreenOverlay.class)
abstract class DebugTextMixin {
	//#if MC < 1.21.9
	@Inject(method = "getGameInformation", at = @At("RETURN"), cancellable = true, require = 0)
	private void zr$left(CallbackInfoReturnable<List<String>> cir) {
		cir.setReturnValue(DebugStyle.apply(cir.getReturnValue(), ZrClient.config()));
	}

	@Inject(method = "getSystemInformation", at = @At("RETURN"), cancellable = true, require = 0)
	private void zr$right(CallbackInfoReturnable<List<String>> cir) {
		cir.setReturnValue(DebugStyle.apply(cir.getReturnValue(), ZrClient.config()));
	}
	//#else
	/** 1.21.9 and newer build the lines from entries; the two columns meet in one draw call. */
	@ModifyVariable(method = "extractLines", at = @At("HEAD"), argsOnly = true, require = 0)
	private List<String> zr$lines(List<String> lines) {
		return DebugStyle.apply(lines, ZrClient.config());
	}
	//#endif
}
//#endif
