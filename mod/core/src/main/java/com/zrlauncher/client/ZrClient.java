package com.zrlauncher.client;

import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.config.Session;
import com.zrlauncher.client.feature.Features;
import com.zrlauncher.client.gfx.Gfx;
import com.zrlauncher.client.hud.Hud;
import com.zrlauncher.client.looks.Looks;
import com.zrlauncher.client.menu.Menus;
import com.zrlauncher.client.menu.TitleMenu;
import com.zrlauncher.client.notice.Notices;
import com.zrlauncher.client.style.Style;
import com.zrlauncher.client.ui.Page;

/**
 * Zr Client's entry point. Version adapters call {@link #init} once and
 * then forward game events here.
 */
public final class ZrClient {
	public static final String DEFAULT_SERVER = "https://cosmetics.zrlauncher.com";
	/** Overrides the Zr server (for development). */
	public static final String SERVER_PROPERTY = "zr.cosmetics.url";

	private static com.zrlauncher.client.feature.PersistentChat persistentChat;

	public static com.zrlauncher.client.feature.PersistentChat persistentChat() {
		return persistentChat;
	}

	private static Platform platform;
	private static ClientConfig config;
	private static Hud hud;
	private static Looks looks;
	private static Features features;
	private static com.zrlauncher.client.social.Social social;
	private static com.zrlauncher.client.voice.VoiceLink voice;
	private static com.zrlauncher.client.waypoints.Waypoints waypoints;
	private static com.zrlauncher.client.together.Duel duel;
	private static com.zrlauncher.client.together.LanAuto lanAuto;
	private static com.zrlauncher.client.servers.LauncherJoin launcherJoin;
	private static com.zrlauncher.client.packs.PackIcons packIcons;
	private static com.zrlauncher.client.feature.ScreenshotCopy screenshotCopy;
	private static com.zrlauncher.client.packs.PackBrowser packs;
	private static com.zrlauncher.client.packs.PackBrowser shaderBrowser;
	private static com.zrlauncher.client.packs.ShaderPacks shaders;
	/** A duel request from the launcher counts for this long after launching. */
	private static final long DUEL_REQUEST_SECONDS = 180;
	private static boolean waypointKeyWasDown;
	/** The hit color last sent to the game (MIN_VALUE: not yet). */
	private static int appliedHitColor = Integer.MIN_VALUE;

	private ZrClient() {}

	private static com.zrlauncher.client.account.AccountSwitcher accounts;
	private static com.zrlauncher.client.looks.LauncherSkins launcherSkins;

