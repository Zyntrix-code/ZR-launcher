//#if MC >= 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.notice.Notices;
import com.zrlauncher.mod.GfxImpl;
import com.zrlauncher.mod.PageScreen;
//#if MC >= 1.20
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pop-ups (a screenshot just taken, a friend's message) on the screens that cover the game: the connecting
 * and loading screens. Without this they wait, unseen, until the game shows again.
 */
@Mixin(Screen.class)
abstract class ScreenNoticesMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	//#if MC >= 1.20
	private void zr$notices(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		zr$draw(new GfxImpl(g));
	}
	//#elif MC >= 1.16
	private void zr$notices(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		zr$draw(GfxImpl.of(pose));
	}
	//#else
	private void zr$notices(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		zr$draw(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()));
	}
	//#endif

	private void zr$draw(GfxImpl g) {
		Object self = this;
		if (self instanceof PageScreen || self instanceof TitleScreen || ZrClient.platform() == null || ZrClient.config() == null) {
			return;
		}
		// In the game the HUD shows them; these screens cover it (loading the world is already "in the game").
		String name = self.getClass().getSimpleName();
		boolean covers = name.equals("ReceivingLevelScreen") || name.equals("LevelLoadingScreen") || name.equals("ProgressScreen");
		if (!ZrClient.platform().inWorld() || covers) {
			com.zrlauncher.client.gfx.Draw.fancy = ZrClient.config().fancy;
			Notices.render(g, ZrClient.style());
		}
	}
}
//#endif
