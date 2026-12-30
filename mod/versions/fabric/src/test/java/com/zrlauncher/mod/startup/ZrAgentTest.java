package com.zrlauncher.mod.startup;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ZrAgentTest {
	@Test
	void mixinWrapsOnlyWhereTheAgentIsVisible() {
		assertTrue(ZrAgent.canSeeReplay(getClass().getClassLoader()));
		assertFalse(ZrAgent.canSeeReplay(null));
		// A loader that cannot see the agent's classes (NeoForge's bootstrap module layer).
		assertFalse(ZrAgent.canSeeReplay(new ClassLoader(null) {}));
	}
}
