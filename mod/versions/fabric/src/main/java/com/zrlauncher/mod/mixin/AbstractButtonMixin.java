//#if MC >= 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.gfx.Draw;
import com.zrlauncher.client.style.Skin;
import com.zrlauncher.client.style.Style;
import com.zrlauncher.client.style.NativeMenuButton;
import com.zrlauncher.mod.ZrButton;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Unique;
import com.zrlauncher.mod.Compat;
import com.zrlauncher.mod.DisconnectConfirm;
import com.zrlauncher.mod.GfxImpl;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
//#if MC < 1.19.4
import net.minecraft.client.gui.components.AbstractSliderButton;
import org.spongepowered.asm.mixin.Shadow;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC < 1.21.11
import net.minecraft.resources.Identifier;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
//#if MC >= 26.3
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
//#elif MC >= 1.21.6
import com.mojang.blaze3d.pipeline.RenderPipeline;
//#elif MC >= 1.21.2
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
//#endif
//#endif

/** Every vanilla button gets the Zr style's background. */
//#if MC >= 1.19.4
@Mixin(AbstractButton.class)
//#else
// Before 1.19.4 the background is drawn by AbstractWidget.renderButton, shared by buttons and sliders.
@Mixin(AbstractWidget.class)
//#endif
abstract class AbstractButtonMixin {
	private static final int DANGER = 0xFFF87171;

	@Unique private NativeMenuButton zr$chrome;
	@Unique private Object zr$label;
	@Unique private String zr$text;
	@Unique private String zr$key;
	//#if MC >= 1.20
	@Unique private GfxImpl zr$gfx;
	//#endif

