package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.gfx.Draw;
import com.zrlauncher.client.style.Skin;
import com.zrlauncher.client.style.Style;
import com.zrlauncher.client.style.NativeMenuButton;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.resource.language.I18n;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.zrlauncher.legacy.LegacyHooks;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.OptionSliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;

/** Every vanilla button gets the Zr style's background (sliders a track). */
@Mixin(ButtonWidget.class)
abstract class ButtonWidgetMixin implements com.zrlauncher.legacy.LegacyButtonBounds {
	private static final int DANGER = 0xFFF87171;

	@Shadow
	protected int width;
	@Shadow
	protected int height;
	@Override public int zr$width() { return width; }
	@Override public void zr$width(int width) { this.width = width; }
	@Override public int zr$height() { return height; }
	@Shadow
	public int x;
	@Shadow
	public int y;
	@Shadow
	public boolean active;
	@Shadow
	protected boolean hovered;

	//#if MC >= 1.12
	private static final String RENDER = "method_891";
	//#else
	private static final String RENDER = "render";
	//#endif

	@Unique private NativeMenuButton zr$chrome;
	@Unique private String zr$message;
	@Unique private boolean zr$primary;

	@Inject(method = RENDER, at = @At("HEAD"), cancellable = true)
	//#if MC >= 1.12
	private void zr$native(MinecraftClient mc, int mx, int my, float delta, CallbackInfo ci) {
	//#else
	private void zr$native(MinecraftClient mc, int mx, int my, CallbackInfo ci) {
	//#endif
		Object screen = mc.currentScreen;
		if (ZrClient.style() != Style.ZR || screen == null
				|| screen.getClass() != TitleScreen.class && screen.getClass() != GameMenuScreen.class) return;
		ButtonWidget button = (ButtonWidget) (Object) this;
		if (button.getClass() != ButtonWidget.class || !button.visible) return;
		if (!button.message.equals(zr$message)) {
			zr$message = button.message;
			zr$primary = I18n.translate("menu.returnToGame").equals(button.message)
					|| I18n.translate("menu.singleplayer").equals(button.message);
		}
		if (zr$chrome == null) zr$chrome = new NativeMenuButton();
		hovered = mx >= x && my >= y && mx < x + width && my < y + height;
		com.zrlauncher.client.gfx.Gfx g = LegacyHooks.menuGfx();
		zr$chrome.draw(g, x, y, width, height, button.message, zr$primary, active, hovered);
		if (LegacyHooks.isArmedLeave(button)) Draw.outline(g, x, y, x + width, y + height, 2, DANGER);
		ci.cancel();
	}

	/** The left half of the texture: draw the whole Zr button instead. */
	@WrapWithCondition(method = RENDER, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/widget/ButtonWidget;drawTexture(IIIIII)V", ordinal = 0))
	private boolean zr$left(ButtonWidget self, int x0, int y0, int u, int v, int w, int h) {
		if (!ZrClient.restyles()) {
			return true;
		}
		com.zrlauncher.client.gfx.Gfx g = LegacyHooks.gfx();
		if ((Object) this instanceof OptionSliderWidget) {
			Skin.sliderTrack(g, ZrClient.style(), x, y, width, height, hovered);
		} else {
			Skin.button(g, ZrClient.buttonStyle(), x, y, width, height, active, hovered ? 1f : 0f);
		}
		if (LegacyHooks.isArmedLeave(self)) {
			Draw.outline(g, x, y, x + width, y + height, 2, DANGER);
		}
		return false;
	}

	/** The right half: already drawn. */
	@WrapWithCondition(method = RENDER, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/widget/ButtonWidget;drawTexture(IIIIII)V", ordinal = 1))
	private boolean zr$right(ButtonWidget self, int x0, int y0, int u, int v, int w, int h) {
		return !ZrClient.restyles();
	}
}