	public static void init(Platform p) {
		StartupTiming timing = new StartupTiming(p);
		CrashDiagnostics.start();
		// Certificate parsing is independent of local settings and HUD construction.
		java.util.concurrent.CompletableFuture<Void> trust = new java.util.concurrent.CompletableFuture<>();
		Thread trustWorker = new Thread(() -> {
			try { com.zrlauncher.client.looks.OsTrust.installDefault(); trust.complete(null); }
			catch (Throwable failure) { trust.completeExceptionally(failure); }
		}, "Zr system certificates");
		trustWorker.setDaemon(true);
		trustWorker.start();
		platform = p;
		timing.step("diagnostics + trust worker"); // i18n-ignore: startup log label
		FreezeWatchdog.logTo(new java.util.function.Consumer<String>() {
			public void accept(String line) {
				p.log(true, line);
			}
		});
		com.zrlauncher.client.config.RunningLock.hold(p.configDir());
		Session session = Session.read(p.configDir());
		// Before anything builds its text (the config's defaults, HUD widgets, menus).
		Lang.init(p, session.language);
		config = ClientConfig.load(p.configDir());
		// The option is saved by Zr, but Minecraft's video settings are a separate file.
		// Reapply the chosen settings on every launch so enabling FPS Boost has an effect
		// without needing to toggle it again in the client menu.
		if (config.fpsBoost || config.fpsLowParticles || config.fpsFastGraphics) {
			p.applyFpsBoost(config.fpsBoost, config.fpsLowParticles, config.fpsFastGraphics);
		}
		persistentChat = new com.zrlauncher.client.feature.PersistentChat(p.configDir());
		persistentChat.readAhead();
		applyLauncherStyle(session);
		if (com.zrlauncher.client.feature.TitlePanorama.fromLauncher(config, session.titlePanorama, session.titlePanoramaSet)) {
			saveConfig();
		}
		applyLauncherProxy(session);
		waypoints = com.zrlauncher.client.waypoints.Waypoints.load(p.configDir());
		timing.step("session + language + settings"); // i18n-ignore: startup log label
		hud = new Hud(config);
		features = new Features(p, config);
		timing.step("HUD + features"); // i18n-ignore: startup log label
		// Finish before starting any network service, preserving the default trust setup.
		trust.join();
		timing.step("trust wait"); // i18n-ignore: startup log label
		// Cosmetic files and textures named by their SHA-1 are kept between sessions (in the instance's .zr folder).
		com.zrlauncher.client.looks.AssetCache.init(new java.io.File(p.configDir().getAbsoluteFile().getParentFile(), ".zr/cache/looks"));
		looks = new Looks(p, config, serverUrl(session), session.token);
		looks.shareServer(session.shareServer);
		looks.start();
		social = new com.zrlauncher.client.social.Social(p, looks);
		social.start();
		accounts = new com.zrlauncher.client.account.AccountSwitcher(p, session.bridgePort, session.bridgeSecret,
				session.minecraftRefreshAt, session.zrSignedIn);
		launcherSkins = new com.zrlauncher.client.looks.LauncherSkins(p, session.bridgePort, session.bridgeSecret);
		voice = new com.zrlauncher.client.voice.VoiceLink(p, session.bridgePort, session.bridgeSecret);
		voice.start();
		timing.step("looks + social + voice"); // i18n-ignore: startup log label
		packs = new com.zrlauncher.client.packs.PackBrowser(p, p.configDir());
		shaders = new com.zrlauncher.client.packs.ShaderPacks(p);
		shaderBrowser = new com.zrlauncher.client.packs.PackBrowser(p, p.configDir(),
				com.zrlauncher.client.packs.PackBrowser.Kind.SHADER, shaders);
		packIcons = new com.zrlauncher.client.packs.PackIcons(p, session.bridgePort, session.bridgeSecret);
		screenshotCopy = new com.zrlauncher.client.feature.ScreenshotCopy(session.bridgePort, session.bridgeSecret);
		com.zrlauncher.client.feature.TitlePanorama.bridge(session.bridgePort, session.bridgeSecret);
		com.zrlauncher.client.replay.Replays.init(p, session.bridgePort, session.bridgeSecret);
		com.zrlauncher.client.together.TogetherLink together =
				new com.zrlauncher.client.together.TogetherLink(session.bridgePort, session.bridgeSecret);
		launcherJoin = new com.zrlauncher.client.servers.LauncherJoin(session.bridgePort, session.bridgeSecret, session.launchToken);
		launcherJoin.start();
		duel = new com.zrlauncher.client.together.Duel(p, together, social);
		lanAuto = new com.zrlauncher.client.together.LanAuto(p, together);
		// Asked for in the launcher just now (not on a later restart).
		long age = System.currentTimeMillis() / 1000 - session.duelAt;
		if (session.duelKit != null && age >= 0 && age < DUEL_REQUEST_SECONDS) {
			duel.startWhenReady(session.duelKit, session.duelFriend, session.duelFriendName);
		}
		long replayAge = System.currentTimeMillis() / 1000 - session.replayAt;
		if (session.replayFile != null && replayAge >= 0 && replayAge < DUEL_REQUEST_SECONDS) {
			com.zrlauncher.client.replay.Replays.watchWhenReady(new java.io.File(session.replayFile));
		}
		timing.step("packs + replay + bridge"); // i18n-ignore: startup log label
		timing.done();
		p.log(false, "Zr Client ready: style " + config.style + ", looks from " + looks.baseUrl());
	}

