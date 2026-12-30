//#if MC < 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.style.NativeMenuButton;
import com.zrlauncher.client.style.Style;
import com.zrlauncher.mod.Compat;
import com.zrlauncher.mod.GfxImpl;
import net.minecraft.client.gui.widget.LanguageButton;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.13's title language button: hollow like the other Zr buttons, with a light globe. */
@Mixin(LanguageButton.class)
abstract class LanguageButton13Mixin {
	@Unique private NativeMenuButton zr$chrome;

	@Inject(method = "method_891", at = @At("HEAD"), cancellable = true)
	private void zr$icon(int mx, int my, float delta, CallbackInfo ci) {
		Object screen = Compat.screen();
		if (ZrClient.style() != Style.ZR || screen == null || screen.getClass() != TitleScreen.class) return;
		LanguageButton button = (LanguageButton) (Object) this;
		if (!button.visible) return;
		if (zr$chrome == null) zr$chrome = new NativeMenuButton();
		int w = Compat.widgetWidth(button), h = Compat.widgetHeight(button);
		boolean hovered = mx >= button.x && my >= button.y && mx < button.x + w && my < button.y + h;
		zr$chrome.drawIcon(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), button.x, button.y, w, h,
				NativeMenuButton.Glyph.GLOBE, button.active, hovered);
		ci.cancel();
	}
}
//#endif
