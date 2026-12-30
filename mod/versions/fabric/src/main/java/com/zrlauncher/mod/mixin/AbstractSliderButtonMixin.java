//#if MC >= 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.mod.Compat;
import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.style.Skin;
import com.zrlauncher.mod.GfxImpl;
//#if MC >= 26.3
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
//#elif MC >= 1.21.6
import com.mojang.blaze3d.pipeline.RenderPipeline;
//#elif MC >= 1.21.2
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
//#endif
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vanilla sliders: Zr track and handle. */
@Mixin(AbstractSliderButton.class)
abstract class AbstractSliderButtonMixin {
	//#if MC >= 1.21.2
		@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = Compat.BLIT_SPRITE_TINTED, ordinal = 0))
	//#if MC >= 1.21.6
	private void zr$track(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
	//#else
	private void zr$track(GuiGraphicsExtractor g, Function<Identifier, RenderType> pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
	//#endif
		if (!ZrClient.restyles()) {
			g.blitSprite(pipeline, sprite, x, y, w, h, color);
			return;
		}
		Skin.sliderTrack(new GfxImpl(g), ZrClient.style(), x, y, w, h, ((AbstractWidget) (Object) this).isHoveredOrFocused());
	}

	@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = Compat.BLIT_SPRITE_TINTED, ordinal = 1))
	//#if MC >= 1.21.6
	private void zr$handle(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
	//#else
	private void zr$handle(GuiGraphicsExtractor g, Function<Identifier, RenderType> pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
	//#endif
		if (!ZrClient.restyles()) {
			g.blitSprite(pipeline, sprite, x, y, w, h, color);
			return;
		}
		Skin.sliderHandle(new GfxImpl(g), ZrClient.style(), x, y, w, h, ((AbstractWidget) (Object) this).isHoveredOrFocused());
	}
	//#elif MC >= 1.20.2
	// 1.20.2 - 1.21.1: the track/handle sprites have no atlas lookup or tint at all.
	@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = Compat.BLIT_SPRITE, ordinal = 0))
	private void zr$track(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h) {
		if (!ZrClient.restyles()) {
			g.blitSprite(sprite, x, y, w, h);
			return;
		}
		Skin.sliderTrack(new GfxImpl(g), ZrClient.style(), x, y, w, h, ((AbstractWidget) (Object) this).isHoveredOrFocused());
	}

	@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = Compat.BLIT_SPRITE, ordinal = 1))
	private void zr$handle(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h) {
		if (!ZrClient.restyles()) {
			g.blitSprite(sprite, x, y, w, h);
			return;
		}
		Skin.sliderHandle(new GfxImpl(g), ZrClient.style(), x, y, w, h, ((AbstractWidget) (Object) this).isHoveredOrFocused());
	}
	//#elif MC >= 1.20
	// Before 1.20.2 there's no sprite atlas: renderWidget draws two nine-sliced blits.
	@Redirect(
			method = "extractWidgetRenderState",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitNineSliced(Lnet/minecraft/resources/Identifier;IIIIIIIIII)V",
					ordinal = 0))
	private void zr$track(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int width, int height,
			int leftBorder, int topBorder, int textureWidth, int textureHeight, int u, int v) {
		if (!ZrClient.restyles()) {
			g.blitNineSliced(sprite, x, y, width, height, leftBorder, topBorder, textureWidth, textureHeight, u, v);
			return;
		}
		Skin.sliderTrack(new GfxImpl(g), ZrClient.style(), x, y, width, height, ((AbstractWidget) (Object) this).isHoveredOrFocused());
	}

	@Redirect(
			method = "extractWidgetRenderState",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitNineSliced(Lnet/minecraft/resources/Identifier;IIIIIIIIII)V",
					ordinal = 1))
	private void zr$handle(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int width, int height,
			int leftBorder, int topBorder, int textureWidth, int textureHeight, int u, int v) {
		if (!ZrClient.restyles()) {
			g.blitNineSliced(sprite, x, y, width, height, leftBorder, topBorder, textureWidth, textureHeight, u, v);
			return;
		}
		Skin.sliderHandle(new GfxImpl(g), ZrClient.style(), x, y, width, height, ((AbstractWidget) (Object) this).isHoveredOrFocused());
	}
	//#elif MC >= 1.19.4
	// 1.19.4: two static nine-sliced blits (pose, x, y, width, height, then six texture numbers).
	@Redirect(
			method = "extractWidgetRenderState",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;blitNineSliced(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIIIIIII)V",
					ordinal = 0))
	private void zr$track(com.mojang.blaze3d.vertex.PoseStack pose, int x, int y, int width, int height,
			int a, int b, int c, int d, int e, int f) {
		if (!ZrClient.restyles()) {
			net.minecraft.client.gui.GuiComponent.blitNineSliced(pose, x, y, width, height, a, b, c, d, e, f);
			return;
		}
		Skin.sliderTrack(GfxImpl.of(pose), ZrClient.style(), x, y, width, height, ((AbstractWidget) (Object) this).isHoveredOrFocused());
	}

	@Redirect(
			method = "extractWidgetRenderState",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;blitNineSliced(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIIIIIII)V",
					ordinal = 1))
	private void zr$handle(com.mojang.blaze3d.vertex.PoseStack pose, int x, int y, int width, int height,
			int a, int b, int c, int d, int e, int f) {
		if (!ZrClient.restyles()) {
			net.minecraft.client.gui.GuiComponent.blitNineSliced(pose, x, y, width, height, a, b, c, d, e, f);
			return;
		}
		Skin.sliderHandle(GfxImpl.of(pose), ZrClient.style(), x, y, width, height, ((AbstractWidget) (Object) this).isHoveredOrFocused());
	}
	//#else
	// 1.15 - 1.19.3: renderBg draws the handle as two blits (left half, right half) of widgets.png; the
	// track is AbstractWidget.renderButton's (see AbstractButtonMixin). The first draws the whole handle.
	//#if MC >= 1.16
	@Redirect(
			method = "renderBg",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;blit(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIII)V",
					ordinal = 0))
	private void zr$handle(AbstractSliderButton self, com.mojang.blaze3d.vertex.PoseStack pose, int x, int y, int u, int v, int w, int h) {
		if (ZrClient.restyles()) {
			Skin.sliderHandle(GfxImpl.of(pose), ZrClient.style(), x, y, w * 2, h, Compat.widgetHovered(self));
		} else {
			self.blit(pose, x, y, u, v, w, h);
		}
	}

	@Redirect(
			method = "renderBg",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;blit(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIII)V",
					ordinal = 1))
	private void zr$handleRight(AbstractSliderButton self, com.mojang.blaze3d.vertex.PoseStack pose, int x, int y, int u, int v, int w, int h) {
		if (!ZrClient.restyles()) {
			self.blit(pose, x, y, u, v, w, h);
		}
	}
	//#else
	// 1.15 has no PoseStack to pass around: the GUI draws with the global matrix.
	@Redirect(
			method = "renderBg",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;blit(IIIIII)V",
					ordinal = 0))
	private void zr$handle(AbstractSliderButton self, int x, int y, int u, int v, int w, int h) {
		if (ZrClient.restyles()) {
			Skin.sliderHandle(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), ZrClient.style(), x, y, w * 2, h, Compat.widgetHovered(self));
		} else {
			self.blit(x, y, u, v, w, h);
		}
	}

	@Redirect(
			method = "renderBg",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractSliderButton;blit(IIIIII)V",
					ordinal = 1))
	private void zr$handleRight(AbstractSliderButton self, int x, int y, int u, int v, int w, int h) {
		if (!ZrClient.restyles()) {
			self.blit(x, y, u, v, w, h);
		}
	}
	//#endif
	//#endif
}
//#endif
