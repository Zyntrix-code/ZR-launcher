package com.zrlauncher.mod.mixin;

import com.zrlauncher.mod.MenuKeyMapping;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the Zr menu key to Minecraft's key bindings before options.txt is read: Controls lists it and the file keeps it. */
@Mixin(Options.class)
abstract class OptionsKeyMixin {
	@Shadow
	@Mutable
	@Final
	public KeyMapping[] keyMappings;

	@Inject(method = "load", at = @At("HEAD"))
	private void zr$menuKey(CallbackInfo ci) {
		keyMappings = MenuKeyMapping.with(keyMappings);
	}
}
