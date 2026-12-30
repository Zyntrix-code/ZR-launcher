package com.zrlauncher.mod;

/** Where a dropped item is and how far it's turned over, carried on its render state for item physics (1.21.2+; older versions keep this per frame in the renderer). */
public interface ItemPhysicsState {
	/** Swimming or in lava: the game's own bobbing. */
	int FLOATING = 0;
	/** Resting on a block: lies flat. */
	int ON_GROUND = 1;
	/** Falling or thrown: tumbles. */
	int IN_AIR = 2;

	int zr$place();

	void zr$setPlace(int place);

	/** How far the item is turned over (radians, around its sideways axis). */
	float zr$tilt();

	void zr$setTilt(float tilt);

	/** How far it's lifted onto what it rests in (the top of thin snow, which has no height to stand on). */
	float zr$lift();

	void zr$setLift(float lift);

	/** The tilt a dropped item carries from frame to frame (on the item entity itself), and whether a server holds it in the air. */
	interface Motion extends com.zrlauncher.client.items.HeldItem.Track {
		float zr$tilt();

		/** When the tilt was last moved on (System.nanoTime), 0 before the first time. */
		long zr$tiltAt();

		void zr$setTilt(float tilt, long at);
	}
}
