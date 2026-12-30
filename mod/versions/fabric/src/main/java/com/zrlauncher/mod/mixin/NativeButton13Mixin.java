//#if MC < 1.14
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.style.NativeMenuButton;
import com.zrlauncher.client.style.Style;
import com.zrlauncher.mod.ZrButton;
import com.zrlauncher.mod.Compat;
import com.zrlauncher.mod.GfxImpl;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Button.class)
abstract class NativeButton13Mixin {
	@Unique private NativeMenuButton zr$chrome;
	@Unique private String zr$label;
	@Unique private String zr$key;

	@Inject(method = "method_891", at = @At("HEAD"), cancellable = true)
	private void zr$native(int mx, int my, float delta, CallbackInfo ci) {
		Object screen = Compat.screen();
		if (ZrClient.style() != Style.ZR || screen == null
				|| screen.getClass() != TitleScreen.class && screen.getClass() != PauseScreen.class) return;
		Button button = (Button) (Object) this;
		if (!button.visible) return;
		String text = Compat.rawLabel(button);
		if (!text.equals(zr$label)) {
			zr$label = text;
			zr$key = Compat.labelKey(button, NativeMenuButton.LABELS);
		}
		if (!ZrButton.owns(button) && !NativeMenuButton.LABELS.contains(zr$key)) return;
		if (zr$chrome == null) zr$chrome = new NativeMenuButton();
		int w = Compat.widgetWidth(button), h = Compat.widgetHeight(button);
		boolean hovered = mx >= button.x && my >= button.y && mx < button.x + w && my < button.y + h;
		zr$chrome.draw(GfxImpl.of(new com.mojang.blaze3d.vertex.PoseStack()), button.x, button.y, w, h, text,
				"menu.returnToGame".equals(zr$key) || "menu.singleplayer".equals(zr$key), button.active, hovered);
		ci.cancel();
	}
}
//#endif