	/** A style (and Fancy) picked in the launcher wins once, until changed there again. */
	private static void applyLauncherStyle(Session session) {
		if (session.style != null && session.styleSet > config.styleFromLauncher) {
			config.style = Style.byId(session.style).id;
			if (session.fancy != null) {
				config.fancy = session.fancy;
			}
			config.styleFromLauncher = session.styleSet;
			saveConfig();
		}
	}

	/** Like the style: a proxy set in the launcher wins once, until changed there again. */
	private static void applyLauncherProxy(Session session) {
		if (session.proxy != null && session.proxySet > config.proxyFromLauncher) {
			config.proxy = session.proxy;
			config.proxyFromLauncher = session.proxySet;
			saveConfig();
		}
		proxyChanged();
	}

	/** The proxy settings changed: apply them to Zr's and the game's traffic. */
	public static void proxyChanged() {
		com.zrlauncher.client.looks.Http.useProxy(config.proxy.usable() ? config.proxy : null);
		platform.proxyChanged(config.proxy.usable() ? config.proxy : null);
	}

	private static String serverUrl(Session session) {
		String override = System.getProperty(SERVER_PROPERTY);
		if (override != null) {
			return override;
		}
		return session.url != null ? session.url : DEFAULT_SERVER;
	}

	public static Platform platform() {
		return platform;
	}

	/** Your launcher's skin library, to pick a skin in game. */
	public static com.zrlauncher.client.looks.LauncherSkins launcherSkins() {
		return launcherSkins;
	}

	/** Switching accounts in game (through the launcher). */
	public static com.zrlauncher.client.account.AccountSwitcher accounts() {
		return accounts;
	}

	public static ClientConfig config() {
		return config;
	}

	public static void saveConfig() {
		String error = config.save();
		if (error != null) {
			platform.log(true, "Could not save Zr settings: " + error);
		}
	}

	public static Hud hud() {
		return hud;
	}

	private static final com.zrlauncher.client.tiers.Tiers TIERS = new com.zrlauncher.client.tiers.Tiers();

	/** Players' PvP tiers, for their names. */
	public static com.zrlauncher.client.tiers.Tiers tiers() {
		return TIERS;
	}

	public static Looks looks() {
		return looks;
	}

	public static com.zrlauncher.client.voice.VoiceLink voice() {
		return voice;
	}

	public static com.zrlauncher.client.social.Social social() {
		return social;
	}

	public static Features features() {
		return features;
	}

	public static Style style() {
		return Style.byId(config.style);
	}

	/** Restyle vanilla widgets and replace the title screen. */
	public static boolean restyles() {
		return style().restyles;
	}

	/** Style for restyled stock Minecraft buttons: the D4 chrome under Zr, the chosen style otherwise. */
	public static Style buttonStyle() {
		Style s = style();
		return s == Style.ZR ? Style.D4 : s;
	}

	// ---- Hooks for adapters ----------------------------------------------------

	private static final LauncherNotice LAUNCHER_NOTICE = new LauncherNotice(System.getProperty("zr.launcher"));

	/** Draw notices above the title screen's own artwork and buttons. */
	public static void renderTitleNotices(Gfx g) {
		com.zrlauncher.client.gfx.Draw.fancy = config.fancy;
		LAUNCHER_NOTICE.show(Notices::post);
		Notices.render(g, style());
	}

