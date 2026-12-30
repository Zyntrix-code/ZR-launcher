package com.zrlauncher.mod.mixin;

//#if MC >= 26.1
import com.zrlauncher.client.ZrClient;
import com.zrlauncher.mod.ZrPacks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * At startup the smooth font pack follows Fancy (which the launcher may
 * have just switched), before the first resource load, so no extra reload.
 */
@Mixin(Options.class)
abstract class OptionsPacksMixin {
	@Inject(method = "loadSelectedResourcePacks", at = @At("HEAD"))
	private void zr$followFancy(PackRepository repo, CallbackInfo ci) {
		if (ZrClient.config() == null) {
			return;
		}
		Options options = (Options) (Object) this;
		boolean on = ZrClient.config().fancy;
		if (options.resourcePacks.contains(ZrPacks.SMOOTH_FONT) == on) {
			return;
		}
		List<String> packs = new ArrayList<>(options.resourcePacks);
		if (on) {
			packs.add(ZrPacks.SMOOTH_FONT);
		} else {
			packs.remove(ZrPacks.SMOOTH_FONT);
		}
		options.resourcePacks = packs;
	}
}
//#endif
