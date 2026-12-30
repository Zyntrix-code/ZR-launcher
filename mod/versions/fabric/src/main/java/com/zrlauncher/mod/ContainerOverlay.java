//#if MC >= 1.13
package com.zrlauncher.mod;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.ContainerPeek;
import com.zrlauncher.client.feature.InventorySearch;
import net.minecraft.world.inventory.Slot;

/** What every container screen draws on top: the Inventory Search line and Shulker Peek. Shared by each screen hook. */
public final class ContainerOverlay {
	private ContainerOverlay() {}

	/** The search line and Shulker Peek over a container screen ({@code hovered}: the slot under the cursor, or null). */
	public static void draw(GfxImpl g, Slot hovered, int mouseX, int mouseY) {
		InventorySearch.seen();
		//#if MC >= 1.14
		com.zrlauncher.mod.ContainerSort.hovered = hovered;
		//#endif
		if (ZrClient.config() == null) {
			return;
		}
		InventorySearch.render(g, ZrClient.config());
		if (ZrClient.config().shulkerPeek && hovered != null && hovered.hasItem()) {
			ContainerPeek.hover(g, mouseX, mouseY, hovered.getItem());
		}
	}
}
//#endif
