//#if MC >= 1.19.4
package com.zrlauncher.mod;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.Keys;
import com.zrlauncher.client.servers.ServersPage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;

/** Opt-in CI check: actual third-party buttons must open their screens and survive returning. */
public final class TitleCompatTest {
	private TitleCompatTest() {}
	private static TitleScreen fresh;
	private static boolean firstFrameChecked;
	private static Screen customMultiplayer;
	private static Screen nativeMultiplayer;

	/** Check the first frame, before the native two-second fade could finish. */
	public static void rendered(TitleScreen screen) {
		if (screen != fresh || firstFrameChecked) return;
		firstFrameChecked = true;
		try {
			assertTitle(false);
			//#if MC >= 1.14
			for (Object child : screen.children()) {
				if (child instanceof AbstractWidget && ((AbstractWidget) child).visible
						&& ((com.zrlauncher.mod.mixin.WidgetAlphaAccess) child).zr$alpha() < .99f)
					throw new IllegalStateException("Transparent title label on first frame: " + ((AbstractWidget) child).getMessage().getString());
			}
			//#endif
			ZrMod.LOG.info("titlecompat: first frame labels visible and Zr centered");
		} catch (Throwable error) { ZrMod.LOG.error("titlecompat: FAILED", error); Minecraft.getInstance().stop(); }
	}

