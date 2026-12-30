package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.TitlePanorama;
import com.zrlauncher.client.gfx.Backdrop;
import com.zrlauncher.client.menu.TitleBranding;
import com.zrlauncher.legacy.LegacyHooks;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.font.TextRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replace only vanilla title decoration; keep the native screen and mod widgets. */
@Mixin(TitleScreen.class)
abstract class TitleScreenMixin extends Screen {
	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void zr$background(int mx, int my, float delta, CallbackInfo ci) {
		// Let the game's spinning cube draw once the Zr textures are ready.
		if (TitlePanorama.background() == TitlePanorama.Background.BACKDROP) {
			Backdrop.render(LegacyHooks.gfx(), ZrClient.style());
			ci.cancel();
		}
	}

	/** The panorama's faces: a captured panorama's while one is chosen (see TitlePanorama). Plain Mixin, so Forge too. */
	@ModifyArg(method = "renderPanorama", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/texture/TextureManager;bindTexture(Lnet/minecraft/util/Identifier;)V"))
	private net.minecraft.util.Identifier zr$panoramaFace(net.minecraft.util.Identifier id) {
		return com.zrlauncher.legacy.LegacyTitlePanorama.remap(id);
	}

	@WrapWithCondition(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screen/TitleScreen;fillGradient(IIIIII)V"))
	private boolean zr$panoramaTint(TitleScreen screen, int x0, int y0, int x1, int y1, int top, int bottom) {
		return ZrClient.style() != com.zrlauncher.client.style.Style.ZR;
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void zr$branding(int mx, int my, float delta, CallbackInfo ci) {
		if (ZrClient.restyles()) TitleBranding.draw(LegacyHooks.gfx(), width, height);
		else com.zrlauncher.client.menu.Badge.drawCentered(LegacyHooks.gfx(), width, height);
		ZrClient.renderTitleNotices(LegacyHooks.gfx());
	}

	@WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/TitleScreen;drawTexture(IIIIII)V"))
	private boolean zr$logo(TitleScreen screen, int x, int y, int u, int v, int w, int h) {
		return !ZrClient.restyles();
	}
	//#if MC >= 1.12
	@WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/TitleScreen;drawTexture(IIFFIIFF)V"))
	private boolean zr$edition(int x, int y, float u, float v, int w, int h, float tw, float th) {
		return !ZrClient.restyles();
	}
	//#endif

	@WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/TitleScreen;drawCenteredString(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V"))
	private boolean zr$splash(TitleScreen screen, TextRenderer font, String text, int x, int y, int color) {
		return !ZrClient.restyles();
	}

	@ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/TitleScreen;drawWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V"), index = 1)
	private String zr$clientName(String text) {
		return ZrClient.restyles() && text.startsWith("Minecraft ") ? "Zr Client" : text;
	}
}
