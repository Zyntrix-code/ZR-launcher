package com.zrlauncher.legacy.replay;

/** What the replay keeps on each connection (added by ClientConnectionReplayMixin). */
public interface LegacyReplayConnection {
	/** This connection plays a replay back (never recorded). */
	void zr$markReplay();

	/** Replaced by a fresh connection (jumping back): its closing is quiet. */
	void zr$retire();

	/** Start recording this already-logged-in connection (null stops). */
	void zr$attach(com.zrlauncher.client.replay.Recorder.Take take);
}