	/** Draw the HUD over the game (skip while F1 or F3 is up). */
	public static void renderHud(Gfx g) {
		com.zrlauncher.client.gfx.Draw.fancy = config.fancy;
		com.zrlauncher.client.replay.ReplayViewer replay = com.zrlauncher.client.replay.Replays.viewer();
		if (replay != null) {
			// A replay shows its own controls, not your HUD.
			com.zrlauncher.client.replay.ReplayHud.render(g, style(), replay, platform.hudHidden());
			if (replay.exporting() == null) {
				// Pop-ups would end up in the video.
				com.zrlauncher.client.notice.Notices.render(g, style());
			}
			return;
		}
		if (platform.inWorld() && !platform.hudHidden()) {
			if (config.waypointsInWorld) {
				com.zrlauncher.client.waypoints.WorldMarkers.render(g, style(), platform, waypoints.here(platform));
			}
			if (config.saturationBar) {
				com.zrlauncher.client.hud.SaturationBar.render(g, platform);
			}
			if (features != null) {
				features.combatFx().render(g, config, platform);
			}
			hud.render(g, style(), false);
			if (com.zrlauncher.client.replay.Replays.recording()) {
				String recording = Lang.t("mods.rec") + com.zrlauncher.client.replay.Replays.recordingStatus();
				g.text(recording, 6, 6, 0xFFFF6767, true);
			}
		}
		if (platform.inWorld()) {
			// Quick Play can reach a world without drawing the title screen.
			LAUNCHER_NOTICE.show(Notices::post);
			if (!platform.hudHidden()) {
				drawVoice(g);
				PICKUPS.render(g, style());
			}
			com.zrlauncher.client.notice.Notices.render(g, style());
		}
	}

	/** Who's talking (and whether you are), at the left edge. */
	private static void drawVoice(Gfx g) {
		if (voice == null || !voice.active()) {
			return;
		}
		Style s = style();
		int y = g.height() / 2 - 20;
		if (voice.sending()) {
			com.zrlauncher.client.gfx.Draw.round(g, 4, y, 64, y + 12, 3, 0xC0000000 | (s.panel & 0xFFFFFF));
			g.text(Lang.t("mods.talking"), 8, y + 2, 0xFF86EFAC, false);
			y += 14;
		}
		for (String name : voice.speakingNames()) {
			int w = g.textWidth(name) + 18;
			com.zrlauncher.client.gfx.Draw.round(g, 4, y, 4 + w, y + 12, 3, 0xC0000000 | (s.panel & 0xFFFFFF));
			g.text("♪ " + name, 8, y + 2, s.text, false);
			y += 14;
		}
	}

	/** Draw the custom crosshair; false to let the game draw its own. */
	public static boolean renderCrosshair(Gfx g) {
		com.zrlauncher.client.replay.ReplayViewer replay = com.zrlauncher.client.replay.Replays.viewer();
		if (replay != null && replay.mode() != com.zrlauncher.client.replay.ReplayViewer.Mode.FIRST_PERSON) {
			// Watching from a camera: no aim to show.
			return true;
		}
		if (config.rangeIndicator && platform.hasFeatures()) {
			com.zrlauncher.client.hud.Crosshair.range(g, g.width() / 2, g.height() / 2);
		}
		if (!config.crosshair.enabled || !platform.hasFeatures()) {
			return false;
		}
		com.zrlauncher.client.hud.Crosshair.render(g, config.crosshair, g.width() / 2, g.height() / 2);
		return true;
	}

	private static final com.zrlauncher.client.feature.QuickMessages QUICK_MESSAGES =
			new com.zrlauncher.client.feature.QuickMessages();
	private static final com.zrlauncher.client.feature.DeathWatch DEATHS = new com.zrlauncher.client.feature.DeathWatch();
	/** Where the time goes (servers, worlds, menus), for the launcher's Stats page. */
	private static final com.zrlauncher.client.feature.PlaytimeLog PLAYTIME = new com.zrlauncher.client.feature.PlaytimeLog();
	private static final com.zrlauncher.client.feature.DurabilityWatch DURABILITY = new com.zrlauncher.client.feature.DurabilityWatch();
	private static final com.zrlauncher.client.feature.PickupFeed PICKUPS = new com.zrlauncher.client.feature.PickupFeed();
	private static final com.zrlauncher.client.feature.AutoGg AUTO_GG = new com.zrlauncher.client.feature.AutoGg();
	private static final com.zrlauncher.client.feature.AutoReplies AUTO_REPLIES = new com.zrlauncher.client.feature.AutoReplies();

