package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.legacy.LegacyDisconnectText;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.zrlauncher.client.Lang;
/** Extend the original menus without replacing their screens or existing buttons. */
@Mixin({TitleScreen.class, MultiplayerScreen.class, DisconnectedScreen.class})
abstract class NativeMenuMixin extends Screen {
	@Unique private final java.util.Map<ButtonWidget, Runnable> zr$actions = new java.util.LinkedHashMap<>();
	@Unique private com.zrlauncher.client.servers.DisconnectedPage zr$reconnect;
	@Unique private ButtonWidget zr$cancel;
	@Unique private ButtonWidget zr$main;
	@Unique private ButtonWidget zr$hud;
	@Unique private ButtonWidget zr$replays;
	@Inject(method = "init", at = @At("TAIL"))
	private void zr$init(CallbackInfo ci) {
		zr$actions.clear(); zr$reconnect = null; zr$cancel = null;
		zr$main = zr$add(ZrClient.hubLabel(), () -> ZrClient.platform().openPage(ZrClient.hub()));
		zr$hud = null;
		zr$replays = null;
		if ((Object) this instanceof TitleScreen && ZrClient.style() == com.zrlauncher.client.style.Style.ZR) {
			zr$hud = zr$add(Lang.t("mods.edit_hud"), () -> ZrClient.platform().openPage(new com.zrlauncher.client.menu.HudEditor()));
			if (com.zrlauncher.client.replay.Replays.canWatch()) {
				zr$replays = zr$add(Lang.t("mods.replays"), () -> com.zrlauncher.client.menu.Menus.open("replays"));
			}
		}
		if ((Object) this instanceof MultiplayerScreen) {
			zr$add(Lang.t("platform.zr_servers"), () -> com.zrlauncher.legacy.ServerMenus.open((Screen) (Object) this));
		} else if ((Object) this instanceof DisconnectedScreen) {
			zr$add(Lang.t("platform.zr_disconnect"), () -> com.zrlauncher.legacy.ServerMenus.open((Screen) (Object) this));
			Screen screen = (Screen) (Object) this;
			String[] text = LegacyDisconnectText.read(screen);
			zr$reconnect = new com.zrlauncher.client.servers.DisconnectedPage(text[0], text[1],
					() -> MinecraftClient.getInstance().currentScreen == screen);
			if (zr$reconnect.canReconnect()) {
				zr$add(Lang.t("platform.reconnect"), zr$reconnect::reconnect);
				zr$cancel = zr$add(Lang.t("platform.cancel_auto"), zr$reconnect::cancelReconnect);
			}
		}
	}
	@Unique private ButtonWidget zr$add(String label, Runnable action) {
		ButtonWidget button = new ButtonWidget(9500 + zr$actions.size(), 4, 4, 76, 20, label);
		zr$actions.put(button, action); buttons.add(button); return button;
	}
	@Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
	private void zr$click(ButtonWidget button, CallbackInfo ci) {
		Runnable action = zr$actions.get(button);
		if (action != null) { action.run(); ci.cancel(); }
	}
	@Inject(method = "render", at = @At("HEAD"))
	private void zr$layout(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (zr$reconnect != null) {
			if (zr$cancel != null) zr$cancel.visible = zr$reconnect.autoOn();
			zr$reconnect.tickReconnect();
		}
		java.util.List<ButtonWidget> placed = new java.util.ArrayList<>();
		for (ButtonWidget b : buttons) if (!zr$actions.containsKey(b) && b.visible) placed.add(b);
		for (ButtonWidget button : zr$actions.keySet()) {
			if (!button.visible) continue;
			if (button == zr$hud || button == zr$replays) {
				// Nearest the corner first: Replays, then Edit HUD; only the ones present take a place.
				int x = width - 82 - 80 * (button == zr$hud && zr$replays != null && zr$replays.visible ? 1 : 0);
				if (x >= 4 && zr$free(x, 6, 76, placed, null, null)) {
					button.x = x;
					button.y = 6;
					placed.add(button);
					continue;
				}
			}
			if (button == zr$main && (Object) this instanceof TitleScreen && ZrClient.restyles() && zr$center(button, placed)) {
				placed.add(button); continue;
			}
			((com.zrlauncher.legacy.LegacyButtonBounds) button).zr$width(76);
			boolean found = false;
			for (int y = 4; y + 20 <= height - 4 && !found; y += 24) {
				for (int x = 4; x + 76 <= width - 4; x += 80) {
					boolean free = true;
					for (ButtonWidget b : placed) {
						com.zrlauncher.legacy.LegacyButtonBounds size = (com.zrlauncher.legacy.LegacyButtonBounds) b;
						if (x < b.x + size.zr$width() + 3 && x + 79 > b.x && y < b.y + size.zr$height() + 3 && y + 23 > b.y) { free = false; break; }
					}
					if (free) { button.x = x; button.y = y; placed.add(button); found = true; break; }
				}
			}
		}
	}

	@Unique private boolean zr$center(ButtonWidget main, java.util.List<ButtonWidget> placed) {
		ButtonWidget options = null, quit = null;
		for (ButtonWidget b : placed) {
			if (b.getClass() != ButtonWidget.class) continue;
			if (b.id == 0) options = b;
			if (b.id == 4) quit = b;
		}
		if (options != null && quit != null && options.y == quit.y) {
			int left = options.x, right = quit.x + ((com.zrlauncher.legacy.LegacyButtonBounds) quit).zr$width();
			int third = (right - left - 8) / 3;
			if (third >= 50 && zr$free(left + third + 4, options.y, third, placed, options, quit)) {
				((com.zrlauncher.legacy.LegacyButtonBounds) options).zr$width(third);
				main.x = left + third + 4; main.y = options.y;
				((com.zrlauncher.legacy.LegacyButtonBounds) main).zr$width(third);
				quit.x = left + (third + 4) * 2;
				((com.zrlauncher.legacy.LegacyButtonBounds) quit).zr$width(right - quit.x);
				return true;
			}
		}
		for (int y = height / 4 + 48; y + 20 < height - 16; y += 24) {
			if (zr$free(width / 2 - 38, y, 76, placed, null, null)) {
				main.x = width / 2 - 38; main.y = y;
				((com.zrlauncher.legacy.LegacyButtonBounds) main).zr$width(76); return true;
			}
		}
		return false;
	}

	@Unique private boolean zr$free(int x, int y, int w, java.util.List<ButtonWidget> placed, ButtonWidget a, ButtonWidget b) {
		for (ButtonWidget other : placed) {
			if (other == a || other == b) continue;
			com.zrlauncher.legacy.LegacyButtonBounds size = (com.zrlauncher.legacy.LegacyButtonBounds) other;
			if (x < other.x + size.zr$width() + 3 && x + w + 3 > other.x && y < other.y + size.zr$height() + 3 && y + 23 > other.y) return false;
		}
		return true;
	}
}
