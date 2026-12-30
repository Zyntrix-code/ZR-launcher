package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.menu.PauseMenuLayout;
import com.zrlauncher.legacy.LegacyButtonBounds;
import com.zrlauncher.legacy.LegacyHooks;
import com.zrlauncher.client.gfx.Draw;
import com.zrlauncher.client.gfx.Gfx;
import com.zrlauncher.client.style.Style;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pause menu: an Zr button, and leaving takes a second click (when that's on). */
@Mixin(GameMenuScreen.class)
abstract class GameMenuScreenMixin extends Screen {
	private static final int ZR_ID = 950;
	private static final int BACK_ID = 4;
	/** Minecraft's "Disconnect" / "Save and Quit to Title" button. */
	private static final int LEAVE_ID = 1;
	@Unique
	private ButtonWidget zr$hubButton;
	@Unique
	private boolean zr$d4Placed;

	@Inject(method = "init", at = @At("TAIL"))
	private void zr$button(CallbackInfo ci) {
		LegacyHooks.disarmLeave();
		ButtonWidget zr = new ButtonWidget(ZR_ID, 0, 0, ZrClient.hubLabel());
		zr$hubButton = zr;
		zr$d4Placed = false;
		// D4 puts Zr next to Options; otherwise the render-time full-width row below places it.
		zr.visible = false;
		if (ZrClient.style() == com.zrlauncher.client.style.Style.ZR) {
			ButtonWidget options = null, lan = null;
			for (ButtonWidget button : buttons) {
				if (button.getClass() != ButtonWidget.class) continue;
				if (button.id == 0) options = button;
				if (button.id == 7) lan = button;
			}
			if (options != null && lan != null && options.y == lan.y) {
				com.zrlauncher.legacy.LegacyButtonBounds opts = (com.zrlauncher.legacy.LegacyButtonBounds) options;
				com.zrlauncher.legacy.LegacyButtonBounds share = (com.zrlauncher.legacy.LegacyButtonBounds) lan;
				int right = lan.x + share.zr$width();
				int y = options.y - 24;
				boolean free = true;
				for (ButtonWidget other : buttons) {
					if (other == options || other == lan || !other.visible) continue;
					com.zrlauncher.legacy.LegacyButtonBounds bounds = (com.zrlauncher.legacy.LegacyButtonBounds) other;
					if (other.x < right && other.x + bounds.zr$width() > options.x
							&& other.y < y + ((com.zrlauncher.legacy.LegacyButtonBounds) zr).zr$height() && other.y + bounds.zr$height() > y) {
						free = false;
						break;
					}
				}
				if (free) {
					int half = (right - options.x - 4) / 2;
					zr.x = options.x + half + 4;
					zr.y = y;
					((com.zrlauncher.legacy.LegacyButtonBounds) zr).zr$width(right - zr.x);
					options.y = y;
					opts.zr$width(half);
					lan.x = options.x;
					share.zr$width(right - lan.x);
					zr.visible = true;
					zr$d4Placed = true;
				}
			}
		}
		buttons.add(zr);
	}

	@WrapWithCondition(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screen/GameMenuScreen;renderBackground()V"))
	private boolean zr$dim(GameMenuScreen screen) {
		if (ZrClient.style() != Style.ZR || screen.getClass() != GameMenuScreen.class) return true;
		LegacyHooks.menuGfx().fill(0, 0, width, height, 0x8C070E1B);
		return false;
	}

	@WrapWithCondition(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screen/GameMenuScreen;drawCenteredString(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V"))
	private boolean zr$heading(GameMenuScreen screen, TextRenderer font, String label, int cx, int y, int color) {
		if (ZrClient.style() != Style.ZR || screen.getClass() != GameMenuScreen.class) return true;
		Gfx gfx = LegacyHooks.menuGfx();
		boolean previous = gfx.menuText(Draw.TEST_MENU_FANCY);
		try {
			Draw.centered(gfx, label, cx, Math.max(y, height / 4 - 18), Style.D4.text, true);
		} finally {
			gfx.menuText(previous);
		}
		return false;
	}

	@Inject(method = "render", at = @At("HEAD"))
	private void zr$layout(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (zr$hubButton == null || zr$d4Placed) return;
		ButtonWidget back = null, leave = null;
		for (ButtonWidget button : buttons) {
			if (!button.visible) continue;
			if (button.id == BACK_ID) back = button;
			if (button.id == LEAVE_ID) leave = button;
		}
		if (back == null) back = leave;
		if (back == null) {
			zr$hubButton.visible = false;
			return;
		}
		if (leave == null) leave = back;
		int x = Math.max(0, back.x);
		int rowWidth = Math.min(width, back.x + ((LegacyButtonBounds) back).zr$width()) - x;
		LegacyButtonBounds hubBounds = (LegacyButtonBounds) zr$hubButton;
		PauseMenuLayout layout = new PauseMenuLayout(x, rowWidth, hubBounds.zr$height(), height);
		// The heading is drawn separately from the buttons.
		layout.avoid(x, 40, rowWidth, 9);
		for (ButtonWidget button : buttons) {
			if (!button.visible || button == zr$hubButton) continue;
			LegacyButtonBounds bounds = (LegacyButtonBounds) button;
			layout.avoid(button.x, button.y, bounds.zr$width(), bounds.zr$height());
		}
		int y = layout.findY(back.y, leave.y + ((LegacyButtonBounds) leave).zr$height());
		zr$hubButton.visible = rowWidth > 0 && y >= 0;
		if (zr$hubButton.visible) {
			zr$hubButton.x = x;
			zr$hubButton.y = y;
			hubBounds.zr$width(rowWidth);
		}
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void zr$badge(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		com.zrlauncher.client.menu.Badge.drawCorner(LegacyHooks.gfx(), width, height);
	}

	@Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
	private void zr$click(ButtonWidget button, CallbackInfo ci) {
		if (button.id == ZR_ID) {
			ZrClient.platform().openPage(ZrClient.hub());
			ci.cancel();
		} else if (button.id == LEAVE_ID && !LegacyHooks.confirmLeave(button)) {
			ci.cancel();
		}
	}
}
