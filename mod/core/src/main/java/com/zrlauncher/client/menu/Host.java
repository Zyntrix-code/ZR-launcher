package com.zrlauncher.client.menu;

import com.zrlauncher.client.ui.KeyButton;
import com.zrlauncher.client.ui.Scroll;
import com.zrlauncher.client.ui.Widget;

/** Where a tab's widgets go: the Zr menu. */
interface Host {
	Widget add(Widget w);

	/** The page this tab is shown on (a sub-page's Back returns to it); null when unknown. */
	default com.zrlauncher.client.ui.Page page() { return null; }

	/** Lay the whole menu out again (keeps each tab's scroll position). */
	void rebuild();

	/** A key button that should catch the next key press. */
	default void listenKeys(KeyButton button) {}

	/** A scrolling box for this tab's content (one per tab; it remembers where it was). */
	default Scroll scroll(int x0, int y0, int x1, int y1) {
		return new Scroll(x0, y0, x1, y1, 0);
	}
}
