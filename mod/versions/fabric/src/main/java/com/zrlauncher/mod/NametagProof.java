package com.zrlauncher.mod;

import com.zrlauncher.client.ZrClient;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;

import com.zrlauncher.client.Lang;
/** Opt-in, two real clients on an offline local server; commands come from a private test file. */
final class NametagProof {
 private NametagProof() {}
 static void start() {
  Executors.newSingleThreadScheduledExecutor(r -> {
   Thread t = new Thread(r, "zr-nametag-proof"); t.setDaemon(true); return t;
  }).scheduleAtFixedRate(() -> Minecraft.getInstance().execute(() -> tick()), 1, 1, TimeUnit.SECONDS);
 }
 @SuppressWarnings("unchecked")
 private static void tick() {
  Minecraft mc = Minecraft.getInstance();
  if (mc.level == null || mc.player == null) return;
  try {
   // Offline accounts cannot check in to the production membership service. Seed only the two
   // known offline UUIDs in its normal cache; badge selection and rendering are production code.
   java.lang.reflect.Field field = com.zrlauncher.client.looks.Looks.class.getDeclaredField("players");
   field.setAccessible(true);
   java.util.Map<java.util.UUID, com.zrlauncher.client.looks.Look> cache =
    (java.util.Map<java.util.UUID, com.zrlauncher.client.looks.Look>) field.get(ZrClient.looks());
   java.lang.reflect.Constructor<com.zrlauncher.client.looks.Look> ctor =
    com.zrlauncher.client.looks.Look.class.getDeclaredConstructor(String.class, boolean.class, String.class,
      java.util.List.class, boolean.class, long.class);
   ctor.setAccessible(true);
   for (String name : new String[]{"ZrDev", "ZrDev2"}) { // i18n-ignore
    java.util.UUID id = java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8)); // i18n-ignore
    cache.put(id, ctor.newInstance(null, false, null, java.util.Collections.emptyList(), true, System.currentTimeMillis()));
   }
   mc.options.pauseOnLostFocus = false;
   Compat.setScreen(null);
   java.nio.file.Path commands = Paths.get(System.getProperty("zr.proof.commands"));
   if (!Files.exists(commands)) return;
   String command = new String(Files.readAllBytes(commands), java.nio.charset.StandardCharsets.UTF_8).trim();
   Files.delete(commands);
   ZrClient.config().freelookEnabled = true;
   ZrClient.config().badgeNametags = true;
   ZrClient.config().ownNametag = false;
   if (command.equals("normal")) {
    ZrClient.features().simulate(false, false);
    ZrClient.platform().setThirdPerson(false);
   } else if (command.equals("freelook")) {
    ZrClient.features().simulate(false, true);
   } else if (command.equals("rotate")) {
    ZrClient.features().turn(600, 0);
   } else if (command.equals("shot")) {
    WorldTest.shot("nametag-proof");
    System.out.println("nametag-proof: player=" + mc.player.getUUID() + " freelook=" + ZrClient.features().freelook()
     + " cameraYaw=" + ZrClient.features().lookYaw() + " body=" + Compat.yRot(mc.player));
   }
   System.out.println("nametag-proof: " + command);
  } catch (Exception e) { e.printStackTrace(); }
 }
}
