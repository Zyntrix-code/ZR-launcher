package com.zrlauncher.legacy;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.servers.DisconnectedPage;
import com.zrlauncher.client.servers.ServersPage;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;

/** Zr's browser is the default; the native list is an explicit, per-screen choice. */
public final class ServerMenus {
	private static final Set<Screen> VANILLA = Collections.newSetFromMap(new WeakHashMap<Screen, Boolean>());
	/** The player picked the game's own server list: its disconnect screen stays the game's too. */
	private static boolean vanillaList;
	private static Screen disconnectedScreen;
	private static DisconnectedPage disconnectedPage;
	private ServerMenus() {}

	public static void tick() {
		Screen screen = MinecraftClient.getInstance().currentScreen;
		if (prefersZr(screen)) {
			open(screen);
		}
	}

	private static boolean prefersZr(Screen screen) {
		// A mod's own multiplayer screen must never be redirected.
		return ZrClient.restyles() && screen != null
				&& (screen.getClass() == MultiplayerScreen.class
						|| (screen.getClass() == DisconnectedScreen.class && !vanillaList))
				&& !VANILLA.contains(screen);
	}

	/** A native screen is about to open: Zr's takes its place without the native one showing first. */
	public static boolean intercept(Screen screen) {
		if (!prefersZr(screen)) {
			return false;
		}
		open(screen);
		return true;
	}

	/** Closing Right Shift must restore the selected browser, without a native-screen flash. */
	public static void returnTo(Screen screen) {
		if (prefersZr(screen)) open(screen);
		else MinecraftClient.getInstance().setScreen(screen);
	}

	public static void open(Screen original) {
		VANILLA.remove(original);
		Runnable vanilla = () -> {
			VANILLA.add(original);
			vanillaList = true;
			MinecraftClient.getInstance().setScreen(original);
		};
		if (original instanceof DisconnectedScreen) {
			if (disconnectedScreen != original) {
				String[] text = LegacyDisconnectText.read(original);
				disconnectedPage = new DisconnectedPage(text[0], text[1]);
				disconnectedScreen = original;
			}
			ZrClient.platform().openPage(disconnectedPage);
		} else {
			vanillaList = false;
			ZrClient.platform().openPage(new ServersPage(vanilla));
		}
	}
}
