package com.zrlauncher.legacy;

import com.zrlauncher.client.ZrClient;
import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Zr Client on old Minecraft (Legacy Fabric): starts the shared core. */
public final class ZrLegacy implements ClientModInitializer {
	public static final Logger LOG = LogManager.getLogger("Zr");
	static final LegacyPlatform PLATFORM = new LegacyPlatform();

	/** Drops GPU badge textures; called from the lifecycle mixin. */
	public static void releaseBadgeTextures() {
		LegacyTextures.releaseBadges();
	}

	@Override
	public void onInitializeClient() {
		ZrClient.init(PLATFORM);
		com.zrlauncher.client.feature.TitlePanorama.install(LegacyTitlePanorama.INSTANCE);
		com.zrlauncher.client.replay.Replays.backend(com.zrlauncher.legacy.replay.LegacyReplayPlayback.INSTANCE);
		//#if DEV_SCENES
		LegacySelfTest.maybeStart();
		//#endif
	}
}
