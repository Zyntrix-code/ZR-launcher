package com.zrlauncher.legacy;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.menu.Menus;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotUtils;

/**
 * Development check, only with {@code -Dzr.selftest=true}: walks through
 * the Zr screens taking a screenshot of each, then quits.
 */
final class LegacySelfTest {
	private static final int STEP_SECONDS = 4;
	private static final String[] TABS = {"mods", "hud.fps", "hud.keystrokes", "crosshair", "packs", "settings"};
	private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "zr-selftest");
		t.setDaemon(true);
		return t;
	});

	private LegacySelfTest() {}

	static void maybeStart() {

		//#if DEV
		if ("nametagfont".equals(System.getProperty("zr.selftest"))) {
			LegacyNametagFontTest.start();
			return;
		}
		//#endif

		if ("nametagproof".equals(System.getProperty("zr.selftest"))) {
			LegacyNametagProof.start();
			return;
		}
		String mode = System.getProperty("zr.selftest");
		if ("panorama".equals(mode)) {
			// A captured panorama behind the title screen (config titlePanorama), the Panorama card, then the usual background.
			later(5, () -> {
				ZrLegacy.LOG.info("panoramatest: chosen {} showing {}", com.zrlauncher.client.feature.TitlePanorama.chosen(),
						com.zrlauncher.client.feature.TitlePanorama.showing());
				shot("panorama-title-a");
			});
			later(7, () -> shot("panorama-title-b"));
			later(8, () -> {
				com.zrlauncher.client.menu.Menus.select("panorama");
				ZrClient.platform().openPage(com.zrlauncher.client.menu.Menus.selected());
			});
			later(10, () -> shot("panorama-card"));
			later(11, () -> {
				// The card's "Export" (only shown when the game came from the launcher): asks the launcher's bridge.
				if (com.zrlauncher.client.feature.TitlePanorama.launcherReachable()) {
					ZrLegacy.LOG.info("panoramatest: asking the launcher to export {}", com.zrlauncher.client.feature.TitlePanorama.chosen());
					com.zrlauncher.client.feature.TitlePanorama.exportInLauncher(com.zrlauncher.client.feature.TitlePanorama.chosen());
				}
				com.zrlauncher.client.feature.TitlePanorama.reset();
				MinecraftClient.getInstance().setScreen(new net.minecraft.client.gui.screen.TitleScreen());
			});
			later(13, () -> {
				ZrLegacy.LOG.info("panoramatest: after reset showing {}", com.zrlauncher.client.feature.TitlePanorama.showing());
				shot("panorama-title-reset");
			});
			later(14, () -> {
				ZrLegacy.LOG.info("panoramatest: done");
				MinecraftClient.getInstance().scheduleStop();
			});
			return;
		}
		if ("cosmetics".equals(mode)) {
			// The Cosmetics screen from the title screen (no world): each tab, then with things worn.
			final String[] tabs = System.getProperty("zr.selftest.tabs", "skins,capes,head,back,legacy").split(",");
			int step = 4;
			for (final String tab : tabs) {
				later(step++, () -> {
					com.zrlauncher.client.menu.Menus.selectCosmetics(tab);
					ZrClient.platform().openPage(com.zrlauncher.client.menu.Menus.selected());
					ZrLegacy.LOG.info("cosmeticstest: tab {}", tab);
				});
				later(step++, () -> shot("cosmetics-" + tab));
			}
			later(step++, () -> {
				String wear = System.getProperty("zr.selftest.wear", "");
				ZrLegacy.LOG.info("cosmeticstest: in world {}, signed in {}, wearing {}", ZrClient.platform().inWorld(), ZrClient.looks().signedIn(), wear);
				if (!wear.isEmpty()) {
					ZrClient.looks().apply(com.zrlauncher.client.looks.LookEdit.cosmetics(java.util.Arrays.asList(wear.split(","))));
				}
				String cape = System.getProperty("zr.selftest.cape");
				if (cape != null) {
					ZrClient.looks().wearCape(cape);
				}
			});
			later(step++, () -> {
				com.zrlauncher.client.looks.Looks.Failure failure = ZrClient.looks().failure();
				ZrLegacy.LOG.info("cosmeticstest: look {} failure {}", ZrClient.looks().myLook() == null ? null : ZrClient.looks().myLook().cosmetics,
						failure == null ? null : failure.message);
				shot("cosmetics-worn");
			});
			later(step, () -> {
				ZrLegacy.LOG.info("cosmeticstest: done");
				MinecraftClient.getInstance().scheduleStop();
			});
			return;
		}
		//#if DEV
		if ("chat-history".equals(System.getProperty("zr.selftest"))) {
			LegacyChatHistoryProof.start();
			return;
		}
		if ("persistent-chat".equals(System.getProperty("zr.selftest"))) {
			LegacyPersistentChatProof.start();
			return;
		}
		if ("stampwidth".equals(mode)) {
			LegacyStampWidthTest.start();
			return;
		}
		if ("freezechat".equals(mode)) {
			LegacyFreezeChatTest.start();
			return;
		}
		if ("chatcopy".equals(mode)) {
			LegacyChatCopyTest.start();
			return;
		}

		//#endif
		if (mode == null) {
			return;
		}
		if (LegacyReplayTest.requested()) {
			LegacyReplayTest.start();
			return;
		}
		if (LegacyKeysTest.requested()) {
			LegacyKeysTest.start();
			return;
		}
		//#if DEV_SCENES
		if ("hostban".equals(mode)) {
			HostBanTest.start();
			return;
		}
		//#if MC < 1.9
		if ("ctmborders".equals(System.getProperty("zr.selftest"))) {
			GlassBordersTest.start();
			return;
		}
		//#endif
		if ("ctmframes".equals(System.getProperty("zr.selftest"))) {
			GlassFramesTest.start();
			return;
		}
		if ("ctmlines".equals(System.getProperty("zr.selftest"))) {
			GlassFramesTest.startLines();
			return;
		}
		//#endif
		if ("ctm".equals(System.getProperty("zr.selftest"))) {
			//#if DEV_SCENES
			GlassCtmTest.start();
			//#endif
			return;
		}
		if ("lightoverlay".equals(System.getProperty("zr.selftest"))) {
			//#if DEV_SCENES
			LightOverlayTest.start();
			//#endif
			return;
		}
		if (LegacyFogTest.requested()) {
			//#if DEV_SCENES
			LegacyFogTest.start();
			//#endif
			return;
		}
		//#if MC >= 1.9
		if (LegacyBoatRotationTest.requested()) {
			LegacyBoatRotationTest.start();
			return;
		}
		//#endif
		if (LegacyWorldTest.requested()) {
			LegacyWorldTest.start();
			return;
		}
		if (LegacyFitTest.requested()) {
			LegacyFitTest.start();
			return;
		}
		//#if DEV
		if (LegacyBadgeTest.requested()) {
			LegacyBadgeTest.start();
			return;
		}
		//#endif
		if (LegacyVisualsTest.requested()) {
			LegacyVisualsTest.start();
			return;
		}
		if (LegacyHotbarScrollCheck.requested()) {
			LegacyHotbarScrollCheck.start();
			return;
		}
		if (LegacyChatHitTest.requested()) {
			LegacyChatHitTest.start();
			return;
		}
		ZrLegacy.LOG.info("selftest: scheduled ({})", mode);
		int step = 3;
		// Loads the player class (its mixins apply now) and looks up a tested player's tiers.
		final java.util.UUID tested = java.util.UUID.fromString("06ec3577-3299-45fa-bbdf-613b1f86c8ab");
		later(step, () -> {
			ZrLegacy.LOG.info("selftest: player class {}", net.minecraft.entity.player.PlayerEntity.class.getName());
			ZrClient.tiers().tag(tested, "ItzRealMe");
		});
		later(step++, () -> shot("title"));
		for (final String tab : TABS) {
			later(step++, () -> {
				Menus.select(tab);
				ZrClient.platform().openPage(Menus.selected());
			});
			later(step++, () -> shot("menu-" + tab));
		}
		// The game's multiplayer list opens Zr's in its place.
		later(step++, () -> MinecraftClient.getInstance().setScreen(
				new net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen(new net.minecraft.client.gui.screen.TitleScreen())));
		later(step++, () -> {
			ZrLegacy.LOG.info("selftest: multiplayer screen is {}", MinecraftClient.getInstance().currentScreen.getClass().getSimpleName());
			shot("servers");
		});
		later(step++, () -> ZrClient.platform().openPage(new com.zrlauncher.client.servers.DisconnectedPage("Connection Lost", "Timed out")));
		later(step++, () -> shot("disconnected"));
		// A scripted controller: the pointer onto the pause menu's "Back to Game", then A.
		final com.zrlauncher.client.controller.Gamepad pad = new com.zrlauncher.client.controller.Gamepad();
		later(step++, () -> MinecraftClient.getInstance().setScreen(new net.minecraft.client.gui.screen.GameMenuScreen()));
		later(step++, () -> {
			net.minecraft.client.gui.screen.Screen screen = MinecraftClient.getInstance().currentScreen;
			double scale = (double) org.lwjgl.opengl.Display.getWidth() / screen.width;
			com.zrlauncher.client.controller.Controller.scripted = pad;
			ZrClient.platform().setCursor(screen.width / 2.0 * scale, (screen.height / 4.0 + 18) * scale);
		});
		// A frame later: a press only counts once the pad is connected.
		later(step++, () -> pad.buttons[com.zrlauncher.client.controller.Gamepad.A] = true);
		later(step++, () -> {
			pad.buttons[com.zrlauncher.client.controller.Gamepad.A] = false;
			net.minecraft.client.gui.screen.Screen screen = MinecraftClient.getInstance().currentScreen;
			ZrLegacy.LOG.info("selftest: after clicking Back to Game {}", screen == null ? "none" : screen.getClass().getSimpleName());
			com.zrlauncher.client.controller.Controller.scripted = null;
		});
		later(step, () -> {
			com.zrlauncher.client.tiers.Tiers.Tag tag = ZrClient.tiers().tag(tested, "ItzRealMe");
			ZrLegacy.LOG.info("selftest: tier tag {}", tag == null ? "none" : tag.formatted());
			ZrLegacy.LOG.info("selftest: done");
			MinecraftClient.getInstance().scheduleStop();
		});
	}

	private static void later(int step, Runnable r) {
		TIMER.schedule(() -> MinecraftClient.getInstance().submit(r), (long) step * STEP_SECONDS, TimeUnit.SECONDS);
	}

	private static void shot(String name) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ScreenshotUtils.saveScreenshot(mc.runDirectory, mc.width, mc.height, mc.getFramebuffer());
		ZrLegacy.LOG.info("selftest: screenshot {}", name);
	}
}
