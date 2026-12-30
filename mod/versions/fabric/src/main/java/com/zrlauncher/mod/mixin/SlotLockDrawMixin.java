//#if MC >= 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.mod.InventorySlots;
import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.feature.InventorySearch;
import com.zrlauncher.client.feature.SlotLocks;
import com.zrlauncher.mod.GfxImpl;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//#if MC >= 1.20
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lock Slots: a padlock on every locked slot, drawn with the slot's own item (so under tooltips). */
@Mixin(AbstractContainerScreen.class)
abstract class SlotLockDrawMixin {
	//#if MC >= 1.21.11
	@Inject(method = "extractSlot", at = @At("TAIL"), require = 0)
	private void zr$padlock(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
		zr$draw(new GfxImpl(g), slot);
	}
	//#elif MC >= 1.20
	@Inject(method = "extractSlot", at = @At("TAIL"), require = 0)
	private void zr$padlock(GuiGraphicsExtractor g, Slot slot, CallbackInfo ci) {
		zr$draw(new GfxImpl(g), slot);
	}
	//#elif MC >= 1.16
	@Inject(method = "renderSlot", at = @At("TAIL"), require = 0)
	private void zr$padlock(com.mojang.blaze3d.vertex.PoseStack pose, Slot slot, CallbackInfo ci) {
		zr$draw(GfxImpl.of(pose), slot);
	}
	//#else
	@Inject(method = "renderSlot", at = @At("TAIL"), require = 0)
	private void zr$padlock(Slot slot, CallbackInfo ci) {
		zr$draw(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), slot);
	}
	//#endif

	private static void zr$draw(GfxImpl g, Slot slot) {
		ClientConfig c = ZrClient.config();
		if (c == null) {
			return;
		}
		int index = InventorySlots.index(slot);
		if (c.slotLocks && index >= 0 && SlotLocks.locked(c, index)) {
			SlotLocks.draw(g, slot.x, slot.y);
		}
		if (c.containerSearch && InventorySearch.filtering()) {
			InventorySearch.slot(g, slot.x, slot.y, slot.hasItem() ? slot.getItem().getHoverName().getString() : null);
		}
	}
}
//#endif