	/** Should this chat line be dropped (a muted player, a hidden word)? */
	public static boolean chatHidden(String text) {
		return com.zrlauncher.client.feature.ChatMute.hidden(text, config);
	}

	/** You typed this (commands with their "/"): true when an Auto Text command alias took it, so it must not be sent. */
	public static boolean typedAlias(String typed) {
		return com.zrlauncher.client.feature.AutoReplies.intercept(typed, config.autoReply, config.autoReplies, platform);
	}

	/** A chat line arrived (for Auto GG). */
	public static void chatLine(String text) {
		if (chatHidden(text)) {
			// Muted lines leave no trace: not in the history, the search, Auto GG or Auto Text.
			return;
		}
		AUTO_GG.onChat(text, config.autoGg, config.autoGgMessage);
		AUTO_REPLIES.onChat(text, config.autoReply, config.autoReplies);
		String server = platform == null ? null : platform.server();
		CHAT_LOG.add(text, server == null || "Singleplayer".equals(server) ? "" : server);
	}

	private static final com.zrlauncher.client.feature.ChatLog CHAT_LOG = new com.zrlauncher.client.feature.ChatLog();

	/** Every chat line since the game started, for search and filters. */
	public static com.zrlauncher.client.feature.ChatLog chatLog() {
		return CHAT_LOG;
	}

	private static final com.zrlauncher.client.feature.Stopwatch STOPWATCH = new com.zrlauncher.client.feature.Stopwatch();

	private static final com.zrlauncher.client.feature.LightOverlay LIGHT_OVERLAY = new com.zrlauncher.client.feature.LightOverlay();

	/** The Light Overlay's scan and mesh. */
	public static com.zrlauncher.client.feature.LightOverlay lightOverlay() {
		return LIGHT_OVERLAY;
	}

	public static com.zrlauncher.client.feature.Stopwatch stopwatch() {
		return STOPWATCH;
	}

	public static com.zrlauncher.client.waypoints.Waypoints waypoints() {
		return waypoints;
	}

	/** The waypoint key drops one where you stand. */
	private static void dropWaypoint(boolean down) {
		if (down && !waypointKeyWasDown) {
			com.zrlauncher.client.waypoints.Waypoint w = waypoints.add(platform, null);
			if (w != null) {
				com.zrlauncher.client.notice.Notices.post(w.name + " added", w.x + " " + w.y + " " + w.z);
			}
		}
		waypointKeyWasDown = down;
	}

	/** Where you last died this session ("X Y Z"), or null. */
	public static String lastDeath() {
		return DEATHS.lastDeath();
	}

	/** Every client tick (20 a second). */
	public static com.zrlauncher.client.feature.ScreenshotCopy screenshotCopy() {
		return screenshotCopy;
	}

	public static com.zrlauncher.client.packs.PackIcons packIcons() {
		return packIcons;
	}

	public static com.zrlauncher.client.packs.PackBrowser packs() {
		return packs;
	}

	public static com.zrlauncher.client.packs.PackBrowser shaderBrowser() {
		return shaderBrowser;
	}

	public static com.zrlauncher.client.packs.ShaderPacks shaders() {
		return shaders;
	}

	public static com.zrlauncher.client.together.Duel duel() {
		return duel;
	}

	private static final com.zrlauncher.client.controller.Controller CONTROLLER = new com.zrlauncher.client.controller.Controller();
	private static long lastFrame;

	public static com.zrlauncher.client.controller.Controller controller() {
		return CONTROLLER;
	}

