package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.WindowsCapsLock;
import com.zrlauncher.mod.CapsLockInput;
import com.zrlauncher.mod.Compat;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before each client tick: Zr reads its keys and applies toggles. */
@Mixin(Minecraft.class)
abstract class MinecraftTickMixin {
	@Inject(method = "tick", at = @At("RETURN"))
	private void zr$finishTick(CallbackInfo ci) {
		ZrClient.finishCameraTick();
		CapsLockInput.refresh();
	}

	@Inject(method = "stop", at = @At("HEAD"))
	private void zr$stopCapsLockHook(CallbackInfo ci) {
		WindowsCapsLock.shutdown();
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void zr$tick(CallbackInfo ci) {
		ZrClient.beginCameraTick();
		com.zrlauncher.client.feature.ArmorHider.tick(Minecraft.getInstance().player,
				Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.hurtTime);
		ZrClient.tick(Compat.screen() != null);
		com.zrlauncher.mod.GlassCtm.tick();
		com.zrlauncher.mod.ServerMenus.tick();
		com.zrlauncher.mod.HitboxSync.tick();
		com.zrlauncher.mod.ChunkBorderSync.tick();
		//#if MC >= 1.14
		com.zrlauncher.mod.CursorGuard.tick();
		//#endif
		com.zrlauncher.mod.DisconnectConfirm.tick();
		com.zrlauncher.mod.PanoramaHost.tick();
		//#if MC >= 1.13
		com.zrlauncher.mod.GlintTint.tick();
		//#endif
		//#if MC >= 1.13
		com.zrlauncher.mod.replay.ReplayRecording.tick();
		com.zrlauncher.mod.BadgeTexture.onTick();
		//#endif
		//#if MC >= 26.1
		com.zrlauncher.mod.ZrPacks.checkFontScale();
		//#else
		com.zrlauncher.mod.SmoothFont.checkScale();
		//#endif
	}
}
