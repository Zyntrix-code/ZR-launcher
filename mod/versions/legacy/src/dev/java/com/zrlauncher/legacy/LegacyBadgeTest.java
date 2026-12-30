package com.zrlauncher.legacy;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.feature.Badge;
import com.zrlauncher.client.menu.Menus;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.MinecraftClient;

/** Opt-in real clients using the actual looks service: no fabricated Zr presence or styles. */
final class LegacyBadgeTest {
    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "zr-badge-proof"); t.setDaemon(true); return t;
    });
    private static final boolean PEER = Boolean.getBoolean("zr.badge.peer");
    private static final Path PROOF = Paths.get(System.getProperty("zr.badge.proof"));
    private static final Path PORT = PROOF.resolve("1.8.9-lan-port.txt");
    private static final Path SCENE = PROOF.resolve("1.8.9-scene-ready");
    private static final String PREFIX = "1.8.9-" + (PEER ? "B" : "A");
    private static final UUID OTHER = UUID.nameUUIDFromBytes(("OfflinePlayer:" + (PEER ? "BadgeIce" : "BadgeLine")).getBytes(StandardCharsets.UTF_8));
    private LegacyBadgeTest() {}
    static boolean requested() { return "badge".equals(System.getProperty("zr.selftest")); }
    private static void run(Runnable action) { LegacyHooks.onNextFrame(action); }
    private static void later(int seconds, Runnable action) { TIMER.schedule(() -> run(action), seconds, TimeUnit.SECONDS); }
    private static void command(String command) { LegacyWorldTest.command(command); }
    private static void tab(boolean on) { LegacyWorldTest.setTab(on); }
    private static void camera(boolean front) { MinecraftClient.getInstance().options.perspective = front ? 2 : 0; }
    private static void log(String text) { ZrLegacy.LOG.info("badgeproof: " + text); }

    @SuppressWarnings("unchecked")

    // Solo scene (-Dzr.badge.solo=true -Dzr.badge.label=x): own name tag and player list in each style, no server.
    private static final UUID OTHER_SOLO = UUID.nameUUIDFromBytes(("OfflinePlayer:BadgeLine" + (true ? "" : "M")).getBytes(StandardCharsets.UTF_8));
    private static final String LABEL = System.getProperty("zr.badge.label", "run");
    private static void seed(int style) {
        try {
            java.lang.reflect.Field field = com.zrlauncher.client.looks.Looks.class.getDeclaredField("players");
            field.setAccessible(true);
            java.util.Map<UUID, com.zrlauncher.client.looks.Look> cache = (java.util.Map<UUID, com.zrlauncher.client.looks.Look>) field.get(ZrClient.looks());
            java.lang.reflect.Constructor<com.zrlauncher.client.looks.Look> ctor = com.zrlauncher.client.looks.Look.class.getDeclaredConstructor(
                String.class, boolean.class, String.class, java.util.List.class, boolean.class, long.class, java.util.Map.class, int.class);
            ctor.setAccessible(true);
            for (UUID who : new UUID[] {ZrClient.platform().worldPlayerId(), OTHER_SOLO}) cache.put(who, ctor.newInstance(null, false, null, java.util.Collections.emptyList(), true,
                System.currentTimeMillis() + 3600000L, java.util.Collections.emptyMap(), style));
        } catch (Exception e) { throw new RuntimeException(e); }
    }
    private static void soloStep(int step) {
        int style = step / 3, kind = step % 3;
        if (style >= Badge.STYLES.size()) { fov(70); log("DONE"); MinecraftClient.getInstance().scheduleStop(); return; }
        seed(style);
        later(1, () -> {
            seed(style);
            if (kind == 0) { tab(false); camera(true); fov(70); }
            if (kind == 1) { fov(30); }
            if (kind == 2) { fov(70); camera(false); tab(true); }
        });
        later(4, () -> { seed(style); soloShot("style" + style + "-" + new String[] {"normal", "close", "tab"}[kind]); });
        later(6, () -> soloStep(step + 1));
    }
    private static void fov(int degrees) { MinecraftClient.getInstance().options.fov = degrees; }
    private static void soloShot(String suffix) {
        MinecraftClient mc = MinecraftClient.getInstance();
        net.minecraft.client.util.ScreenshotUtils.saveScreenshot(PROOF.toFile(), "1.8.9-" + LABEL + "-" + suffix + ".png", mc.width, mc.height, mc.getFramebuffer());
        log("screenshot " + suffix);
    }

    private static void lanThenSteps() {
        if (!Boolean.getBoolean("zr.badge.lan")) { soloStep(0); return; }
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.getServer().setOnlineMode(false);
        String port = mc.getServer().getPort(net.minecraft.world.level.LevelInfo.GameMode.CREATIVE, true);
        try { Files.write(PORT, port.getBytes(StandardCharsets.UTF_8)); } catch (Exception e) { throw new RuntimeException(e); }
        waitSecond(0);
    }
    private static void waitSecond(int tries) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getNetworkHandler().getPlayerList().size() >= 2) { later(5, () -> soloStep(0)); }
        else if (tries < 240) later(1, () -> waitSecond(tries + 1));
        else throw new IllegalStateException("peer never joined");
    }
    private static void soloPeer() {
        later(10, () -> {
            MinecraftClient.getInstance().options.pauseOnLostFocus = false;
            try { ZrClient.platform().joinSaved("Badge proof", "127.0.0.1:" + new String(Files.readAllBytes(PORT), StandardCharsets.UTF_8).trim(), false); }
            catch (Exception e) { throw new RuntimeException(e); }
            later(150, () -> MinecraftClient.getInstance().scheduleStop());
        });
    }
    private static void solo() {
        later(10, () -> {
            MinecraftClient mc = MinecraftClient.getInstance(); mc.options.pauseOnLostFocus = false;
            ClientConfig c = ZrClient.config(); c.fancy = false; c.badgeNametags = true;
            c.badgeOthersOnly = false; c.badgeWhere = 0; c.ownNametag = true;
            LegacyWorldTest.createTestWorld(() -> {
                command("gamerule doDaylightCycle false"); command("scoreboard objectives add zr dummy"); command("scoreboard objectives setdisplay list zr"); command("time set 6000"); command("weather clear");
                command("tp BadgeIce 0.5 120 0.5 0 20");
                later(3, () -> { command("fill -5 119 -5 5 119 9 stone"); command("tp BadgeIce 0.5 120 0.5 0 20"); });
                later(7, () -> lanThenSteps());
            });
        });
    }

    static void start() {
        if (Boolean.getBoolean("zr.badge.solo")) { if (PEER) soloPeer(); else solo(); return; }
        later(10, () -> {
            MinecraftClient mc = MinecraftClient.getInstance(); mc.options.pauseOnLostFocus = false;
            ClientConfig c = ZrClient.config(); c.fancy = false; c.badgeNametags = true;
            c.badgeOthersOnly = false; c.badgeWhere = 0; c.ownNametag = true;
            if (PEER) {
                try { ZrClient.platform().joinSaved("Badge proof", "127.0.0.1:" + new String(Files.readAllBytes(PORT), StandardCharsets.UTF_8).trim(), false); }
                catch (Exception e) { throw new RuntimeException(e); }
                waitPeer(0);
            } else { LegacyWorldTest.createTestWorld(LegacyBadgeTest::hostScene); }
        });
    }

    private static void hostScene() {
        command("gamerule doDaylightCycle false"); command("time set 6000"); command("weather clear");
        command("tp BadgeIce 0.5 120 0.5 0 20");
        later(3, () -> {
            command("fill -5 119 -5 5 119 9 stone");
            command("tp BadgeIce 0.5 120 0.5 0 20");
        });
        command("scoreboard objectives add zr dummy"); command("scoreboard objectives setdisplay list zr");
        camera(true);
        // Compare the same default badge, camera and GUI scale as the before run.
        later(14, () -> { tab(true); });
        later(17, () -> shot("after-tab"));
        later(18, () -> tab(false));
        later(21, () -> shot("after-nametag"));
        later(22, () -> ZrClient.looks().wearBadgeStyle(1));
        later(25, () -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.getServer().setOnlineMode(false);
            String port = mc.getServer().getPort(net.minecraft.world.level.LevelInfo.GameMode.CREATIVE, true);
            try { Files.write(PORT, port.getBytes(StandardCharsets.UTF_8)); } catch (Exception e) { throw new RuntimeException(e); }
            log("LAN ready " + port);
            camera(false);
            waitWearers(0);
        });
    }

    private static void waitPeer(int tries) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != null && mc.player != null) { ZrClient.looks().wearBadgeStyle(2); waitWearers(0); }
        else if (tries < 180) later(1, () -> waitPeer(tries + 1));
        else throw new IllegalStateException("peer never joined");
    }

    private static void waitWearers(int tries) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean present = mc.world != null && mc.player != null && mc.getNetworkHandler().getPlayerList().size() >= 2;
        int other = ZrClient.looks().badgeStyle(OTHER);
        boolean zr = ZrClient.looks().isZr(OTHER);
        if (present && zr && other == (PEER ? 1 : 2) && (!PEER || Files.exists(SCENE))) {
            log("two real wearers: own=" + ZrClient.looks().badgeStyle(ZrClient.platform().worldPlayerId()) + ", other=" + other);
            if (!PEER) {
                command("gamemode creative BadgeIce"); command("gamemode creative BadgeLine");
                command("tp BadgeIce 0.5 120 0.5 0 -8"); command("tp BadgeLine 0.5 120 4.5 180 -8");
                command("effect BadgeIce clear"); command("effect BadgeLine clear");
                try { Files.write(SCENE, new byte[] {1}); } catch (Exception e) { throw new RuntimeException(e); }
            }
            later(5, () -> { camera(false); mc.setScreen(null); tab(true); });
            later(10, () -> shot("sees-other-tab"));
            later(11, () -> tab(false));
            later(15, () -> shot("sees-other-nametag"));
            later(17, () -> Menus.open("badgetags"));
            later(21, () -> shot("picker"));
            later(25, () -> { mc.setScreen(null); camera(true); });
            later(29, () -> shot("own-nametag"));
            later(38, () -> { log("DONE"); mc.scheduleStop(); });
        } else if (tries < 180) later(1, () -> waitWearers(tries + 1));
        else throw new IllegalStateException("wearer sync failed: present=" + present + ", zr=" + zr + ", other=" + other);
    }

    private static void shot(String suffix) {
        MinecraftClient mc = MinecraftClient.getInstance();
        net.minecraft.client.util.ScreenshotUtils.saveScreenshot(PROOF.toFile(), PREFIX + "-" + suffix + ".png", mc.width, mc.height, mc.getFramebuffer());
        log("screenshot " + PREFIX + "-" + suffix);
    }
}
