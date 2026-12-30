//#if MC >= 1.13
package com.zrlauncher.mod.mixin;

import com.zrlauncher.mod.ContainerOverlay;
import com.zrlauncher.mod.GfxImpl;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//#if MC >= 1.20
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Inventory Search: its line at the top of every chest and inventory screen. */
@Mixin(AbstractContainerScreen.class)
abstract class ContainerSearchMixin {
	@Shadow
	protected Slot hoveredSlot;

	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	//#if MC >= 1.20
	private void zr$search(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		zr$line(new GfxImpl(g), mouseX, mouseY);
	}
	//#elif MC >= 1.16
	private void zr$search(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		zr$line(GfxImpl.of(pose), mouseX, mouseY);
	}
	//#else
	private void zr$search(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		zr$line(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), mouseX, mouseY);
	}
	//#endif

	private void zr$line(GfxImpl g, int mouseX, int mouseY) {
		ContainerOverlay.draw(g, hoveredSlot, mouseX, mouseY);
	}

}
//#endif