	//#if MC >= 1.19.4
	@Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
	//#else
	@Inject(method = "renderButton", at = @At("HEAD"), cancellable = true)
	//#endif
	//#if MC >= 1.20
	private void zr$native(GuiGraphicsExtractor graphics, int mx, int my, float delta, CallbackInfo ci) {
	//#elif MC >= 1.16
	private void zr$native(com.mojang.blaze3d.vertex.PoseStack pose, int mx, int my, float delta, CallbackInfo ci) {
	//#else
	private void zr$native(int mx, int my, float delta, CallbackInfo ci) {
	//#endif
		Object screen = Compat.screen();
		if (ZrClient.style() != Style.ZR || screen == null
				|| screen.getClass() != TitleScreen.class && screen.getClass() != PauseScreen.class) return;
		AbstractWidget button = (AbstractWidget) (Object) this;
		Class<?> type = button.getClass();
		boolean plain = type == Button.class || type.getEnclosingClass() == Button.class || ZrButton.owns(button);
		//#if MC >= 1.20.2
		boolean corner = screen.getClass() == TitleScreen.class && button instanceof net.minecraft.client.gui.components.SpriteIconButton;
		//#else
		boolean corner = false;
		//#endif
		if (!plain && !corner) return;
		Object label = Compat.label(button);
		if (zr$text == null || label != zr$label) {
			zr$label = label;
			zr$text = Compat.labelText(button);
			zr$key = Compat.labelKey(button, NativeMenuButton.LABELS);
		}
		if (corner && !("options.language".equals(zr$key) || "options.accessibility".equals(zr$key))) return;
		if (!ZrButton.owns(button) && !DisconnectConfirm.isArmed(button)
				&& !NativeMenuButton.LABELS.contains(zr$key)) return;
		if (zr$chrome == null) zr$chrome = new NativeMenuButton();
		//#if MC >= 1.20
		if (zr$gfx == null) zr$gfx = new GfxImpl(graphics);
		else zr$gfx.bind(graphics);
		GfxImpl gfx = zr$gfx;
		//#elif MC >= 1.16
		GfxImpl gfx = GfxImpl.of(pose);
		//#else
		GfxImpl gfx = GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack());
		//#endif
		int x = Compat.widgetX(button), y = Compat.widgetY(button);
		int w = Compat.widgetWidth(button), h = Compat.widgetHeight(button);
		if (corner) {
			zr$chrome.drawIcon(gfx, x, y, w, h, "options.language".equals(zr$key)
					? NativeMenuButton.Glyph.GLOBE : NativeMenuButton.Glyph.PERSON, Compat.widgetActive(button), Compat.widgetHovered(button));
			ci.cancel();
			return;
		}
		zr$chrome.draw(gfx, x, y, w, h, zr$text, "menu.returnToGame".equals(zr$key)
				|| "menu.singleplayer".equals(zr$key), Compat.widgetActive(button), Compat.widgetHovered(button));
		if (DisconnectConfirm.isArmed(button)) Draw.outline(gfx, x, y, x + w, y + h, 2, DANGER);
		ci.cancel();
	}

	//#if MC >= 1.21.11
	@Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
	private void zr$background(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (ZrClient.restyles()) {
			draw(g);
			ci.cancel();
		}
	}
	//#elif MC >= 1.21.2
	// Before 1.21.11 the background sprite is drawn inside renderWidget, tinted by alpha.
	@WrapWithCondition(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = Compat.BLIT_SPRITE_TINTED, ordinal = 0))
	//#if MC >= 1.21.6
	private boolean zr$background(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
	//#else
	private boolean zr$background(GuiGraphicsExtractor g, Function<Identifier, RenderType> pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
	//#endif
		if (ZrClient.restyles()) {
			draw(g);
			return false;
		}
		return true;
	}
	//#elif MC >= 1.20.2
	// 1.20.2 - 1.21.1: the background sprite has no atlas lookup or tint at all.
	@WrapWithCondition(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = Compat.BLIT_SPRITE, ordinal = 0))
	private boolean zr$background(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int w, int h) {
		if (ZrClient.restyles()) {
			draw(g);
			return false;
		}
		return true;
	}
	//#elif MC >= 1.20
	// Before 1.20.2 there's no sprite atlas: renderWidget draws one nine-sliced texture blit.
	@WrapWithCondition(
			method = "extractWidgetRenderState",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitNineSliced(Lnet/minecraft/resources/Identifier;IIIIIIIIII)V"))
	private boolean zr$background(GuiGraphicsExtractor g, Identifier sprite, int x, int y, int width, int height,
			int leftBorder, int topBorder, int textureWidth, int textureHeight, int u, int v) {
		if (ZrClient.restyles()) {
			draw(g);
			return false;
		}
		return true;
	}
	//#elif MC >= 1.19.4
	// 1.19.4: one static nine-sliced blit (pose, x, y, width, height, then six texture numbers).
	@WrapWithCondition(
			method = "extractWidgetRenderState",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractButton;blitNineSliced(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIIIIIII)V"))
	private boolean zr$background(com.mojang.blaze3d.vertex.PoseStack pose, int x, int y, int width, int height,
			int a, int b, int c, int d, int e, int f) {
		if (ZrClient.restyles()) {
			draw(GfxImpl.of(pose), x, y, width, height);
			return false;
		}
		return true;
	}
	//#else
	// 1.15 - 1.19.3: renderButton draws the background as two blits (left half, right half) of widgets.png,
	// for buttons and slider tracks alike; the first draws the whole Zr widget, the second is dropped.
	@Shadow
	protected int width;

	//#if MC >= 1.16
	@WrapWithCondition(
			method = "renderButton",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractWidget;blit(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIII)V",
					ordinal = 0))
	private boolean zr$background(AbstractWidget self, com.mojang.blaze3d.vertex.PoseStack pose, int x, int y, int u, int v, int w, int h) {
		if (restyled()) {
			drawWidget(GfxImpl.of(pose), x, y, h);
			return false;
		}
		return true;
	}

	@WrapWithCondition(
			method = "renderButton",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractWidget;blit(Lcom/mojang/blaze3d/vertex/PoseStack;IIIIII)V",
					ordinal = 1))
	private boolean zr$backgroundRight(AbstractWidget self, com.mojang.blaze3d.vertex.PoseStack pose, int x, int y, int u, int v, int w, int h) {
		return !restyled();
	}
	//#else
	// 1.15 has no PoseStack to pass around: the GUI draws with the global matrix.
	@WrapWithCondition(
			method = "renderButton",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractWidget;blit(IIIIII)V",
					ordinal = 0))
	private boolean zr$background(AbstractWidget self, int x, int y, int u, int v, int w, int h) {
		if (restyled()) {
			drawWidget(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), x, y, h);
			return false;
		}
		return true;
	}

	@WrapWithCondition(
			method = "renderButton",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/components/AbstractWidget;blit(IIIIII)V",
					ordinal = 1))
	private boolean zr$backgroundRight(AbstractWidget self, int x, int y, int u, int v, int w, int h) {
		return !restyled();
	}
	//#endif

	/** Only plain buttons and sliders: other widgets that reach AbstractWidget.renderButton keep their look. */
	private boolean restyled() {
		Object self = this;
		return ZrClient.restyles() && (self instanceof AbstractButton || self instanceof AbstractSliderButton);
	}

	private void drawWidget(GfxImpl gfx, int x, int y, int height) {
		AbstractWidget w = (AbstractWidget) (Object) this;
		if (w instanceof AbstractSliderButton) {
			Skin.sliderTrack(gfx, ZrClient.style(), x, y, width, height, Compat.widgetHovered(w));
		} else {
			draw(gfx, x, y, width, height);
		}
	}
	//#endif

	//#if MC >= 1.20
	private void draw(GuiGraphicsExtractor g) {
		AbstractWidget w = (AbstractWidget) (Object) this;
		draw(new GfxImpl(g), w.getX(), w.getY(), w.getWidth(), w.getHeight());
	}
	//#endif

	private void draw(GfxImpl gfx, int x, int y, int width, int height) {
		AbstractWidget w = (AbstractWidget) (Object) this;
		float hover = Compat.widgetHovered(w) ? 1f : 0f;
		Skin.button(gfx, ZrClient.buttonStyle(), x, y, width, height, Compat.widgetActive(w), hover);
		if (DisconnectConfirm.isArmed(w)) {
			Draw.outline(gfx, x, y, x + width, y + height, 2, DANGER);
		}
	}
}
//#endif
