package com.zrlauncher.mod.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The window's title names Zr, so the taskbar tells it from a plain Minecraft. */
@Mixin(Window.class)
abstract class WindowTitleMixin {
	//#if MC >= 1.15
	@ModifyVariable(method = "setTitle", at = @At("HEAD"), argsOnly = true, require = 0)
	private String zr$title(String title) {
		return System.getProperty("zr.launcher") != null && title != null && !title.contains("ZR")
				? title + " - ZR Launcher" : title;
	}
	//#endif
}
