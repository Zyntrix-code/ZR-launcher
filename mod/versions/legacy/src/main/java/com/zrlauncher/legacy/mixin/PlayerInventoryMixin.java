package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.feature.HotbarScroll;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Scrolling while zoomed zooms (instead of changing the hotbar slot). Otherwise this is the
 * hotbar's own scroll ({@code InventoryPlayer.changeCurrentItem}): with scroll stop on it
 * stops on slot 1 and slot 9. Spectator, creative and chat never call it.
 */
@Mixin(PlayerInventory.class)
abstract class PlayerInventoryMixin {
	@Shadow
	public int selectedSlot;

	@Inject(method = "scrollInHotbar", at = @At("HEAD"), cancellable = true)
	private void zr$zoomScroll(int amount, CallbackInfo ci) {
		if (com.zrlauncher.client.replay.Replays.scroll(amount)) {
			ci.cancel();
			return;
		}
		if (ZrClient.features() != null && ZrClient.features().scroll(amount)) {
			ci.cancel();
			return;
		}
		ClientConfig config = ZrClient.config();
		if (config == null || !config.hotbarScrollStop) {
			return;
		}
		this.selectedSlot = HotbarScroll.wheel(this.selectedSlot, amount, false);
		ci.cancel();
	}
}
