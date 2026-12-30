package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.feature.ArmorHider;
import com.zrlauncher.legacy.LegacyHooks;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.SurvivalInventoryScreen;
//#if MC < 1.12
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.item.ItemStack;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
abstract class ArmorInventoryMixin {
	@Shadow protected int x;
	@Shadow protected int y;
	//#if MC >= 1.12
	@Shadow protected abstract boolean isPointWithinBounds(int x, int y, int width, int height, int mouseX, int mouseY);
	//#endif
	@Unique private boolean zr$checkboxPressed;

	// The slot loop has finished, and vanilla still has the slot-local matrix on the stack.
	@Inject(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;drawForeground(II)V"))
	private void zr$buttons(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if ((Object) this instanceof SurvivalInventoryScreen) {
			LegacyHooks.drawArmorCheckboxes();
		}
	}

	//#if MC < 1.12
	@Inject(method = "render", at = @At("TAIL"))
	private void zr$checkboxTooltip(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if ((Object) this instanceof SurvivalInventoryScreen) {
			LegacyHooks.drawArmorTooltip(x, y, mouseX, mouseY);
		}
	}
	//#endif

	//#if MC >= 1.12
	@Inject(method = "renderTooltip(II)V", at = @At("HEAD"), cancellable = true)
	private void zr$tooltip(int mouseX, int mouseY, CallbackInfo ci) {
		if ((Object) this instanceof SurvivalInventoryScreen
				&& isPointWithinBounds(mouseX - x, mouseY - y, 1, 1, mouseX, mouseY)
				&& LegacyHooks.drawArmorTooltip(x, y, mouseX, mouseY)) ci.cancel();
	}
	//#else
	@WrapOperation(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;renderTooltip(Lnet/minecraft/item/ItemStack;II)V"))
	private void zr$itemTooltip(HandledScreen screen, ItemStack stack, int mouseX, int mouseY, Operation<Void> original) {
		if (!((Object) this instanceof SurvivalInventoryScreen)
				|| ArmorHider.hoveredPiece(x, y, mouseX, mouseY) == null) {
			original.call(screen, stack, mouseX, mouseY);
		}
	}
	//#endif

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void zr$toggle(int mouseX, int mouseY, int button, CallbackInfo ci) {
		if (button == 0) {
			zr$checkboxPressed = (Object) this instanceof SurvivalInventoryScreen
					&& ArmorHider.click(x, y, mouseX, mouseY, button);
			if (zr$checkboxPressed) ci.cancel();
		}
	}

	@Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
	private void zr$drag(int mouseX, int mouseY, int button, long elapsed, CallbackInfo ci) {
		if (button == 0 && zr$checkboxPressed) ci.cancel();
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void zr$release(int mouseX, int mouseY, int button, CallbackInfo ci) {
		if (button == 0 && zr$checkboxPressed) {
			zr$checkboxPressed = false;
			ci.cancel();
		}
	}
}
