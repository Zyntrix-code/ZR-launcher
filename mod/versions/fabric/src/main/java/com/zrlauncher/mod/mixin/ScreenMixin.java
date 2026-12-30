package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.TitlePanorama;
import com.zrlauncher.client.gfx.Backdrop;
import com.zrlauncher.mod.GfxImpl;
import com.zrlauncher.mod.VulkanCompat;
//#if MC >= 1.20
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if MC >= 1.20.6
import net.minecraft.client.gui.screens.TitleScreen;
//#endif
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Menus outside a world show the Zr night instead of the panorama (1.20.6+) or the dirt
 * background (before; the title screen's own panorama is TitleScreenMixin's).
 */
@Mixin(Screen.class)
abstract class ScreenMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"))
	//#if MC >= 1.20
	private void zr$layout(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
	//#elif MC >= 1.16
	private void zr$layout(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo ci) {
	//#else
	private void zr$layout(int mouseX, int mouseY, float delta, CallbackInfo ci) {
	//#endif
		com.zrlauncher.mod.ZrButton.layout((Screen) (Object) this);
	}

	/** The pause menu names Zr in its corner. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	//#if MC >= 1.20
	private void zr$badge(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if ((Object) this instanceof net.minecraft.client.gui.screens.PauseScreen) {
			com.zrlauncher.client.menu.Badge.drawCorner(new GfxImpl(g), ((Screen) (Object) this).width, ((Screen) (Object) this).height);
		}
	}
	//#elif MC >= 1.16
	private void zr$badge(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if ((Object) this instanceof net.minecraft.client.gui.screens.PauseScreen) {
			com.zrlauncher.client.menu.Badge.drawCorner(GfxImpl.of(pose), ((Screen) (Object) this).width, ((Screen) (Object) this).height);
		}
	}
	//#else
	private void zr$badge(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if ((Object) this instanceof net.minecraft.client.gui.screens.PauseScreen) {
			com.zrlauncher.client.menu.Badge.drawCorner(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), ((Screen) (Object) this).width, ((Screen) (Object) this).height);
		}
	}
	//#endif

	//#if MC >= 1.20.6
	@Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
	private void zr$backdrop(GuiGraphicsExtractor g, float delta, CallbackInfo ci) {
		if ((Object) this instanceof TitleScreen) {
			if (TitlePanorama.background() == TitlePanorama.Background.BACKDROP) {
				Backdrop.render(new GfxImpl(g), ZrClient.style());
				ci.cancel();
			}
			return;
		}
		zr$draw(new GfxImpl(g), ci);
	}
	//#elif MC >= 1.20
	@Inject(method = "renderDirtBackground", at = @At("HEAD"), cancellable = true)
	private void zr$backdrop(GuiGraphicsExtractor g, CallbackInfo ci) {
		zr$draw(new GfxImpl(g), ci);
	}
	//#elif MC >= 1.19.4
	@Inject(method = "renderDirtBackground", at = @At("HEAD"), cancellable = true)
	private void zr$backdrop(com.mojang.blaze3d.vertex.PoseStack pose, CallbackInfo ci) {
		zr$draw(GfxImpl.of(pose), ci);
	}
	//#else
	// Before 1.19.4 the dirt is drawn with the global matrix, offset by an int.
	@Inject(method = "renderDirtBackground", at = @At("HEAD"), cancellable = true)
	private void zr$backdrop(int offset, CallbackInfo ci) {
		zr$draw(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), ci);
	}
	//#endif

	private static void zr$draw(GfxImpl gfx, CallbackInfo ci) {
		if (ZrClient.restyles()) {
			Backdrop.render(gfx, ZrClient.style());
			// Under VulkanMod the game's panorama still draws (hidden under the backdrop): VulkanMod's
			// menu blur crashes the graphics driver when nothing was drawn into the frame before it.
			if (!VulkanCompat.ACTIVE) {
				ci.cancel();
			}
		}
	}
}
