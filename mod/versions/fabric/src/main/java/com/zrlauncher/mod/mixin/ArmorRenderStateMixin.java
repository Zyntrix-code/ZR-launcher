//#if MC >= 1.21.2
package com.zrlauncher.mod.mixin;

import com.zrlauncher.mod.ArmorVisibility;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HumanoidRenderState.class)
abstract class ArmorRenderStateMixin implements ArmorVisibility {
	@Unique
	private boolean zr$localPlayer;

	@Override
	public boolean zr$isLocalPlayer() {
		return zr$localPlayer;
	}

	@Override
	public void zr$setLocalPlayer(boolean local) {
		zr$localPlayer = local;
	}
}
//#endif
