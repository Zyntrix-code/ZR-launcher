//#if MC >= 1.14 && MC < 1.20.2
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.style.NativeMenuButton;
import com.zrlauncher.client.style.Style;
import com.zrlauncher.mod.Compat;
import com.zrlauncher.mod.GfxImpl;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The title screen's language and accessibility buttons: hollow like the other Zr buttons, with a light icon. */
@Mixin(ImageButton.class)
abstract class ImageButtonMixin {
	@Unique private static final java.util.List<String> KEYS = java.util.Arrays.asList(
			"narrator.button.language", "narrator.button.accessibility");
	@Unique private NativeMenuButton zr$chrome;
	@Unique private Object zr$label;
	@Unique private String zr$key;

	//#if MC >= 1.19.4
	@Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
	//#else
	@Inject(method = "renderButton", at = @At("HEAD"), cancellable = true)
	//#endif
	//#if MC >= 1.20
	private void zr$icon(GuiGraphicsExtractor graphics, int mx, int my, float delta, CallbackInfo ci) {
	//#elif MC >= 1.16
	private void zr$icon(com.mojang.blaze3d.vertex.PoseStack pose, int mx, int my, float delta, CallbackInfo ci) {
	//#else
	private void zr$icon(int mx, int my, float delta, CallbackInfo ci) {
	//#endif
		Object screen = Compat.screen();
		if (ZrClient.style() != Style.ZR || screen == null || screen.getClass() != TitleScreen.class) return;
		AbstractWidget button = (AbstractWidget) (Object) this;
		if (!button.visible) return;
		Object label = Compat.label(button);
		if (zr$key == null || label != zr$label) {
			zr$label = label;
			zr$key = Compat.labelKey(button, KEYS);
		}
		if (!KEYS.contains(zr$key)) return;
		if (zr$chrome == null) zr$chrome = new NativeMenuButton();
		//#if MC >= 1.20
		GfxImpl gfx = new GfxImpl(graphics);
		//#elif MC >= 1.16
		GfxImpl gfx = GfxImpl.of(pose);
		//#else
		GfxImpl gfx = GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack());
		//#endif
		zr$chrome.drawIcon(gfx, Compat.widgetX(button), Compat.widgetY(button), Compat.widgetWidth(button),
				Compat.widgetHeight(button), "narrator.button.language".equals(zr$key)
						? NativeMenuButton.Glyph.GLOBE : NativeMenuButton.Glyph.PERSON,
				Compat.widgetActive(button), Compat.widgetHovered(button));
		ci.cancel();
	}
}
//#endif
