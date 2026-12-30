//#if MC < 1.12
package com.zrlauncher.legacy.mixin;

import net.minecraft.advancement.Achievement;
import net.minecraft.client.gui.AchievementNotification;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether Minecraft's achievement pop-up is showing, so Zr's go below it. */
@Mixin(AchievementNotification.class)
public interface AchievementNotificationAccess {
	@Accessor("achievement")
	Achievement zr$achievement();

	@Accessor("time")
	long zr$time();

	@Accessor("permanent")
	boolean zr$permanent();
}
//#endif