	/** Each frame, before it's drawn (the game thread). */
	public static void frame(boolean screenOpen) {
		if (shaders != null) {
			shaders.frame();
		}
		com.zrlauncher.client.gfx.RenderWork.drain();
		long now = System.nanoTime();
		double seconds = lastFrame == 0 ? 0 : (now - lastFrame) / 1e9;
		lastFrame = now;
		if (platform == null || config == null || com.zrlauncher.client.replay.Replays.watching()) {
			return;
		}
		CONTROLLER.frame(platform, config.controller, seconds, screenOpen, platform.inWorld());
	}

	private static int lookPrefetchTicks;
	private static final java.util.Map<java.util.UUID, String> knownBuffer = new java.util.HashMap<java.util.UUID, String>();

	public static void tick(boolean screenOpen) {
		com.zrlauncher.client.menu.ModsBench.tick(platform);
		if (Lang.follow() && hud != null) {
			// The widgets' names were worked out in the old language.
			hud = new Hud(config);
		}
		FreezeWatchdog.state(platform == null || platform.windowFocused(), platform != null && platform.inWorld(),
				platform == null ? "unknown" : platform.screenClassName());
		if (platform != null) com.zrlauncher.client.net.MeasuredPing.tick(platform);
		com.zrlauncher.client.feature.DynamicFps.tick(platform, screenOpen);
		com.zrlauncher.client.replay.Replays.tick(screenOpen);
		// F1 can skip the HUD render hook, including while a screen is open.
		Notices.ageWhileHidden();
		// Gameplay ticks are skipped outside a world and while watching a replay.
		if (features != null && (!platform.inWorld() || com.zrlauncher.client.replay.Replays.watching())) {
			features.stopZoom();
		}
		com.zrlauncher.client.servers.DisconnectedPage.tick(platform);
		PLAYTIME.tick(platform);
		if (launcherJoin != null) {
			launcherJoin.tick(platform);
		}
		if (com.zrlauncher.client.replay.Replays.watching()) {
			return;
		}
		if (social != null) {
			social.tick();
		}
		if (duel != null) {
			duel.tick();
		}
		if (lanAuto != null && config.lanAuto && !duel.hosting()) {
			lanAuto.tick();
		}
		if (config.hitColor != appliedHitColor && platform.hitColorWorks()) {
			appliedHitColor = config.hitColor;
			platform.setHitColor(config.hitColor);
		}
		if (voice != null) {
			voice.tick(config.voiceKey, screenOpen);
		}
		if (!platform.inWorld()) {
			com.zrlauncher.client.feature.TabBadge.reset();
			knownBuffer.clear();
		}
		if (platform.inWorld()) {
			// Looks of everyone on the server are fetched when the player list arrives, not when a name is first drawn.
			if (looks != null && ++lookPrefetchTicks >= 5) {
				lookPrefetchTicks = 0;
				looks.expect(platform.onlinePlayerIds());
				platform.knownPlayers(knownBuffer);
				looks.expectSlow(knownBuffer.keySet());
			}
			features.tick(screenOpen);
			stopEmoteWhenMoving();
			if (platform.hasFeatures()) {
				QUICK_MESSAGES.tick(platform, config.quickMessages, screenOpen);
			}
			if (DEATHS.tick(platform, config.deathNotice) && config.deathNotice) {
				waypoints.death(platform);
			}
			dropWaypoint(!screenOpen && platform.isKeyDown(config.waypointKey));
			if (config.durabilityWarning) {
				DURABILITY.tick(platform);
			}
			PICKUPS.tick(platform, screenOpen);
			com.zrlauncher.client.feature.InventorySort.tick(platform);
			AUTO_GG.tick(platform);
			AUTO_REPLIES.tick(platform);
			com.zrlauncher.client.servers.QuickJoin.tick(platform);
			STOPWATCH.tick(!screenOpen && platform.isKeyDown(config.stopwatchKey));
			LIGHT_OVERLAY.tick(platform, config, screenOpen);
		}
	}

