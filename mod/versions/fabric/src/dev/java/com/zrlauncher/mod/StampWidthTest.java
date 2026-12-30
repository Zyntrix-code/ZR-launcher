package com.zrlauncher.mod;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.ChatStamp;
import java.util.Calendar;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

/** -Dzr.selftest=stampwidth: chat lines stamped 11:11, 08:58, 20:00, 19:19 with a fixed message column. */
final class StampWidthTest {
	private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "zr-stampwidth");
		t.setDaemon(true);
		return t;
	});
	private static final int[][] TIMES = {{11, 11, 11}, {8, 58, 58}, {20, 0, 0}, {22, 31, 15}, {22, 31, 57}, {1, 1, 1}};
	private static final String[] NAMES = {"after"};

	private StampWidthTest() {}

	static void start() {
		later(8, () -> WorldTest.createTestWorld(() -> {
			ZrClient.config().chatTimestamps = true;
			ZrClient.config().chatCopy = true;
			ZrClient.config().chatStack = false;
			ZrClient.config().chatStamp12h = false;
			ZrClient.config().chatStampSeconds = true;
			ZrClient.config().chatStampAmPm = false;
			ZrClient.config().chatStampBrackets = true;
			ZrClient.config().fancy = Boolean.parseBoolean(System.getProperty("zr.stampwidth.fancy", "true"));
			com.zrlauncher.client.gfx.Draw.fancy = ZrClient.config().fancy;
			//#if MC >= 26.1
			ZrPacks.setSmoothFont(ZrClient.config().fancy);
			//#else
			SmoothFont.changed();
			//#endif
			for (int i = 0; i < NAMES.length; i++) {
				int mode = i;
				later(4 + i * 6, () -> scene(mode));
			}
			later(4 + NAMES.length * 6 + 2, () -> Minecraft.getInstance().stop());
		}));
	}

	private static void later(int seconds, Runnable action) {
		TIMER.schedule(() -> Minecraft.getInstance().execute(action), seconds, TimeUnit.SECONDS);
	}

	private static void scene(int mode) {
		Minecraft mc = Minecraft.getInstance();
		//#if MC >= 26.2
		net.minecraft.client.gui.components.ChatComponent chat = mc.gui.hud.getChat();
		//#else
		net.minecraft.client.gui.components.ChatComponent chat = mc.gui.getChat();
		//#endif
		chat.clearMessages(true);
		//#if MC >= 1.21.9
		Compat.setScreen(new ChatScreen("", false));
		//#else
		Compat.setScreen(new ChatScreen(""));
		//#endif
		String[] who = {"Steve", "Alex", "Notch", "Herobrine", "Dream", "Technoblade"};
		for (int i = 0; i < TIMES.length; i++) {
			Calendar cal = Calendar.getInstance();
			cal.set(Calendar.HOUR_OF_DAY, TIMES[i][0]);
			cal.set(Calendar.MINUTE, TIMES[i][1]);
			cal.set(Calendar.SECOND, TIMES[i][2]);
			ChatStamp.proofNow = cal.getTime();
			net.minecraft.network.chat.Component message = Compat.literal("§a| §r<" + who[i] + "> message number " + i
					+ (i == 2 ? " which is long enough to wrap onto a second chat line so the continuation can be checked" : ""));
			//#if MC >= 26.1
			chat.addClientSystemMessage(message);
			//#else
			chat.addMessage(message);
			//#endif
		}
		ChatStamp.proofNow = null;
		later(3, () -> {
			WorldTest.shot("stampwidth-" + NAMES[mode]);
			ZrMod.LOG.info("stampwidth: shot {}", NAMES[mode]);
		});
	}
}
