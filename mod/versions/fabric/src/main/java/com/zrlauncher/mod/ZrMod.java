package com.zrlauncher.mod;

import com.zrlauncher.client.ZrClient;
import net.fabricmc.api.ClientModInitializer;
//#if MC >= 1.18
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//#else
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
//#endif

/** Zr Client for Minecraft 26.3: starts the shared core on this version. */
public final class ZrMod implements ClientModInitializer {
	public static final String ID = "zr";
	//#if MC >= 1.18
	public static final Logger LOG = LoggerFactory.getLogger("Zr");
	//#else
	public static final Logger LOG = LogManager.getLogger("Zr");
	//#endif

	@Override
	public void onInitializeClient() {
		ZrClient.init(new FabricPlatform());
		com.zrlauncher.client.feature.TitlePanorama.install(TitlePanoramaTextures.INSTANCE);
		com.zrlauncher.mod.svc.Greeter.listenToFabricApi();
		//#if MC >= 1.13
		com.zrlauncher.client.replay.Replays.backend(com.zrlauncher.mod.replay.ReplayPlayback.INSTANCE);
		//#endif
		//#if DEV_SCENES
		SelfTest.maybeStart();
		//#endif
	}
}
