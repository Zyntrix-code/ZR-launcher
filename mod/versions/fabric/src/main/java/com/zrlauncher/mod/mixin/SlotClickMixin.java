//#if MC >= 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.mod.InventorySlots;
import com.zrlauncher.client.feature.SlotLocks;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lock Slots: a click on a locked slot (or a number-key swap with one) goes nowhere; the lock key + click locks. */
@Mixin(AbstractContainerScreen.class)
abstract class SlotClickMixin {
	@Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V",
			at = @At("HEAD"), cancellable = true, require = 0)
	private void zr$lock(Slot slot, int slotId, int button, ContainerInput type, CallbackInfo ci) {
		if (ZrClient.config() == null || ZrClient.platform() == null) {
			return;
		}
		// A hotbar key or the off-hand key swaps the clicked slot with hotbar slot "button" (or 40 for the off hand).
		int swapWith = type == ContainerInput.SWAP ? button : -1;
		if (SlotLocks.click(ZrClient.config(), ZrClient.platform(), InventorySlots.index(slot), swapWith)) {
			ci.cancel();
		}
	}
}
//#endif
