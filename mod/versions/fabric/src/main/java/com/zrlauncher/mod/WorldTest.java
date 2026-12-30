package com.zrlauncher.mod;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.config.HudSlot;
import com.zrlauncher.client.hud.HudWidget;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
//#if MC >= 1.19.4
import net.minecraft.world.level.LevelSettings;
//#endif
//#if MC >= 1.19.4
import net.minecraft.world.level.WorldDataConfiguration;
//#endif
//#if MC >= 1.19.4
import net.minecraft.world.level.levelgen.WorldOptions;
//#endif
//#if MC >= 1.19.4
import net.minecraft.world.level.levelgen.presets.WorldPresets;
//#endif

/**
 * Development check, only with {@code -Dzr.selftest=world}: creates a
 * creative world, turns every feature on, takes screenshots of each (HUD,
 * zoom, freelook, fullbright at night, clear weather, chat), then quits.
 * Verifies the game features without a keyboard. A few pieces that only
 * exist on 26.3 (the smooth font, cosmetics/emote rendering, the tab-list
 * badge on Hud, and the LAN proxy ping) are skipped on older versions -
 * see the per-step comments.
 */
final class WorldTest {
	private WorldTest() {}

	static boolean requested() {
		return "world".equals(System.getProperty("zr.selftest"));
	}