	/** Before vanilla has processed its perspective key. */
	public static void beginCameraTick() {
		if (features != null) {
			features.beginCameraTick();
		}
	}

	/** After vanilla has processed its perspective key. */
	public static void finishCameraTick() {
		if (features != null) {
			features.finishCameraTick(platform.inWorld() && !com.zrlauncher.client.replay.Replays.watching());
		}
	}

	/** Walking, jumping or sneaking ends your emote. */
	private static void stopEmoteWhenMoving() {
		java.util.UUID me = platform.worldPlayerId();
		if (me != null && looks.cosmetics().playingFor(me) != null && platform.localMoving()) {
			looks.playEmote(null);
		}
	}

	/** A mouse button went down while playing (no screen open). */
	public static void mousePressed(int button) {
		hud.cps().click(button);
	}

	/** A key went down with no screen open; true if Zr used it. */
	public static boolean keyPressed(int key) {
		if (com.zrlauncher.client.replay.Replays.watching()) {
			if (key == Keys.MENU) {
				return com.zrlauncher.client.replay.Replays.key(Keys.ESCAPE);
			}
			return com.zrlauncher.client.replay.Replays.key(key);
		}
		if (key == Keys.MENU && platform.inWorld()) {
			platform.openPage(Menus.home());
			return true;
		}
		return paletteKey(key);
	}

	/** The search shortcut (Ctrl+K unless rebound) opens the command palette. */
	private static boolean paletteKey(int key) {
		if (key != Keys.SEARCH || config == null || !config.commandPalette || !platform.hasFeatures()) {
			return false;
		}
		com.zrlauncher.client.menu.CommandPalette.open();
		return true;
	}

	/**
	 * A key went down over one of Minecraft's own screens (not while typing);
	 * true if Zr used it. The menu key opens the Zr menu anywhere.
	 */
	public static boolean screenKeyPressed(int key) {
		if (key == Keys.MENU) {
			platform.openPage(Menus.home());
			return true;
		}
		return paletteKey(key);
	}

	/** A key in a chest or inventory screen (action: 0 release, 1 press, 2 repeat); true if Inventory Search used it. */
	public static boolean containerKey(int key, int action) {
		return platform != null && containerKey(key, action,
				platform.isKeyDown("key.keyboard.left.control") || platform.isKeyDown("key.keyboard.right.control"));
	}

	/** The same, with the Ctrl state given by the adapter. */
	public static boolean containerKey(int key, int action, boolean ctrl) {
		return config != null && com.zrlauncher.client.feature.InventorySearch.key(config, key, action, ctrl);
	}

	/** A key went down in a chest or inventory screen: Client Sort starts if it is its key. */
	public static void containerSort() {
		if (config != null && platform != null) {
			com.zrlauncher.client.feature.InventorySort.pressed(config, platform);
		}
	}

	/** A typed character in a chest or inventory screen; true if Inventory Search took it. */
	public static boolean containerChar(int codePoint) {
		return config != null && com.zrlauncher.client.feature.InventorySearch.typed(config, codePoint);
	}

	/** The page that replaces Minecraft's title screen. */
	public static Page titleMenu() {
		return new TitleMenu();
	}

	/** What the Zr button opens: the hub (Configure HUD, Mods, Replays, Friends...). */
	public static Page hub() {
		return Menus.hub();
	}

	/** The Zr button's label: with the number of unread chats and new features, if any. */
	public static String hubLabel() {
		int n = config == null ? 0 : Menus.badge();
		return n > 0 ? Lang.t("mods.zr") + (n > 9 ? "9+" : String.valueOf(n)) + ")" : "Zr";
	}

	/** The menu key: the HUD screen in a world, the Mods menu elsewhere. */
	public static Page zrMenu() {
		return Menus.home();
	}
}
