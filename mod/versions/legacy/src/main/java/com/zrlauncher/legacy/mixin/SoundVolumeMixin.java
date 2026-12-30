package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.SoundRules;
import net.minecraft.client.sound.AbstractSoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sound Changer: single sounds play at the volume the player set for them. */
@Mixin(AbstractSoundInstance.class)
abstract class SoundVolumeMixin {
	@Inject(method = "getVolume", at = @At("RETURN"), cancellable = true)
	private void zr$volume(CallbackInfoReturnable<Float> cir) {
		com.zrlauncher.client.config.ClientConfig c = ZrClient.config();
		if (c == null || !c.soundChanger) {
			return;
		}
		float factor = SoundRules.factor(c, ((AbstractSoundInstance) (Object) this).getIdentifier().getPath());
		if (factor != 1f) {
			cir.setReturnValue(cir.getReturnValueF() * factor);
		}
	}
}