	static void start() {
		String expected = System.getProperty("zr.selftest.titleMods", "");
		List<Runnable> steps = new ArrayList<>();
		steps.add(() -> { fresh = new TitleScreen(true); Compat.setScreen(fresh); });
		steps.add(() -> {
			if (!firstFrameChecked) throw new IllegalStateException("First title frame was not checked");
			for (String id : new String[]{"modmenu", "flashback"}) {
				boolean wanted = java.util.Arrays.asList(expected.split(",")).contains(id);
				if (FabricLoader.getInstance().isModLoaded(id) != wanted) {
					throw new IllegalStateException("Unexpected test mod state: " + id);
				}
			}
			assertTitle(!expected.isEmpty());
			SelfTest.shot("title-compat-" + (expected.isEmpty() ? "plain" : expected));
		});
		if (expected.contains("modmenu")) {
			visit(steps, "com.terraformersmc.modmenu.gui.ModsScreen",
					"com.terraformersmc.modmenu.gui.widget.ModMenuButtonWidget",
					"com.terraformersmc.modmenu.gui.widget.SmallModMenuButtonWidget");
		}
		if (expected.contains("flashback")) {
			visit(steps, "com.moulberry.flashback.screen.select_replay.SelectReplayScreen", "com.moulberry.flashback.screen.FlashbackButton");
		}
		steps.add(() -> {
			// Exercise Zr's own return-to-title path as well as Minecraft's setScreen path.
			ZrClient.platform().openPage(ZrClient.titleMenu());
		});
		steps.add(() -> {
			assertTitle(!expected.isEmpty());
			customMultiplayer = new JoinMultiplayerScreen(new TitleScreen()) {};
			Compat.setScreen(customMultiplayer);
		});
		steps.add(() -> {
			if (Compat.screen() != customMultiplayer) throw new IllegalStateException("A mod's multiplayer screen was replaced");
			ZrMod.LOG.info("titlecompat: preserved custom multiplayer screen after ticks");
			nativeMultiplayer = new JoinMultiplayerScreen(new TitleScreen());
			Compat.setScreen(nativeMultiplayer);
		});
		steps.add(() -> {
			assertServers();
			SelfTest.shot("servers-default");
			roundTripZrMenu();
			assertServers(); // Must already be Zr, before another tick could hide a native-screen flash.
			ZrMod.LOG.info("titlecompat: Right Shift then Escape immediately restores Zr servers");
			selectVanilla();
		});
		steps.add(() -> {
			assertVanilla(); // Explicit selection must survive ticks and keep the actual modded screen.
			ZrClient.screenKeyPressed(Keys.MENU);
			pageKey(Keys.ESCAPE);
			assertVanilla();
			clickNativeButton("Zr servers");
			assertServers();
			roundTripZrMenu();
			assertServers();
			ZrMod.LOG.info("titlecompat: explicit vanilla choice, Right Shift return and switch back work");
			// Native child screens can return via setScreen, outside PageScreen.onClose.
			Compat.setScreen(nativeMultiplayer);
		});
		steps.add(() -> {
			assertServers();
			pageKey(Keys.ESCAPE);
			assertReturnedToTitle();
			Compat.setScreen(new JoinMultiplayerScreen(new TitleScreen()));
		});
		steps.add(() -> {
			assertServers();
			selectVanilla();
			Compat.screen().onClose();
			assertReturnedToTitle();
			Compat.setScreen(new JoinMultiplayerScreen(new TitleScreen()));
		});
		steps.add(() -> {
			assertServers();
			ZrMod.LOG.info("titlecompat: native return routes recover Zr; fresh multiplayer opens Zr after leaving vanilla");
		});
		steps.add(() -> {
			ZrMod.LOG.info("titlecompat: passed ({})", expected.isEmpty() ? "plain" : expected);
			Minecraft.getInstance().stop();
		});
		java.util.concurrent.ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread thread = new Thread(r, "zr-title-compat-test");
			thread.setDaemon(true);
			return thread;
		});
		for (int i = 0; i < steps.size(); i++) {
			Runnable step = steps.get(i);
			timer.schedule(() -> Minecraft.getInstance().execute(() -> {
				try {
					step.run();
				} catch (Throwable error) {
					ZrMod.LOG.error("titlecompat: FAILED", error);
					timer.shutdownNow();
					Minecraft.getInstance().stop();
				}
			}), 15 + i * 3L, TimeUnit.SECONDS);
		}
	}

	private static void assertServers() {
		if (!(Compat.screen() instanceof PageScreen) || !(((PageScreen) Compat.screen()).page() instanceof ServersPage))
			throw new IllegalStateException("Expected Zr's server browser: " + Compat.screen());
	}

	private static void assertReturnedToTitle() {
		// This checks navigation before the first frame; title widget layout is checked by rendered().
		if (!(Compat.screen() instanceof TitleScreen))
			throw new IllegalStateException("Expected the title screen after leaving multiplayer: " + Compat.screen());
	}

	private static void assertVanilla() {
		if (Compat.screen() != nativeMultiplayer)
			throw new IllegalStateException("Expected the explicitly selected original multiplayer screen: " + Compat.screen());
	}

	private static void pageKey(int key) {
		if (!(Compat.screen() instanceof PageScreen)) throw new IllegalStateException("Expected an Zr page: " + Compat.screen());
		((PageScreen) Compat.screen()).page().keyPressed(key, 0);
	}

	private static void roundTripZrMenu() {
		pageKey(Keys.MENU);
		if (!(Compat.screen() instanceof PageScreen) || ((PageScreen) Compat.screen()).page() instanceof ServersPage)
			throw new IllegalStateException("Right Shift did not open the Zr menu");
		pageKey(Keys.ESCAPE);
	}

	private static void selectVanilla() {
		com.zrlauncher.client.ui.Page page = ((PageScreen) Compat.screen()).page();
		page.mouseClicked(20, 16, Keys.MOUSE_LEFT);
		page.mouseReleased(20, 16, Keys.MOUSE_LEFT);
	}

	private static void clickNativeButton(String label) {
		for (Object child : Compat.screen().children()) {
			if (child instanceof AbstractWidget && label.equals(((AbstractWidget) child).getMessage().getString())) {
				AbstractWidget button = (AbstractWidget) child;
				if (!button.visible || !button.active) throw new IllegalStateException("Unavailable button: " + label);
				Compat.click(Compat.screen(), button.getX() + button.getWidth() / 2.0, button.getY() + button.getHeight() / 2.0);
				return;
			}
		}
		throw new IllegalStateException("Missing button: " + label);
	}

	private static void assertTitle(boolean otherMods) {
		Screen screen = Compat.screen();
		boolean right = screen instanceof TitleScreen;
		if (!right) throw new IllegalStateException("Unexpected title screen: " + screen);
		AbstractWidget zr = null;
		StringBuilder labels = new StringBuilder();
		for (Object child : screen.children()) {
			if (!(child instanceof AbstractWidget)) continue;
			String label = ((AbstractWidget) child).getMessage().getString();
			labels.append('[').append(label).append(']');
			// The hub button carries a badge ("Zr (2)") while unread chat or new features exist,
			// which is always the case on a fresh profile.
			if (label.matches("Zr( \\(\\d+\\+?\\))?")) zr = (AbstractWidget) child;
		}
		if (zr == null || !zr.active || !zr.visible || Math.abs(zr.getX() + zr.getWidth() / 2.0 - screen.width / 2.0) > 1)
			throw new IllegalStateException("Zr button is not centered and available: " + (zr == null ? "missing" :
					zr.getClass().getName() + " at " + zr.getX() + "," + zr.getY() + " width " + zr.getWidth()) + " on width " + screen.width + " widgets " + labels);
	}

	private static void visit(List<Runnable> steps, String destination, String... widgetTypes) {
		steps.add(() -> {
			assertTitle(true);
			for (Object child : Compat.screen().children()) {
				if (java.util.Arrays.asList(widgetTypes).contains(child.getClass().getName()) && child instanceof AbstractWidget) {
					AbstractWidget button = (AbstractWidget) child;
					if (!button.visible || !button.active) throw new IllegalStateException("Unavailable button: " + child.getClass().getName());
					Compat.click(Compat.screen(), button.getX() + button.getWidth() / 2.0, button.getY() + button.getHeight() / 2.0);
					return;
				}
			}
			throw new IllegalStateException("Missing button: " + java.util.Arrays.toString(widgetTypes));
		});
		steps.add(() -> {
			if (Compat.screen() == null || !Compat.screen().getClass().getName().equals(destination)) {
				throw new IllegalStateException("Button did not open " + destination + ": " + Compat.screen());
			}
			ZrMod.LOG.info("titlecompat: opened {}", destination);
			SelfTest.shot("title-compat-" + destination.substring(destination.lastIndexOf('.') + 1));
		});
		steps.add(() -> Compat.screen().onClose());
	}
}
//#endif
