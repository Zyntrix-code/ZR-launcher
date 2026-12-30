package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.feature.ArmorHider;
import com.zrlauncher.mod.GfxImpl;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//#if MC >= 1.20
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC < 1.21.6
import com.mojang.blaze3d.vertex.PoseStack;
//#endif
//#if MC >= 1.21.9
import net.minecraft.client.input.MouseButtonEvent;
import com.zrlauncher.mod.compat.KeyCodes;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
abstract class ArmorInventoryMixin {
	@Shadow protected int leftPos;
	@Shadow protected int topPos;

	@Shadow protected abstract boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY);
	@Unique private boolean zr$checkboxPressed;

	//#if MC >= 1.21.6
	@Inject(method = "extractContents", at = @At("TAIL"))
	private void zr$buttons(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if ((Object) this instanceof InventoryScreen) {
			ArmorHider.drawCheckboxes(new GfxImpl(graphics), leftPos, topPos);
		}
	}
	//#else
	// Before GUI strata, renderLabels follows the slot items and precedes the floating item.
	@Inject(method = "extractRenderState", at = @At(value = "INVOKE",
	//#if MC >= 1.20
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
	private void zr$buttons(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		PoseStack pose = graphics.pose();
		GfxImpl gfx = new GfxImpl(graphics);
	//#elif MC >= 1.16
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lcom/mojang/blaze3d/vertex/PoseStack;II)V"))
	private void zr$buttons(PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		GfxImpl gfx = GfxImpl.of(pose);
	//#else
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(II)V"))
	private void zr$buttons(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		PoseStack pose = new PoseStack();
		GfxImpl gfx = GfxImpl.of(pose);
	//#endif
		if ((Object) this instanceof InventoryScreen) {
			pose.pushPose();
			try {
				//#if MC >= 1.20
				pose.translate(0, 0, 200);
				//#else
				// Older item renderers add depth on top of the container's own slot offset.
				pose.translate(0, 0, 300);
				//#endif
				ArmorHider.drawCheckboxes(gfx, 0, 0);
			} finally {
				pose.popPose();
			}
		}
	}
	//#endif

	//#if MC >= 26.1
	@Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
	//#else
	@Inject(method = "renderTooltip", at = @At("HEAD"), cancellable = true)
	//#endif
	//#if MC >= 1.20
	private void zr$tooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
	//#elif MC >= 1.16
	private void zr$tooltip(PoseStack pose, int mouseX, int mouseY, CallbackInfo ci) {
	//#else
	private void zr$tooltip(int mouseX, int mouseY, CallbackInfo ci) {
	//#endif
		if (!((Object) this instanceof InventoryScreen)
				|| ArmorHider.hoveredPiece(leftPos, topPos, mouseX, mouseY) == null
				|| !isHovering(mouseX - leftPos, mouseY - topPos, 1, 1, mouseX, mouseY)) return;
		//#if MC >= 1.20
		ArmorHider.drawTooltip(new GfxImpl(graphics), leftPos, topPos, mouseX, mouseY);
		//#elif MC >= 1.16
		ArmorHider.drawTooltip(GfxImpl.of(pose), leftPos, topPos, mouseX, mouseY);
		//#else
		ArmorHider.drawTooltip(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), leftPos, topPos, mouseX, mouseY);
		//#endif
		ci.cancel();
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	//#if MC >= 1.21.9
	private void zr$toggle(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> ci) {
		double mouseX = event.x();
		double mouseY = event.y();
		int button = event.button() == KeyCodes.MOUSE_LEFT ? 0 : -1;
	//#else
	private void zr$toggle(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> ci) {
	//#endif
		if (button == 0) {
			zr$checkboxPressed = (Object) this instanceof InventoryScreen
					&& ArmorHider.click(leftPos, topPos, mouseX, mouseY, button);
			if (zr$checkboxPressed) ci.setReturnValue(true);
		}
	}

	@Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
	//#if MC >= 1.21.9
	private void zr$drag(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> ci) {
		int button = event.button() == KeyCodes.MOUSE_LEFT ? 0 : -1;
	//#else
	private void zr$drag(double mouseX, double mouseY, int button, double dx, double dy, CallbackInfoReturnable<Boolean> ci) {
	//#endif
		if (button == 0 && zr$checkboxPressed) ci.setReturnValue(true);
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	//#if MC >= 1.21.9
	private void zr$release(MouseButtonEvent event, CallbackInfoReturnable<Boolean> ci) {
		int button = event.button() == KeyCodes.MOUSE_LEFT ? 0 : -1;
	//#else
	private void zr$release(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> ci) {
	//#endif
		if (button == 0 && zr$checkboxPressed) {
			zr$checkboxPressed = false;
			ci.setReturnValue(true);
		}
	}
}