	private static final int STEP = 4;
	private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "zr-worldtest");
		t.setDaemon(true);
		return t;
	});

	private static java.util.concurrent.ScheduledFuture<?> unpauser;
	private static java.util.concurrent.ScheduledFuture<?> cosmeticPreview;
	private static volatile String previewCosmetic;
	private static java.util.concurrent.ScheduledFuture<?> capePreview;
	private static volatile String previewCape;

	static void start() {
		ZrMod.LOG.info("worldtest: scheduled");
		// The test window may lose focus: close the pause menu that brings,
		// rather than changing the player's "pause on lost focus" option.
		// Until the tour starts: it opens the pause menu itself later.
		unpauser = TIMER.scheduleAtFixedRate(() -> run(() -> {
			if (Compat.screen() instanceof net.minecraft.client.gui.screens.PauseScreen) {
				Compat.setScreen(null);
			}
		}), 1, 1, TimeUnit.SECONDS);
		TIMER.schedule(() -> run(() -> createTestWorld(WorldTest::tour)), 10, TimeUnit.SECONDS);
	}

	/** Earlier runs' worlds (only ours, by name), so test runs don't pile up. */
	private static void deleteOldTestWorlds(Minecraft mc) {
		WorldStats.deleteWorlds(new java.io.File(mc.gameDirectory, "saves"), "Zr Selftest ");
		// Old versions' tests make "New World"s (the Create World screen's default name).
		WorldStats.deleteWorlds(new java.io.File(mc.gameDirectory, "saves"), "New World");
	}

	private static void run(Runnable r) {
		Minecraft.getInstance().execute(r);
	}

	/** Make a fresh creative test world; {@code then} runs (game thread) a few seconds after it's loaded. */
	static void createTestWorld(Runnable then) {
		Minecraft mc = Minecraft.getInstance();
		deleteOldTestWorlds(mc);
		String name = "Zr Selftest " + System.currentTimeMillis();
		//#if MC < 1.19.4
		// Before 1.19.4 worlds were made through the Create World screen: open it and press Create.
		createOld(mc, then);
		//#else
		//#if MC >= 26.1
		LevelSettings settings = new LevelSettings(name, GameType.CREATIVE,
				new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
		//#else
		// Before 26.1 difficulty settings weren't a separate record; before
		// 1.21.11 GameRules also lived directly under world.level, not
		// world.level.gamerules.
		LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
				//#if MC >= 1.21.11
				new net.minecraft.world.level.gamerules.GameRules(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS),
				//#elif MC >= 1.21.2
				new net.minecraft.world.level.GameRules(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS),
				//#else
				new net.minecraft.world.level.GameRules(),
				//#endif
				WorldDataConfiguration.DEFAULT);
		//#endif
		ZrMod.LOG.info("worldtest: creating {}", name);
		//#if MC >= 1.20.4
		mc.createWorldOpenFlows().createFreshLevel(name, settings, WorldOptions.defaultWithRandomSeed(),
				WorldPresets::createNormalWorldDimensions, Compat.screen());
		//#else
		// 1.20.1's createFreshLevel has no trailing parent-screen argument.
		mc.createWorldOpenFlows().createFreshLevel(name, settings, WorldOptions.defaultWithRandomSeed(),
				WorldPresets::createNormalWorldDimensions);
		//#endif
		waitForWorld(0, then);
		//#endif
	}

	//#if MC < 1.19.4
	private static void createOld(Minecraft mc, Runnable then) {
		ZrMod.LOG.info("worldtest: creating a world through the Create World screen");
		//#if MC >= 1.19
		net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, null);
		//#else
		//#if MC >= 1.18
		mc.setScreen(net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.createFresh(null));
		//#else
		//#if MC >= 1.16
		mc.setScreen(net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.create(null));
		//#else
		mc.setScreen(new net.minecraft.client.gui.screens.worldselection.CreateWorldScreen(null));
		//#endif
		//#endif
		//#endif
		TIMER.schedule(() -> run(() -> {
			if (Compat.screen() instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen) {
				((com.zrlauncher.mod.mixin.CreateWorldScreenAccess) Compat.screen()).zr$create();
			}
			waitForWorld(0, () -> {
				// Cheats on, creative: what the tests expect.
				net.minecraft.client.server.IntegratedServer server = mc.getSingleplayerServer();
				if (server != null && mc.player != null) {
					server.execute(() -> server.getPlayerList().op(mc.player.getGameProfile()));
				}
				TIMER.schedule(() -> run(() -> {
					command("gamemode creative");
					then.run();
				}), 2, TimeUnit.SECONDS);
			});
		}), 5, TimeUnit.SECONDS);
	}
	//#endif

	private static void waitForWorld(int attempt, Runnable then) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && mc.player != null && Compat.screen() == null) {
			ZrMod.LOG.info("worldtest: in the world after {}s", attempt);
			TIMER.schedule(() -> run(then), 8, TimeUnit.SECONDS);
		} else if (attempt < 120) {
			TIMER.schedule(() -> waitForWorld(attempt + 1, then), 1, TimeUnit.SECONDS);
		} else {
			ZrMod.LOG.error("worldtest: FAILED world never loaded");
			run(mc::stop);
		}
	}

	private static void tour() {
		if (unpauser != null) {
			unpauser.cancel(false);
		}
		if (Boolean.getBoolean("zr.blurcheck")) {
			blurCheck();
			return;
		}
		String bench = System.getProperty("zr.fpsbench");
		if (bench != null) {
			fpsBench(Integer.parseInt(bench));
			return;
		}
		String emoteShots = System.getProperty("zr.emoteshots");
		if (emoteShots != null) {
			emoteTour(emoteShots.split(","));
			return;
		}
		String cosmeticShots = System.getProperty("zr.cosmeticshots");
		if (cosmeticShots != null) {
			cosmeticTour(cosmeticShots.split(","), false);
			return;
		}
		String cosmeticSides = System.getProperty("zr.cosmeticsides");
		if (cosmeticSides != null) {
			cosmeticTour(cosmeticSides.split(","), true);
			return;
		}
		String capeShots = System.getProperty("zr.capeshots");
		if (capeShots != null) {
			capeTour(capeShots.split(","));
			return;
		}
		ClientConfig c = ZrClient.config();
		for (HudWidget w : ZrClient.hud().widgets()) {
			HudSlot slot = ZrClient.hud().slot(w);
			slot.enabled = true;
		}
		c.crosshair.enabled = true;
		c.crosshair.style = "cross-dot";
		c.crosshair.color = 0xFF7DD3FC;
		c.chatTimestamps = true;
		c.chatStack = true;
		Runnable[] steps = {
				() -> {
					for (int i = 0; i < 3; i++) {
						chat(Minecraft.getInstance().player, com.zrlauncher.mod.Compat.literal("Zr test line"));
					}
					later(() -> shot("world-hud-chat"));
				},
				() -> {
					ZrClient.features().simulate(true, false);
					later(() -> shot("world-zoom"));
				},
				() -> {
					ZrClient.features().simulate(false, true);
					// Freelook only turns once its (simulated) key has registered, on the next tick.
					TIMER.schedule(() -> run(() -> ZrClient.features().turn(600, 0)), 500, TimeUnit.MILLISECONDS);
					//#if MC >= 1.14
					// A named pig and flames beside the player; the shot shows them facing the freelook camera.
					TIMER.schedule(() -> run(() -> {
						//#if MC >= 1.21.5
						command("summon pig ~1.5 ~ ~1.5 {NoAI:1b,CustomName:\"Freelook\",CustomNameVisible:1b}");
						//#else
						command("summon pig ~1.5 ~ ~1.5 {NoAI:1b,CustomName:'\"Freelook\"',CustomNameVisible:1b}");
						//#endif
					}), 800, TimeUnit.MILLISECONDS);
					for (int i = 0; i < 3; i++) {
						TIMER.schedule(() -> run(() -> command("particle flame ~1.5 ~1.5 ~1.5 0.4 0.4 0.4 0 40")), STEP * 1000 - 1200 + i * 300, TimeUnit.MILLISECONDS);
					}
					TIMER.schedule(() -> run(WorldTest::checkBillboards), STEP * 1000 - 300, TimeUnit.MILLISECONDS);
					//#endif
					later(() -> shot("world-freelook"));
				},
				() -> {
					ZrClient.features().simulate(false, false);
					command("time set midnight");
					c.fullbright = false;
					later(() -> shot("world-night"));
				},
				() -> {
					c.fullbright = true;
					later(() -> shot("world-night-fullbright"));
				},
				() -> {
					c.fullbright = false;
					command("time set noon");
					command("weather rain");
					c.clearWeather = false;
					later(() -> shot("world-rain"));
				},
				() -> {
					c.clearWeather = true;
					later(() -> shot("world-rain-cleared"));
				},
				() -> {
					// The smooth font: a pack from 26.1 (ZrPacks), put in by code before (SmoothFont).
					//#if MC >= 26.1
					c.fancy = true;
					ZrPacks.setSmoothFont(true);
					TIMER.schedule(() -> run(() -> {
						Compat.setScreen(null);
						shot("world-fancy");
					}), STEP + 2, TimeUnit.SECONDS);
					//#else
					c.fancy = true;
					SmoothFont.changed();
					TIMER.schedule(() -> run(() -> {
						Compat.setScreen(null);
						shot("world-fancy");
					}), STEP + 2, TimeUnit.SECONDS);
					//#endif
				},
				() -> {
					c.clearWeather = false;
					command("weather clear");
					// Start from a few widgets so the shelf has cells.
					for (HudWidget w : ZrClient.hud().widgets()) {
						ZrClient.hud().slot(w).enabled = w.id.equals("fps") || w.id.equals("cps") || w.id.equals("keystrokes");
						ZrClient.hud().slot(w).placed = false;
					}
					ZrClient.platform().openPage(new com.zrlauncher.client.menu.HudEditor());
					TIMER.schedule(() -> run(() -> shot("editor")), STEP, TimeUnit.SECONDS);
				},
				() -> {
					// Pull the first cell out and hold it over the world.
					Minecraft mc = Minecraft.getInstance();
					int w = mc.getWindow().getGuiScaledWidth();
					int h = mc.getWindow().getGuiScaledHeight();
					int ww = Math.min(360, w - 40);
					int wh = Math.min(210, h - 50);
					double cx = (w - ww) / 2.0 + 20;
					double cy = (h - wh) / 2.0 + 40;
					Compat.click(Compat.screen(), cx, cy); // a click adds the cell to its column
					com.zrlauncher.client.ui.Page page = ((PageScreen) Compat.screen()).page();
					page.mouseClicked(cx + 50, cy, 0);
					double[] cursor = ZrClient.platform().cursor();
					ZrClient.platform().setCursor((w - 90) * cursor[2] / w, (h - 60) * cursor[3] / h);
					TIMER.schedule(() -> run(() -> shot("editor-dragging")), 1, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> {
						page.mouseReleased(w - 90, h - 60, 0);
					}), 2, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> shot("editor-dropped")), 3, TimeUnit.SECONDS);
				},
				() -> {
					// Cosmetics rendering is 26.3-only (see the report); the catalog
					// and wear-state calls themselves are version-independent.
					ZrClient.looks().cosmetics().items();
					ZrClient.looks().cosmetics().emotes();
					TIMER.schedule(() -> run(() -> ZrClient.looks().wearCosmetics(java.util.Arrays.asList("crown", "glasses_3d"))),
							2, TimeUnit.SECONDS);
				},
				() -> {
					Compat.setScreen(null);
					Minecraft mc = Minecraft.getInstance();
					Compat.setYRot(mc.player, 0);
					Compat.setXRot(mc.player, 10);
					Compat.setCamera(2);
					TIMER.schedule(() -> run(() -> shot("cosmetics-front")), 2, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> Compat.setCamera(1)), 3,
							TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> shot("cosmetics-back")), 4, TimeUnit.SECONDS);
				},
				() -> {
					Minecraft mc = Minecraft.getInstance();
					Compat.setCamera(2);
					com.zrlauncher.client.looks.Cosmetics.Emote wave = ZrClient.looks().cosmetics().emote("wave");
					ZrMod.LOG.info("worldtest: cosmetics {} emotes {}, wave {}", ZrClient.looks().cosmetics().items().size(),
							ZrClient.looks().cosmetics().emotes().size(), wave != null);
					if (wave != null) {
						ZrClient.looks().playEmote(wave);
						TIMER.schedule(() -> run(() -> shot("emote-wave")), 400, TimeUnit.MILLISECONDS);
					}
					TIMER.schedule(() -> run(() -> Compat.setCamera(0)), 3,
							TimeUnit.SECONDS);
				},
				() -> {
					ZrClient.platform().openPage(new com.zrlauncher.client.menu.EmoteWheel());
					TIMER.schedule(() -> run(() -> shot("emote-wheel")), 1, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> Compat.setScreen(null)), 2, TimeUnit.SECONDS);
				},
				() -> {
					// The tab list badge: our own entry, once we've checked in.
					Compat.setScreen(null);
					Minecraft mc = Minecraft.getInstance();
					net.minecraft.client.multiplayer.PlayerInfo me = mc.getConnection().getPlayerInfo(mc.player.getUUID());
					//#if MC >= 26.2
					String shown = mc.gui.hud.getTabList().getNameForDisplay(me).getString();
					chat(mc.player, mc.gui.hud.getTabList().getNameForDisplay(me));
					//#else
					String shown = mc.gui.getTabList().getNameForDisplay(me).getString();
					chat(mc.player, mc.gui.getTabList().getNameForDisplay(me));
					//#endif
					ZrMod.LOG.info("worldtest: tab name '{}' has badge: {}", shown, shown.startsWith(""));
					TIMER.schedule(() -> run(() -> shot("tab-badge")), 1, TimeUnit.SECONDS);
				},
				() -> {
					// Through the proxy (only exercised when one is actually configured,
					// which the self-test doesn't do): open this world to LAN and ping it
					// by a public name that points at 127.0.0.1, plus one that can't exist.
					if (com.zrlauncher.client.net.ProxyRoutes.current() == null) {
						ZrMod.LOG.info("worldtest: no proxy, skipping the proxy ping");
						return;
					}
					//#if MC >= 26.3
					Minecraft mc = Minecraft.getInstance();
					int port = 25599;
					boolean open = mc.getSingleplayerServer().publishServer(net.minecraft.server.MinecraftServer.MultiplayerScope.LAN, port);
					ZrMod.LOG.info("worldtest: LAN world open: {}", open);
					net.minecraft.client.multiplayer.ServerStatusPinger pinger = new net.minecraft.client.multiplayer.ServerStatusPinger();
					for (String address : new String[] {"localtest.me:" + port, "zr-proxy-test.invalid:" + port}) {
						net.minecraft.client.multiplayer.ServerData data = new net.minecraft.client.multiplayer.ServerData(address, address,
								net.minecraft.client.multiplayer.ServerData.Type.OTHER);
						try {
							pinger.pingServer(data, () -> {}, () -> ZrMod.LOG.info("worldtest: ping {} failed: {}", address,
									data.motd == null ? "?" : data.motd.getString()),
									net.minecraft.server.network.EventLoopGroupHolder.remote(false));
						} catch (Exception e) {
							ZrMod.LOG.info("worldtest: ping {} threw {}", address, e.toString());
						}
						for (int i = 1; i <= 60; i++) {
							TIMER.schedule(() -> run(pinger::tick), i * 100L, TimeUnit.MILLISECONDS);
						}
						TIMER.schedule(() -> run(() -> ZrMod.LOG.info("worldtest: ping {} -> motd '{}', ping {} ms, status '{}'", address,
								data.motd == null ? null : data.motd.getString(), data.ping,
								data.status == null ? null : data.status.getString())), 6500, TimeUnit.MILLISECONDS);
					}
					//#else
					// Before 26.3 publishServer/pingServer take a different shape;
					// the proxy mixins themselves (ConnectionProxyMixin etc.) are
					// already version-independent, this step just isn't ported.
					ZrMod.LOG.info("worldtest: proxy ping step not ported before 26.3");
					//#endif
				},
				() -> {
					// Streamer mode: your name in chat shows as the alias.
					Minecraft mc = Minecraft.getInstance();
					ZrMod.LOG.info("worldtest: tps {} players {}", com.zrlauncher.client.hud.Tps.get(),
							ZrClient.platform().playerCount());
					ZrClient.config().streamerMode = true;
					String me = mc.getUser().getName();
					ZrMod.LOG.info("worldtest: streamer mask '{}' -> '{}'", "hi " + me,
							com.zrlauncher.client.feature.Streamer.mask("hi " + me));
					//#if MC >= 26.2
					mc.gui.chatListener().handleSystemMessage(com.zrlauncher.mod.Compat.literal("<" + me + "> can you see my name?"), false);
					//#elif MC >= 26.1
					mc.gui.getChat().addClientSystemMessage(com.zrlauncher.mod.Compat.literal("<" + me + "> can you see my name?"));
					//#else
					mc.gui.getChat().addMessage(com.zrlauncher.mod.Compat.literal("<" + me + "> can you see my name?"));
					//#endif
					later(() -> shot("streamer"));
				},
				() -> {
					// Crosshair from a picture, and colored by what you aim at.
					Minecraft mc = Minecraft.getInstance();
					ZrClient.config().streamerMode = false;
					try {
						java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(15, 15, java.awt.image.BufferedImage.TYPE_INT_ARGB);
						for (int y = 0; y < 15; y++) {
							for (int x = 0; x < 15; x++) {
								int d = (x - 7) * (x - 7) + (y - 7) * (y - 7);
								if (d >= 25 && d <= 49) {
									img.setRGB(x, y, 0xFFFF40C0);
								}
							}
						}
						javax.imageio.ImageIO.write(img, "png", new java.io.File(ZrClient.platform().configDir(),
								com.zrlauncher.client.config.CrosshairConfig.IMAGE_FILE));
					} catch (java.io.IOException e) {
						ZrMod.LOG.error("worldtest: FAILED to write crosshair picture", e);
					}
					ZrClient.config().crosshair.enabled = true;
					ZrClient.config().crosshair.style = "image";
					TIMER.schedule(() -> run(() -> shot("crosshair-image")), STEP, TimeUnit.SECONDS);
				},
				() -> {
					Minecraft mc = Minecraft.getInstance();
					ZrClient.config().crosshair.style = "cross";
					ZrClient.config().crosshair.targetColors = true;
					// Up in the open air, a pig floating right in front of you.
					command("tp @s ~ 250 ~ 0 0");
					command("setblock ~ 249 ~ glass");
					command("summon pig ~ 251.0 ~3 {NoAI:1b,NoGravity:1b}");
					TIMER.schedule(() -> run(() -> {
						ZrMod.LOG.info("worldtest: aiming at kind {}", ZrClient.platform().aimKind());
						shot("crosshair-target");
						// Hit color: hurt the pig, it flashes aqua instead of red.
						ZrClient.config().hitColor = 0x7DD3FC;
						//#if MC >= 1.19.4
						command("damage @e[type=pig,limit=1,sort=nearest] 1");
						//#else
						// No /damage before 1.19.4: a hit of Instant Damage (it heals the undead, not pigs).
						command("effect give @e[type=pig,limit=1,sort=nearest] instant_damage 1 0");
						//#endif
						TIMER.schedule(() -> run(() -> shot("hit-color")), 250, TimeUnit.MILLISECONDS);
					}), STEP, TimeUnit.SECONDS);
				},
				() -> {
					ZrClient.config().crosshair.targetColors = false;
					com.zrlauncher.client.menu.Menus.select("friends");
					ZrClient.platform().openPage(com.zrlauncher.client.menu.Menus.selected());
					TIMER.schedule(() -> run(() -> shot("menu-friends")), 2, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> {
						com.zrlauncher.client.config.QuickMessage m = new com.zrlauncher.client.config.QuickMessage();
						m.key = "key.keyboard.h";
						m.text = "gg {server}";
						ZrClient.config().quickMessages.add(m);
						com.zrlauncher.client.menu.Menus.select("messages");
						Compat.setScreen(null);
						ZrClient.platform().openPage(com.zrlauncher.client.menu.Menus.selected());
					}), 3, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> shot("menu-messages")), 5, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> Compat.setScreen(null)), 6, TimeUnit.SECONDS);
				},
				() -> {
					// A quick message with placeholders, and one as a command.
					ZrClient.platform().sendChat(com.zrlauncher.client.feature.QuickMessages.fill(
							"I'm at {x} {y} {z} facing {facing}", ZrClient.platform()));
					ZrClient.platform().sendChat("/time set noon");
					TIMER.schedule(() -> run(() -> {
						ZrMod.LOG.info("worldtest: light {} arrows {} food {} pack {}",
								java.util.Arrays.toString(ZrClient.platform().light()), ZrClient.platform().countItems("arrow"),
								java.util.Arrays.toString(ZrClient.platform().food()), ZrClient.platform().resourcePack());
						shot("quick-message");
					}), 2, TimeUnit.SECONDS);
				},
				() -> {
					// Dying shows where; the Last death widget keeps it.
					command("kill @s");
					TIMER.schedule(() -> run(() -> {
						ZrMod.LOG.info("worldtest: last death {}", ZrClient.lastDeath());
						shot("death");
						Minecraft.getInstance().player.respawn();
						Compat.setScreen(null);
					}), 2, TimeUnit.SECONDS);
				},
				() -> {
					// Typed chat fills in placeholders; night on screen; a thick white outline; scoreboard without numbers.
					Minecraft mc = Minecraft.getInstance();
					Compat.sendChat("typed {x} {y} {z}");
					command("scoreboard objectives add zr dummy Zr");
					command("scoreboard objectives setdisplay sidebar zr");
					command("scoreboard players set Steve zr 42");
					command("setblock ~ ~-1 ~ stone");
					ZrClient.config().timeLock = 18000;
					ZrClient.config().outlineColor = 0xFFFFFFFF;
					ZrClient.config().outlineWidth = 3f;
					ZrClient.config().scoreboardNumbers = false;
					ZrClient.config().scoreboardBackground = false;
					Compat.setXRot(mc.player, 90);
					ZrClient.stopwatch().tick(true);
					ZrClient.stopwatch().tick(false);
					TIMER.schedule(() -> run(() -> {
						ZrMod.LOG.info("worldtest: stopwatch {}", com.zrlauncher.client.feature.Stopwatch.format(ZrClient.stopwatch().millis()));
						shot("batch2");
					}), 3, TimeUnit.SECONDS);
				},
				() -> {
					// Waypoints: one here, then walk away; the Compass shows it with its distance.
					Minecraft mc = Minecraft.getInstance();
					ZrClient.config().timeLock = -1;
					Compat.setXRot(mc.player, 0);
					ZrClient.waypoints().add(ZrClient.platform(), "Home");
					for (com.zrlauncher.client.hud.HudWidget w : ZrClient.hud().widgets()) {
						if (w.id.equals("compass") || w.id.equals("minimap")) {
							ZrClient.hud().slot(w).enabled = true;
						}
					}
					command("tp @s ~40 ~ ~60 180 0");
					command("setblock ~40 ~-1 ~60 glass");
					TIMER.schedule(() -> run(() -> {
						ZrMod.LOG.info("worldtest: waypoints here {} in {} of {}", ZrClient.waypoints().here(ZrClient.platform()).size(),
								ZrClient.platform().dimension(), ZrClient.platform().worldKey());
						shot("waypoints-hud");
						com.zrlauncher.client.menu.Menus.select("waypoints");
						ZrClient.platform().openPage(com.zrlauncher.client.menu.Menus.selected());
					}), 2, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> shot("menu-waypoints")), 4, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> Compat.setScreen(null)), 5, TimeUnit.SECONDS);
				},
				() -> {
					ZrClient.config().timeLock = -1;
					// Right Shift: the HUD screen, then Mods.
					ZrClient.platform().openPage(com.zrlauncher.client.menu.Menus.home());
					TIMER.schedule(() -> run(() -> shot("menu-home")), 2, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> {
						com.zrlauncher.client.menu.Menus.select("mods");
						Compat.setScreen(null);
						ZrClient.platform().openPage(com.zrlauncher.client.menu.Menus.selected());
					}), 3, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> shot("menu-mods")), 5, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> Compat.setScreen(null)), 6, TimeUnit.SECONDS);
				},
				() -> {
					// Mentions: a friend's line with your name is marked; your own isn't. A nearly broken sword warns.
					Minecraft mc = Minecraft.getInstance();
					String me = mc.getUser().getName();
					ZrMod.LOG.info("worldtest: mentions friend {} own {} word {}",
							com.zrlauncher.client.feature.Mentions.mentions("<Steve> gg " + me + "!", me),
							com.zrlauncher.client.feature.Mentions.mentions("<" + me + "> hi all", me),
							com.zrlauncher.client.feature.Mentions.mentions("<Steve> " + me + "ish", me));
					//#if MC >= 26.2
					mc.gui.chatListener().handleSystemMessage(com.zrlauncher.mod.Compat.literal("<Steve> gg " + me + ", rematch?"), false);
					mc.gui.chatListener().handleSystemMessage(com.zrlauncher.mod.Compat.literal("<" + me + "> sure"), false);
					//#endif
					command("give @s iron_sword[damage=246]");
					TIMER.schedule(() -> run(() -> shot("mention-durability")), 3, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> {
						com.zrlauncher.client.menu.Menus.select("outline");
						ZrClient.platform().openPage(com.zrlauncher.client.menu.Menus.selected());
					}), 4, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> shot("menu-outline")), 6, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> Compat.setScreen(null)), 7, TimeUnit.SECONDS);
				},
				() -> {
					// The pack browser: search Modrinth, install one, it's on without a restart.
					com.zrlauncher.client.menu.Menus.selectPacks(true, "low fire");
					ZrClient.platform().openPage(com.zrlauncher.client.menu.Menus.selected());
					TIMER.schedule(() -> run(() -> {
						java.util.List<com.zrlauncher.client.packs.PackBrowser.Pack> found = ZrClient.packs().results();
						ZrMod.LOG.info("worldtest: packs found {} first {}", found.size(), found.isEmpty() ? "-" : found.get(0).title);
						shot("menu-packs");
						if (!found.isEmpty()) {
							ZrClient.packs().install(found.get(0));
						}
					}), 4, TimeUnit.SECONDS);
				},
				() -> {
					TIMER.schedule(() -> run(() -> {
						ZrMod.LOG.info("worldtest: pack status '{}' packs {}", ZrClient.packs().status(),
								WorldStats.packs(new java.io.File(Minecraft.getInstance().gameDirectory, "resourcepacks")).size());
						shot("pack-installed");
						Compat.setScreen(null);
					}), 6, TimeUnit.SECONDS);
				},
				() -> {
					// One click on Save and Quit only asks; the world stays.
					//#if MC >= 1.14
					Compat.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
					//#else
					Compat.setScreen(new net.minecraft.client.gui.screens.PauseScreen());
					//#endif
					TIMER.schedule(() -> run(() -> {
						for (Object child : Compat.widgets(Compat.screen())) {
							if (!(child instanceof net.minecraft.client.gui.components.Button)) {
								continue;
							}
							net.minecraft.client.gui.components.Button b = (net.minecraft.client.gui.components.Button) child;
							if ("menu.returnToMenu".equals(Compat.labelKey(b, java.util.Collections.singleton("menu.returnToMenu")))) {
								Compat.click(Compat.screen(), Compat.widgetX(b) + Compat.widgetWidth(b) / 2.0, Compat.widgetY(b) + Compat.widgetHeight(b) / 2.0);
								ZrMod.LOG.info("worldtest: after one quit click, still in world: {}, label: {}",
										Minecraft.getInstance().level != null, Compat.labelText(b));
							}
						}
					}), 1, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> shot("pause-confirm")), 2, TimeUnit.SECONDS);
				},
				() -> {
					ZrMod.LOG.info("worldtest: done");
					Minecraft.getInstance().stop();
				}};
		for (int i = 0; i < steps.length; i++) {
			Runnable step = steps[i];
			TIMER.schedule(() -> run(step), (long) i * STEP * 2, TimeUnit.SECONDS);
		}
	}

	/**
	 * -Dzr.blurcheck: the same still view shot with motion blur off, then on (a still picture
	 * blurred with itself must look the same: darker means frames are blended with black).
	 */
	private static void blurCheck() {
		Compat.setScreen(null);
		Minecraft mc = Minecraft.getInstance();
		Compat.setYRot(mc.player, 45);
		Compat.setXRot(mc.player, 20);
		ClientConfig c = ZrClient.config();
		c.motionBlur = false;
		TIMER.schedule(() -> run(() -> shot("blur-off")), 3, TimeUnit.SECONDS);
		TIMER.schedule(() -> run(() -> {
			c.motionBlur = true;
			c.motionBlurAmount = 100;
		}), 4, TimeUnit.SECONDS);
		TIMER.schedule(() -> run(() -> shot("blur-on")), 7, TimeUnit.SECONDS);
		TIMER.schedule(() -> run(() -> {
			ZrMod.LOG.info("worldtest: done");
			Minecraft.getInstance().stop();
		}), 9, TimeUnit.SECONDS);
	}

	/** Blocks travelled per hop in the FPS benchmark's moving half (new chunks to load). */
	private static final int BENCH_HOP = 200;
	private static final int BENCH_HOP_SECONDS = 5;

	/**
	 * -Dzr.fpsbench=SECONDS: the game's FPS logged each second, standing still for the first half
	 * and hopping to new ground every few seconds for the second (chunk loading makes the most
	 * garbage), then the game quits.
	 */
	private static void fpsBench(int seconds) {
		Compat.setScreen(null);
		Minecraft mc = Minecraft.getInstance();
		Compat.setXRot(mc.player, 10);
		for (int i = 1; i <= seconds; i++) {
			int second = i;
			TIMER.schedule(() -> run(() -> {
				ZrMod.LOG.info("worldtest: bench second {} fps {}", second, ZrClient.platform().fps());
				if (second > seconds / 2 && second % BENCH_HOP_SECONDS == 0) {
					command("tp @s ~" + BENCH_HOP + " ~ ~");
				}
			}), 5 + i, TimeUnit.SECONDS);
		}
		TIMER.schedule(() -> run(() -> {
			ZrMod.LOG.info("worldtest: done");
			Minecraft.getInstance().stop();
		}), seconds + 7, TimeUnit.SECONDS);
	}

	/** Moments of each emote shot, as parts of its length. */
	private static final float[] EMOTE_MOMENTS = {0.25f, 0.5f, 0.75f};

	/**
	 * -Dzr.emoteshots=id,id: each emote held still at a quarter, half and three quarters of it,
 * shot from the front and the back with stable filenames, then the game quits.
	 */
	private static void emoteTour(String[] ids) {
		emoteTour(ids, 0);
	}

	/** Shoot once every emote's animation is here (asked for again each try: the list can arrive late). */
	private static void emoteTour(String[] ids, int attempt) {
		boolean ready = true;
		for (String id : ids) {
			com.zrlauncher.client.looks.Cosmetics.Emote e = ZrClient.looks().cosmetics().emote(id.trim());
			ready &= e != null && ZrClient.looks().cosmetics().animation(e) != null;
		}
		if (!ready && attempt < 60) {
			TIMER.schedule(() -> run(() -> emoteTour(ids, attempt + 1)), 500, TimeUnit.MILLISECONDS);
			return;
		}
		Compat.setScreen(null);
		Minecraft mc = Minecraft.getInstance();
		Compat.setYRot(mc.player, 0);
		Compat.setXRot(mc.player, 10);
		// Starting the first emote makes Features switch to third-person back on
		// its next tick. Let that happen before choosing the first shot's camera.
		if (ids.length > 0) {
			com.zrlauncher.client.looks.Cosmetics.Emote first = ZrClient.looks().cosmetics().emote(ids[0].trim());
			if (first != null) ZrClient.looks().cosmetics().holdLocal(ZrClient.platform().worldPlayerId(), first, 0);
		}
		long at = 2500;
		for (String raw : ids) {
			String id = raw.trim();
			for (float moment : EMOTE_MOMENTS) {
				for (int camera : new int[] {2, 1}) {
					String name = "emote-" + id + "-" + Math.round(moment * 100) + (camera == 2 ? "-front" : "-back");
					TIMER.schedule(() -> run(() -> {
						com.zrlauncher.client.looks.Cosmetics.Emote e = ZrClient.looks().cosmetics().emote(id);
						com.zrlauncher.client.looks.Animation a = e == null ? null : ZrClient.looks().cosmetics().animation(e);
						if (a == null) {
							ZrMod.LOG.error("worldtest: FAILED emote {} not loaded", id);
							return;
						}
						Compat.setCamera(camera);
						ZrClient.looks().cosmetics().holdLocal(ZrClient.platform().worldPlayerId(), e, a.length * moment);
					}), at, TimeUnit.MILLISECONDS);
					TIMER.schedule(() -> run(() -> cosmeticShot(name)), at + 700, TimeUnit.MILLISECONDS);
					at += 1200;
				}
			}
		}
		TIMER.schedule(() -> run(() -> {
			ZrMod.LOG.info("worldtest: done");
			Minecraft.getInstance().stop();
		}), at + 1000, TimeUnit.MILLISECONDS);
	}

	/**
	 * -Dzr.cosmeticshots=id,id: load each item in the actual player renderer, then shoot
	 * front, back, and a second back frame to reveal placement and idle motion. Use an isolated
	 * game directory: createTestWorld clears old self-test worlds in that directory.
	 */
	private static void cosmeticTour(String[] rawIds, boolean sideViews) {
		java.util.List<String> ids = new java.util.ArrayList<String>();
		for (String raw : rawIds) {
			String id = raw.trim();
			if (!id.isEmpty()) {
				ids.add(id);
			}
		}
		if (ids.isEmpty()) {
			ZrMod.LOG.error("worldtest: FAILED no cosmetic ids supplied");
			Minecraft.getInstance().stop();
			return;
		}
		Compat.setScreen(null);
		Minecraft mc = Minecraft.getInstance();
		Compat.setYRot(mc.player, 0);
		Compat.setXRot(mc.player, 10);
		if (sideViews) ZrClient.features().simulate(false, true);
		mc.options.pauseOnLostFocus = false;
		//#if MC >= 26.2
		if (!mc.gui.hud.isHidden()) {
			mc.gui.hud.toggle();
		}
		//#else
		mc.options.hideGui = true;
		//#endif
		// A clean sky platform keeps grass, trees and terrain from hiding small accessories.
		command("fill ~-8 219 ~-8 ~8 219 ~8 minecraft:light_gray_concrete");
		command("fill ~-8 220 ~-8 ~8 230 ~8 minecraft:air");
		command("tp @s ~ 220 ~");
		command("time set noon");
		command("weather clear");
		ZrMod.LOG.info("worldtest: checking {} cosmetics", ids.size());
		cosmeticPreview = TIMER.scheduleAtFixedRate(() -> {
			String id = previewCosmetic;
			if (id != null) {
				ZrClient.looks().tryOn(java.util.Collections.singletonList(id));
			}
		}, 0, 100, TimeUnit.MILLISECONDS);
		TIMER.schedule(() -> run(() -> cosmeticStep(ids, 0, 0, sideViews)), 2, TimeUnit.SECONDS);
	}

	/** Keep the selected item visible while its files load and between the screenshots. */
	private static void cosmeticStep(java.util.List<String> ids, int index, int attempt, boolean sideViews) {
		if (index >= ids.size()) {
			if (sideViews) ZrClient.features().simulate(false, false);
			previewCosmetic = null;
			cosmeticPreview.cancel(false);
			ZrClient.looks().tryOn(java.util.Collections.<String>emptyList());
			ZrMod.LOG.info("worldtest: cosmetic check done");
			TIMER.schedule(() -> run(() -> Minecraft.getInstance().stop()), 1, TimeUnit.SECONDS);
			return;
		}
		String id = ids.get(index);
		previewCosmetic = id;
		ZrClient.looks().tryOn(java.util.Collections.singletonList(id));
		com.zrlauncher.client.looks.Cosmetics.Item item = ZrClient.looks().cosmetics().drawable(id);
		if (item == null) {
			if (attempt >= 100) {
				ZrMod.LOG.error("worldtest: FAILED cosmetic {} did not load", id);
				cosmeticStep(ids, index + 1, 0, sideViews);
			} else {
				TIMER.schedule(() -> run(() -> cosmeticStep(ids, index, attempt + 1, sideViews)), 500, TimeUnit.MILLISECONDS);
			}
			return;
		}
		ZrMod.LOG.info("worldtest: cosmetic {} loaded in slot {} (mesh parsed {}, mesh baked {})",
				id, item.slot, item.meshModel != null,
				com.zrlauncher.mod.cosmetic.MeshModels.get(id) != null);
		if (sideViews) {
			Compat.setCamera(1);
			if (!ZrClient.features().turn(600, 0)) ZrMod.LOG.error("worldtest: FAILED freelook for cosmetic side review");
			TIMER.schedule(() -> run(() -> {
				cosmeticShot("cosmetic-" + id + "-side-right");
				ZrClient.features().turn(-1200, 0);
			}), 700, TimeUnit.MILLISECONDS);
			TIMER.schedule(() -> run(() -> {
				cosmeticShot("cosmetic-" + id + "-side-left");
				ZrClient.features().turn(600, 0);
			}), 1500, TimeUnit.MILLISECONDS);
			TIMER.schedule(() -> run(() -> cosmeticStep(ids, index + 1, 0, true)), 2300, TimeUnit.MILLISECONDS);
			return;
		}
		Compat.setCamera(2);
		TIMER.schedule(() -> run(() -> {
			ZrClient.looks().tryOn(java.util.Collections.singletonList(id));
			cosmeticShot("cosmetic-" + id + "-front");
			Compat.setCamera(1);
		}), 700, TimeUnit.MILLISECONDS);
		TIMER.schedule(() -> run(() -> {
			ZrClient.looks().tryOn(java.util.Collections.singletonList(id));
			cosmeticShot("cosmetic-" + id + "-back");
		}), 1500, TimeUnit.MILLISECONDS);
		TIMER.schedule(() -> run(() -> {
			ZrClient.looks().tryOn(java.util.Collections.singletonList(id));
			cosmeticShot("cosmetic-" + id + "-motion");
			cosmeticStep(ids, index + 1, 0, false);
		}), 2300, TimeUnit.MILLISECONDS);
	}

	/** Save outside Minecraft's screenshots folder so Zr's screenshot notice stays out of later frames. */
	private static void cosmeticShot(String name) {
		//#if MC >= 26.2
		Minecraft mc = Minecraft.getInstance();
		java.io.File dir = new java.io.File(mc.gameDirectory, "cosmetic-qa");
		dir.mkdirs();
		Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
			try {
				image.writeToFile(new java.io.File(dir, name + ".png"));
				ZrMod.LOG.info("worldtest: screenshot {}", name);
			} catch (Exception e) {
				ZrMod.LOG.error("worldtest: FAILED screenshot {}", name, e);
			} finally {
				image.close();
			}
		});
		//#else
		shot(name);
		//#endif
	}

	/** Check live cape and elytra rendering using catalog textures in an isolated test world. */
	private static void capeTour(String[] rawIds) {
		java.util.List<String> ids = new java.util.ArrayList<String>();
		for (String raw : rawIds) {
			String id = raw.trim();
			if (!id.isEmpty()) {
				ids.add(id);
			}
		}
		if (ids.isEmpty()) {
			ZrMod.LOG.error("worldtest: FAILED no cape ids supplied");
			Minecraft.getInstance().stop();
			return;
		}
		Compat.setScreen(null);
		Minecraft mc = Minecraft.getInstance();
		// Close-up shots show the wings, not a name tag.
		ZrClient.config().ownNametag = false;
		Compat.setYRot(mc.player, 0);
		Compat.setXRot(mc.player, 10);
		mc.options.pauseOnLostFocus = false;
		//#if MC >= 26.2
		if (!mc.gui.hud.isHidden()) {
			mc.gui.hud.toggle();
		}
		//#else
		mc.options.hideGui = true;
		//#endif
		command("fill ~-8 219 ~-8 ~8 219 ~8 minecraft:light_gray_concrete");
		command("tp @s ~ 220 ~");
		command("time set noon");
		command("weather clear");
		command("item replace entity @s armor.chest with minecraft:elytra");
		if (Boolean.getBoolean("zr.capeflight")) {
			command("gamemode survival");
			command("effect give @s minecraft:resistance 9999 255 true");
		}
		ZrClient.looks().open();
		ZrMod.LOG.info("worldtest: checking {} capes on elytra", ids.size());
		capePreview = TIMER.scheduleAtFixedRate(() -> {
			String id = previewCape;
			if (id != null) {
				showCapePreview(id);
			}
		}, 0, 100, TimeUnit.MILLISECONDS);
		TIMER.schedule(() -> run(() -> capeStep(ids, 0, 0)), 2, TimeUnit.SECONDS);
	}

	private static void showCapePreview(String id) {
		boolean still = id.endsWith("~still");
		ZrClient.looks().tryCape(still ? id.substring(0, id.length() - 6) : id, still);
	}

	private static void capeStep(java.util.List<String> ids, int index, int attempt) {
		if (index >= ids.size()) {
			previewCape = null;
			capePreview.cancel(false);
			ZrClient.looks().tryCape(null);
			ZrMod.LOG.info("worldtest: cape check done");
			TIMER.schedule(() -> run(() -> Minecraft.getInstance().stop()), 1, TimeUnit.SECONDS);
			return;
		}
		String listed = ids.get(index);
		// "<id>@enchanted" wears an enchanted elytra (the glint pass), and the shots say so.
		boolean enchanted = listed.endsWith("@enchanted");
		String id = enchanted ? listed.substring(0, listed.length() - "@enchanted".length()) : listed;
		String tag = id + (enchanted ? "-enchanted" : "");
		//#if MC >= 1.21.5
		command("item replace entity @s armor.chest with minecraft:" + System.getProperty("zr.capeitem", "elytra") + (enchanted ? "[minecraft:enchantments={\"minecraft:unbreaking\":1}]" : ""));
		//#elif MC >= 1.20.5
		command("item replace entity @s armor.chest with minecraft:elytra" + (enchanted ? "[minecraft:enchantment_glint_override=true]" : ""));
		//#else
		command("item replace entity @s armor.chest with minecraft:elytra" + (enchanted ? "{Enchantments:[{id:\"minecraft:unbreaking\",lvl:1}]}" : ""));
		//#endif
		boolean still = id.endsWith("~still");
		String presetId = still ? id.substring(0, id.length() - 6) : id;
		previewCape = id;
		showCapePreview(id);
		com.zrlauncher.client.looks.Preset preset = ZrClient.looks().preset(presetId);
		String hash = preset == null ? null : still ? preset.still : preset.texture;
		if (!"none".equals(id) && (hash == null || !ZrClient.looks().texture(hash))) {
			if (attempt >= 100) {
				ZrMod.LOG.error("worldtest: FAILED cape {} did not load", id);
				capeStep(ids, index + 1, 0);
			} else {
				TIMER.schedule(() -> run(() -> capeStep(ids, index, attempt + 1)), 500, TimeUnit.MILLISECONDS);
			}
			return;
		}
		ZrMod.LOG.info("worldtest: cape {} ready with {} frames", id, still || preset == null ? 1 : preset.frames);
		boolean flight = Boolean.getBoolean("zr.capeflight");
		if (flight) {
			command("tp @s 0 300 0");
			TIMER.schedule(() -> run(() -> {
				Minecraft mc = Minecraft.getInstance();
				net.minecraft.client.server.IntegratedServer server = mc.getSingleplayerServer();
				if (server == null || mc.player == null) {
					ZrMod.LOG.error("worldtest: FAILED cape {} flight server unavailable", id);
					return;
				}
				java.util.UUID playerId = mc.player.getUUID();
				server.execute(() -> {
					net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayer(playerId);
					if (player != null) player.startFallFlying();
				});
			}), 350, TimeUnit.MILLISECONDS);
			TIMER.schedule(() -> run(() -> ZrClient.features().simulate(false, true)), 600, TimeUnit.MILLISECONDS);
			TIMER.schedule(() -> run(() -> ZrClient.features().turn(0, 170)), 900, TimeUnit.MILLISECONDS);
		}
		int extra = flight ? 1000 : 0;
		Compat.setCamera(1);
		TIMER.schedule(() -> run(() -> {
			ZrMod.LOG.info("worldtest: cape {} elytra worn {} enchanted {}", tag,
					com.zrlauncher.mod.cosmetic.PlayerWings.hasElytra(Minecraft.getInstance().player),
					com.zrlauncher.mod.cosmetic.PlayerWings.hasGlint(Minecraft.getInstance().player));
			if (flight) ZrMod.LOG.info("worldtest: cape {} flight pose {}", id, Minecraft.getInstance().player.isFallFlying());
			cosmeticShot("cape-" + tag + (flight ? "-flight-above" : "-back"));
			if (flight) ZrClient.features().turn(0, -666);
			if (!flight) Compat.setCamera(2);
		}), 700 + extra, TimeUnit.MILLISECONDS);
		TIMER.schedule(() -> run(() -> {
			cosmeticShot("cape-" + tag + (flight ? "-flight-below" : "-front"));
			if (flight) ZrClient.features().turn(0, 666);
			if (!flight) Compat.setCamera(1);
		}), 1500 + extra, TimeUnit.MILLISECONDS);
		TIMER.schedule(() -> run(() -> {
			cosmeticShot("cape-" + tag + (flight ? "-flight-later" : "-motion"));
			if (flight) ZrClient.features().simulate(false, false);
			capeStep(ids, index + 1, 0);
		}), 2300 + extra, TimeUnit.MILLISECONDS);
	}

	//#if MC >= 1.14
	/**
	 * While Freelook is on, the camera that particles, name tags and text
	 * displays take their facing from must have Freelook's angles, not the
	 * player's (same as in F5).
	 */
	private static void checkBillboards() {
		Minecraft mc = Minecraft.getInstance();
		//#if MC >= 26.2
		net.minecraft.client.Camera cam = mc.gameRenderer.mainCamera();
		//#else
		net.minecraft.client.Camera cam = mc.gameRenderer.getMainCamera();
		//#endif
		//#if MC >= 1.21.11
		float camYaw = cam.yRot();
		float camPitch = cam.xRot();
		//#else
		float camYaw = cam.getYRot();
		float camPitch = cam.getXRot();
		//#endif
		float yaw = ZrClient.features().lookYaw();
		float pitch = ZrClient.features().lookPitch();
		float turned = Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - Compat.yRot(mc.player)));
		boolean ok = turned > 45 && Math.abs(net.minecraft.util.Mth.wrapDegrees(camYaw - yaw)) < 0.5f
				&& Math.abs(camPitch - pitch) < 0.5f;
		if (ok) {
			ZrMod.LOG.info("worldtest: freelook billboards OK (camera turned {} deg from the player)", turned);
			System.out.println("worldtest: freelook billboards OK (camera turned " + turned + " deg from the player)");
		} else {
			ZrMod.LOG.error("worldtest: FAILED freelook billboards: camera {}/{} want {}/{}, player turned {}", camYaw, camPitch, yaw, pitch, turned);
		}
	}
	//#endif

	private static void command(String command) {
		Compat.sendChat("/" + command);
	}

	/** A client-side-only chat line: displayClientMessage in the 1.20.4 - 1.21.11 window, sendSystemMessage otherwise. */
	private static void chat(net.minecraft.client.player.LocalPlayer player, Component message) {
		//#if MC >= 1.20.4 && MC < 26.1
		player.displayClientMessage(message, false);
		//#elif MC >= 1.19
		player.sendSystemMessage(message);
		//#else
		player.displayClientMessage(message, false);
		//#endif
	}

	private static void later(Runnable r) {
		TIMER.schedule(() -> run(() -> {
			Compat.setScreen(null);
			r.run();
		}), STEP, TimeUnit.SECONDS);
	}

	static void shot(String name) {
		Minecraft mc = Minecraft.getInstance();
		//#if MC >= 26.2
		Screenshot.grab(mc, false);
		//#else
		//#if MC >= 1.17
		Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), message -> {});
		//#else
		Screenshot.grab(mc.gameDirectory, mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getMainRenderTarget(), message -> {});
		//#endif
		//#endif
		ZrMod.LOG.info("worldtest: screenshot {}", name);
	}
}
