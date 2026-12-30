package com.zrlauncher.legacy;

import java.io.File;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.Mentions;
import com.zrlauncher.client.feature.Streamer;
import com.zrlauncher.client.hud.HudWidget;
import com.zrlauncher.client.menu.Menus;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.util.ScreenshotUtils;
import net.minecraft.text.LiteralText;
import net.minecraft.world.level.LevelGeneratorType;
import net.minecraft.world.level.LevelInfo;

/**
 * Development check, only with {@code -Dzr.selftest=world}: makes a
 * creative world, turns the features on one by one with a screenshot of
 * each, then quits. The 1.8.9 twin of the modern WorldTest.
 */
final class LegacyWorldTest {
	private static final int STEP = 8;
	private static final String PREFIX = "Zr Selftest ";
	/** Entity ids went lowercase in 1.11. */
	//#if MC >= 1.11
	private static final String PIG = "pig";
	//#else
	private static final String PIG = "Pig";
	//#endif
	private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "zr-worldtest");
		t.setDaemon(true);
		return t;
	});

	private LegacyWorldTest() {}

	static boolean requested() {
		return "world".equals(System.getProperty("zr.selftest"));
	}

	static void start() {
		ZrLegacy.LOG.info("worldtest: scheduled");
		if (Boolean.getBoolean("zr.capeserver")) {
			// Joined to a local test server (1.12.2's singleplayer cannot start here): wait for the player.
			TIMER.schedule(() -> run(() -> waitForServer(0)), 10, TimeUnit.SECONDS);
			return;
		}
		TIMER.schedule(() -> run(() -> createTestWorld(LegacyWorldTest::tour)), 10, TimeUnit.SECONDS);
	}

	private static void waitForServer(int attempt) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null && mc.world != null) {
			TIMER.schedule(() -> run(LegacyWorldTest::tour), 5, TimeUnit.SECONDS);
		} else if (attempt < 120) {
			TIMER.schedule(() -> run(() -> waitForServer(attempt + 1)), 500, TimeUnit.MILLISECONDS);
		} else {
			ZrLegacy.LOG.error("worldtest: FAILED never joined the server");
		}
	}

	private static void run(Runnable r) {
		LegacyHooks.onNextFrame(r);
	}

	/** A fresh creative test world; {@code then} runs (game thread) a few seconds after it's loaded. */
	static void createTestWorld(Runnable then) {
		createTestWorld(then, System.currentTimeMillis());
	}

	/** The same with a chosen seed (same terrain every run). */
	static void createTestWorld(Runnable then, long seed) {
		MinecraftClient mc = MinecraftClient.getInstance();
		deleteOld(new File(mc.runDirectory, "saves"));
		String name = PREFIX + System.currentTimeMillis();
		//#if MC >= 1.10
		LevelInfo info = new LevelInfo(seed, net.minecraft.world.GameMode.CREATIVE, true, false, LevelGeneratorType.DEFAULT)
		//#else
		LevelInfo info = new LevelInfo(seed, LevelInfo.GameMode.CREATIVE, true, false, LevelGeneratorType.DEFAULT)
		//#endif
				.enableCommands();
		ZrLegacy.LOG.info("worldtest: creating {}", name);
		mc.startIntegratedServer(name, name, info);
		waitForWorld(0, then);
	}

	private static void waitForWorld(int attempt, Runnable then) {
		MinecraftClient mc = MinecraftClient.getInstance();
		// A headless window never has focus, so the pause screen would sit on top of the world forever.
		mc.options.pauseOnLostFocus = false;
		if (mc.currentScreen instanceof net.minecraft.client.gui.screen.GameMenuScreen) {
			mc.setScreen(null);
		}
		if (mc.world != null && mc.player != null && mc.currentScreen == null) {
			ZrLegacy.LOG.info("worldtest: in the world after {}s", attempt);
			TIMER.schedule(() -> run(then), 6, TimeUnit.SECONDS);
		} else if (attempt < 120) {
			TIMER.schedule(() -> waitForWorld(attempt + 1, then), 1, TimeUnit.SECONDS);
		} else {
			ZrLegacy.LOG.error("worldtest: FAILED world never loaded (world={} player={} screen={})",
					mc.world != null, mc.player != null,
					mc.currentScreen == null ? "none" : mc.currentScreen.getClass().getSimpleName());
		}
	}

	static void command(String c) {
		MinecraftClient.getInstance().player.sendChatMessage("/" + c);
	}

	private static void tour() {
		final MinecraftClient mc = MinecraftClient.getInstance();
		if (Boolean.getBoolean("zr.blurcheck")) {
			// The same still view with motion blur off, then on: darker means blending with black.
			mc.player.yaw = 45;
			mc.player.pitch = 20;
			com.zrlauncher.client.config.ClientConfig c = ZrClient.config();
			c.motionBlur = false;
			TIMER.schedule(() -> run(() -> shot("blur-off")), 3, TimeUnit.SECONDS);
			TIMER.schedule(() -> run(() -> {
				c.motionBlur = true;
				c.motionBlurAmount = 100;
			}), 4, TimeUnit.SECONDS);
			TIMER.schedule(() -> run(() -> shot("blur-on")), 7, TimeUnit.SECONDS);
			TIMER.schedule(() -> run(() -> {
				ZrLegacy.LOG.info("worldtest: done");
				mc.scheduleStop();
			}), 9, TimeUnit.SECONDS);
			return;
		}
		if (Boolean.getBoolean("zr.remoteshots")) {
			remoteTour(0);
			return;
		}
		String capeShots = System.getProperty("zr.capeshots");
		if (capeShots != null) {
			capeTour(capeShots.split(","), 0, true);
			return;
		}
		String emoteShots = System.getProperty("zr.emoteshots");
		if (emoteShots != null) {
			emoteTour(emoteShots.split(","), 0);
			return;
		}
		Runnable[] steps = {
				() -> {
					for (HudWidget w : ZrClient.hud().widgets()) {
						ZrClient.hud().slot(w).enabled = true;
					}
					ZrClient.saveConfig();
					ZrLegacy.LOG.info("worldtest: fps {} light {} biome {} server {} dim {}", ZrClient.platform().fps(),
							java.util.Arrays.toString(ZrClient.platform().light()), ZrClient.platform().biome(),
							ZrClient.platform().server(), ZrClient.platform().dimension());
					later(() -> shot("world-hud"));
				},
				() -> {
					ZrClient.features().simulate(true, false);
					later(() -> {
						shot("zoom");
						ZrClient.features().simulate(false, false);
					});
				},
				() -> {
					ZrClient.features().simulate(false, true);
					later(() -> {
						// Turn the camera away from where the player looks, give a frame to draw, then compare billboards.
						ZrClient.features().turn(600, 0);
						// A named pig and particles 3 blocks in front of the camera (not the player), for the screenshot.
						double yaw = Math.toRadians(ZrClient.features().lookYaw());
						// Ahead of the player along the camera's view and to its right, so the player's own model doesn't hide it.
						double px = mc.player.x - Math.sin(yaw) * 2 - Math.cos(yaw) * 1.5;
						double pz = mc.player.z + Math.cos(yaw) * 2 - Math.sin(yaw) * 1.5;
						mc.options.hudHidden = true;
						String at = String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", px, mc.player.y, pz);
						String above = String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", px, mc.player.y + 1.5, pz);
						command("summon " + PIG + " " + at + " {NoAI:1b,CustomName:\"Freelook\",CustomNameVisible:1b}");
						for (int i = 0; i < 3; i++) {
							TIMER.schedule(() -> run(() -> command("particle flame " + above + " 0.4 0.4 0.4 0 40")), 100 + i * 200, TimeUnit.MILLISECONDS);
						}
						TIMER.schedule(() -> run(() -> {
							checkBillboards();
							shot("freelook");
							mc.options.hudHidden = false;
							ZrClient.features().simulate(false, false);
						}), 700, TimeUnit.MILLISECONDS);
					});
				},
				() -> {
					// An emote, seen from the front.
					com.zrlauncher.client.looks.Cosmetics.Emote wave = ZrClient.looks().cosmetics().emote("wave");
					ZrLegacy.LOG.info("worldtest: emotes {}, wave {}", ZrClient.looks().cosmetics().emotes().size(), wave != null);
					if (wave != null) {
						mc.options.perspective = 2;
						ZrClient.looks().playEmote(wave);
						// Early, while the wave is still playing.
						TIMER.schedule(() -> run(() -> shot("emote-wave")), 400, TimeUnit.MILLISECONDS);
						later(() -> mc.options.perspective = 0);
					}
				},
				() -> {
					ZrClient.config().streamerMode = true;
					String me = mc.getSession().getUsername();
					ZrLegacy.LOG.info("worldtest: streamer mask '{}' -> '{}'", "hi " + me, Streamer.mask("hi " + me));
					mc.inGameHud.getChatHud().addMessage(new LiteralText("<" + me + "> can you see my name?"));
					later(() -> {
						shot("streamer");
						ZrClient.config().streamerMode = false;
					});
				},
				() -> {
					// Up in the air on a glass block, a pig right in front; the crosshair shows what you aim at.
					command("tp @p ~ 250 ~ 0 0");
					command("setblock ~ 249 ~ glass");
					command("summon " + PIG + " ~ 250.9 ~3 {NoAI:1b}");
					ZrClient.config().crosshair.enabled = true;
					ZrClient.config().crosshair.targetColors = true;
					TIMER.schedule(() -> run(() -> {
						ZrLegacy.LOG.info("worldtest: aiming at kind {}", ZrClient.platform().aimKind());
						shot("crosshair-target");
						ZrClient.config().hitColor = 0x7DD3FC;
						command("effect @e[type=" + PIG + "] 7 1 0");
					}), 4, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> shot("hit-color")), 4300, TimeUnit.MILLISECONDS);
				},
				() -> {
					// Night on screen, a thick white outline on the glass, a scoreboard without numbers, typed placeholders.
					ZrClient.config().timeLock = 18000;
					ZrClient.config().outlineColor = 0xFFFFFFFF;
					ZrClient.config().outlineWidth = 3f;
					ZrClient.config().scoreboardNumbers = false;
					ZrClient.config().scoreboardBackground = false;
					command("scoreboard objectives add zr dummy Zr");
					command("scoreboard objectives setdisplay sidebar zr");
					command("scoreboard players set Steve zr 42");
					mc.player.sendChatMessage("typed {x} {y} {z}");
					mc.player.pitch = 90f;
					later(() -> shot("night-outline-scoreboard"));
				},
				() -> {
					ZrClient.config().timeLock = -1;
					mc.player.pitch = 0f;
					ZrClient.waypoints().add(ZrClient.platform(), "Home");
					command("tp @p ~40 ~ ~60 180 0");
					TIMER.schedule(() -> run(() -> {
						ZrLegacy.LOG.info("worldtest: waypoints here {} in {} of {}", ZrClient.waypoints().here(ZrClient.platform()).size(),
								ZrClient.platform().dimension(), ZrClient.platform().worldKey());
						shot("waypoints");
					}), 3, TimeUnit.SECONDS);
				},
				() -> {
					String me = mc.getSession().getUsername();
					ZrLegacy.LOG.info("worldtest: mentions friend {} own {}", Mentions.mentions("<Steve> gg " + me, me),
							Mentions.mentions("<" + me + "> hi", me));
					mc.inGameHud.getChatHud().addMessage(new LiteralText("<Steve> gg " + me + ", rematch?"));
					command("give @p iron_sword 1 246");
					TIMER.schedule(() -> run(() -> shot("mention-durability")), 3, TimeUnit.SECONDS);
				},
				() -> {
					Menus.select("world");
					ZrClient.platform().openPage(Menus.selected());
					TIMER.schedule(() -> run(() -> shot("menu-world")), 2, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> mc.setScreen(new GameMenuScreen())), 4, TimeUnit.SECONDS);
					TIMER.schedule(() -> run(() -> shot("pause")), 6, TimeUnit.SECONDS);
				},
				() -> {
					ZrLegacy.LOG.info("worldtest: done");
					mc.scheduleStop();
				},
		};
		for (int i = 0; i < steps.length; i++) {
			final Runnable step = steps[i];
			TIMER.schedule(() -> run(step), (long) i * STEP, TimeUnit.SECONDS);
		}
	}

	/** Moments of each emote shot, as parts of its length. */
	/** -Dzr.capeshots=id,id ("none" = no Zr cape): elytra folded and gliding, from behind and in front. */
	private static void capeTour(String[] ids, int index, boolean first) {
		final MinecraftClient mc = MinecraftClient.getInstance();
		if (first) {
			mc.player.yaw = 0;
			mc.player.pitch = 10;
			mc.options.hudHidden = true;
			ZrClient.config().ownNametag = false;
			ZrClient.looks().open();
			// A try-on only lasts a moment: keep asking, the way the modern scene does.
			TIMER.scheduleAtFixedRate(() -> run(() -> {
				String id = previewCape;
				if (id != null) {
					ZrClient.looks().tryCape("none".equals(id) ? null : id);
				}
			}), 0, 100, TimeUnit.MILLISECONDS);
			command("fill ~-8 219 ~-8 ~8 219 ~8 minecraft:concrete");
			command("tp @p ~ 220 ~");
			command("time set 6000");
			command("weather clear");
			command("replaceitem entity @p slot.armor.chest minecraft:elytra");
			TIMER.schedule(() -> run(() -> capeTour(ids, 0, false)), 3, TimeUnit.SECONDS);
			return;
		}
		if (index >= ids.length) {
			ZrLegacy.LOG.info("worldtest: cape check done");
			mc.scheduleStop();
			return;
		}
		final String listed = ids[index].trim();
		// "<id>@enchanted" wears an enchanted elytra (the glint pass), and the shots say so.
		final boolean enchanted = listed.endsWith("@enchanted");
		final String id = enchanted ? listed.substring(0, listed.length() - "@enchanted".length()) : listed;
		final String tag = id + (enchanted ? "-enchanted" : "");
		command("replaceitem entity @p slot.armor.chest minecraft:elytra" + (enchanted ? " 1 0 {ench:[{id:34,lvl:1}]}" : ""));
		com.zrlauncher.client.looks.Preset preset = ZrClient.looks().preset(id);
		String hash = preset == null ? null : preset.texture;
		if (!"none".equals(id) && (hash == null || !ZrClient.looks().texture(hash))) {
			ZrLegacy.LOG.info("worldtest: waiting for cape {} (preset {}, hash {})", id, preset != null, hash);
			TIMER.schedule(() -> run(() -> capeTour(ids, index, false)), 500, TimeUnit.MILLISECONDS);
			return;
		}
		previewCape = id;
		ZrClient.looks().tryCape("none".equals(id) ? null : id);
		final long[] t = {0};
		java.util.function.BiConsumer<Long, Runnable> at = (ms, r) -> TIMER.schedule(() -> run(r), ms, TimeUnit.MILLISECONDS);
		at.accept(t[0] = 300L, () -> {
			mc.options.perspective = 1;
			mc.player.yaw = 0;
		});
		at.accept(1000L, () -> shot("cape-" + tag + "-back"));
		at.accept(1100L, () -> mc.options.perspective = 2);
		at.accept(1800L, () -> shot("cape-" + tag + "-front"));
		at.accept(1900L, () -> {
			command("tp @p ~ 245 ~");
			mc.options.perspective = 1;
		});
		at.accept(2300L, () -> {
			setGliding(mc, true);
			mc.player.pitch = 35;
		});
		// Keep the gliding flag up (the server never sets it) so the body leans fully into the glide pose.
		for (long ms = 2350L; ms <= 3700L; ms += 50L) {
			at.accept(ms, () -> setGliding(mc, true));
		}
		at.accept(3200L, () -> {
			//#if MC >= 1.9
			ZrLegacy.LOG.info("worldtest: cape {} glide {} y {} persp {}", id, mc.player.method_13055(), mc.player.y, mc.options.perspective);
			//#endif
			shot("cape-" + tag + "-flight-above");
			mc.options.perspective = 2;
		});
		at.accept(3800L, () -> {
			shot("cape-" + tag + "-flight-below");
			setGliding(mc, false);
			capeTour(ids, index + 1, false);
		});
	}

	private static volatile String previewCape;

	/**
	 * -Dzr.remoteshots=true: a second client ("ElytraActor", wearing elytra, with an Zr cape from the
	 * fake looks server) is on the test server; this client looks at it from behind and in front.
	 */
	private static void remoteTour(int attempt) {
		final MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world.playerEntities.size() < 2) {
			if (attempt < 120) {
				TIMER.schedule(() -> run(() -> remoteTour(attempt + 1)), 500, TimeUnit.MILLISECONDS);
			} else {
				ZrLegacy.LOG.error("worldtest: FAILED the other player never joined");
			}
			return;
		}
		mc.options.hudHidden = true;
		ZrClient.looks().open();
		command("tp @p ElytraActor");
		java.util.function.BiConsumer<Long, Runnable> at = (ms, r) -> TIMER.schedule(() -> run(r), ms, TimeUnit.MILLISECONDS);
		at.accept(1500L, () -> command("tp @p ~ ~ ~-4 0 10"));
		at.accept(2500L, () -> mc.options.perspective = 0);
		at.accept(4500L, () -> shot("cape-remote-folded-back"));
		at.accept(5000L, () -> command("tp @p ~ ~ ~8 180 10"));
		at.accept(7000L, () -> shot("cape-remote-folded-front"));
		at.accept(7500L, () -> command("tp @p ~ ~ ~-4 90 10"));
		at.accept(9500L, () -> shot("cape-remote-folded-side"));
		at.accept(10000L, () -> {
			ZrLegacy.LOG.info("worldtest: cape check done");
			mc.scheduleStop();
		});
	}

	private static void setGliding(MinecraftClient mc, boolean on) {
		try {
			java.lang.reflect.Method m = null;
			for (java.lang.reflect.Method c : net.minecraft.entity.Entity.class.getDeclaredMethods()) {
				if (c.getParameterCount() == 2 && c.getParameterTypes()[0] == int.class && c.getParameterTypes()[1] == boolean.class
						&& c.getReturnType() == void.class && !java.lang.reflect.Modifier.isStatic(c.getModifiers())) {
					m = c;
				}
			}
			m.setAccessible(true);
			m.invoke(mc.player, 7, on);
		} catch (Exception e) {
			ZrLegacy.LOG.error("worldtest: FAILED gliding", e);
		}
	}

	private static final float[] EMOTE_MOMENTS = {0.25f, 0.5f, 0.75f};

	/**
	 * -Dzr.emoteshots=id,id: once every animation is here, each emote held still at a quarter,
	 * half and three quarters of it, shot from the front and the back; then the game quits.
	 */
	private static void emoteTour(String[] ids, int attempt) {
		final MinecraftClient mc = MinecraftClient.getInstance();
		boolean ready = true;
		for (String id : ids) {
			com.zrlauncher.client.looks.Cosmetics.Emote e = ZrClient.looks().cosmetics().emote(id.trim());
			ready &= e != null && ZrClient.looks().cosmetics().animation(e) != null;
		}
		if (!ready && attempt < 60) {
			TIMER.schedule(() -> run(() -> emoteTour(ids, attempt + 1)), 500, TimeUnit.MILLISECONDS);
			return;
		}
		mc.player.yaw = 0;
		mc.player.pitch = 10;
		long at = 500;
		for (String raw : ids) {
			final String id = raw.trim();
			for (final float moment : EMOTE_MOMENTS) {
				for (final int perspective : new int[] {2, 1}) {
					final String name = "emote-" + id + "-" + Math.round(moment * 100) + (perspective == 2 ? "-front" : "-back");
					TIMER.schedule(() -> run(() -> {
						com.zrlauncher.client.looks.Cosmetics.Emote e = ZrClient.looks().cosmetics().emote(id);
						com.zrlauncher.client.looks.Animation a = e == null ? null : ZrClient.looks().cosmetics().animation(e);
						if (a == null) {
							ZrLegacy.LOG.error("worldtest: FAILED emote {} not loaded", id);
							return;
						}
						mc.options.perspective = perspective;
						ZrClient.looks().cosmetics().holdLocal(ZrClient.platform().worldPlayerId(), e, a.length * moment);
					}), at, TimeUnit.MILLISECONDS);
					TIMER.schedule(() -> run(() -> shot(name)), at + 700, TimeUnit.MILLISECONDS);
					at += 1200;
				}
			}
		}
		TIMER.schedule(() -> run(() -> {
			ZrLegacy.LOG.info("worldtest: done");
			mc.scheduleStop();
		}), at + 1000, TimeUnit.MILLISECONDS);
	}

	private static void later(Runnable r) {
		TIMER.schedule(() -> run(r), 3, TimeUnit.SECONDS);
	}

	/**
	 * While Freelook is on, everything that faces the camera (particles through
	 * Camera.getRotation*, name tags through the dispatcher's yaw/pitch) must
	 * face Freelook's angles, not the player's.
	 */
	private static void checkBillboards() {
		MinecraftClient mc = MinecraftClient.getInstance();
		com.zrlauncher.client.feature.Features f = ZrClient.features();
		float yaw = f.lookYaw();
		float pitch = f.lookPitch();
		float turned = Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(yaw - mc.player.yaw));
		double rad = Math.PI / 180;
		float cx = (float) Math.cos(yaw * rad);
		float cz = (float) Math.sin(yaw * rad);
		float sp = (float) Math.sin(pitch * rad);
		float[] want = {cx, (float) Math.cos(pitch * rad), cz, -cz * sp, cx * sp};
		float[] got = {net.minecraft.client.render.Camera.getRotationX(), net.minecraft.client.render.Camera.getRotationXZ(),
				net.minecraft.client.render.Camera.getRotationZ(), net.minecraft.client.render.Camera.getRotationYZ(),
				net.minecraft.client.render.Camera.getRotationXY()};
		boolean ok = turned > 45;
		for (int i = 0; i < want.length; i++) {
			ok &= Math.abs(want[i] - got[i]) < 0.02f;
		}
		float dy = Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(mc.getEntityRenderManager().yaw - yaw));
		ok &= dy < 0.5f && Math.abs(mc.getEntityRenderManager().pitch - pitch) < 0.5f;
		if (ok) {
			ZrLegacy.LOG.info("worldtest: freelook billboards OK (camera turned {} deg from the player)", turned);
			System.out.println("worldtest: freelook billboards OK (camera turned " + turned + " deg from the player)");
		} else {
			ZrLegacy.LOG.error("worldtest: FAILED freelook billboards: turned {} want {} got {} dispatcher {}/{} want {}/{}", turned,
					java.util.Arrays.toString(want), java.util.Arrays.toString(got), mc.getEntityRenderManager().yaw,
					mc.getEntityRenderManager().pitch, yaw, pitch);
		}
	}

	/** Hold the player list key (or let go). */
	static void setTab(boolean down) {
		net.minecraft.client.option.KeyBinding.setKeyPressed(MinecraftClient.getInstance().options.playerListKey.getCode(), down);
	}

	static void shot(String name) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ScreenshotUtils.saveScreenshot(mc.runDirectory, mc.width, mc.height, mc.getFramebuffer());
		ZrLegacy.LOG.info("worldtest: screenshot {}", name);
	}

	/** Earlier runs' worlds (only ours, by name), so test runs don't pile up. */
	private static void deleteOld(File saves) {
		deleteWorlds(saves, PREFIX);
	}

	/** Worlds of ours whose folder starts with {@code prefix} (test worlds, old duel arenas). */
	static void deleteWorlds(File saves, String prefix) {
		File[] dirs = saves.listFiles();
		if (dirs == null) {
			return;
		}
		for (File dir : dirs) {
			if (dir.isDirectory() && dir.getName().startsWith(prefix)) {
				try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(dir.toPath())) {
					files.sorted(java.util.Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
				} catch (java.io.IOException e) {
					ZrLegacy.LOG.warn("couldn't delete the world {}", dir.getName());
				}
			}
		}
	}
}
