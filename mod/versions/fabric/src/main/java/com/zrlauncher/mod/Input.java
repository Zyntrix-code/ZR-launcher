package com.zrlauncher.mod;

import com.zrlauncher.client.Keys;
import com.zrlauncher.client.MenuKey;

/**
 * 26.3 reads input through SDL, so its mouse buttons (left = 1) and keys
 * (SDL scancodes) differ from the core's GLFW-style codes. Everything
 * coming from the game goes through here.
 */
public final class Input {
	/** Not a code the core knows. */
	public static final int UNKNOWN = -1;

	private Input() {}

	public static int mouse(int button) {
		switch (button) {
			case com.zrlauncher.mod.compat.KeyCodes.MOUSE_LEFT:
				return Keys.MOUSE_LEFT;
			case com.zrlauncher.mod.compat.KeyCodes.MOUSE_RIGHT:
				return Keys.MOUSE_RIGHT;
			default:
				return UNKNOWN;
		}
	}

	public static int key(int key) {
		String keyName = Compat.keyName(key);
		if (MenuKey.matches(keyName)) {
			return Keys.MENU;
		}
		if (com.zrlauncher.client.SearchKey.pressed(keyName)) {
			return Keys.SEARCH;
		}
		switch (key) {
			case com.zrlauncher.mod.compat.KeyCodes.ESCAPE:
				return Keys.ESCAPE;
			case com.zrlauncher.mod.compat.KeyCodes.ENTER:
				return Keys.ENTER;
			case com.zrlauncher.mod.compat.KeyCodes.BACKSPACE:
				return Keys.BACKSPACE;
			case com.zrlauncher.mod.compat.KeyCodes.TAB:
				return Keys.TAB;
			case com.zrlauncher.mod.compat.KeyCodes.V:
				return Keys.V;
			case com.zrlauncher.mod.compat.KeyCodes.A:
				return Keys.A;
			case com.zrlauncher.mod.compat.KeyCodes.F:
				return Keys.F;
			case com.zrlauncher.mod.compat.KeyCodes.C:
				return Keys.C;
			case com.zrlauncher.mod.compat.KeyCodes.X:
				return Keys.X;
			case com.zrlauncher.mod.compat.KeyCodes.DELETE:
				return Keys.DELETE;
			case com.zrlauncher.mod.compat.KeyCodes.HOME:
				return Keys.HOME;
			case com.zrlauncher.mod.compat.KeyCodes.END:
				return Keys.END;
			// The replay's controls.
			case com.zrlauncher.mod.compat.KeyCodes.P:
				return Keys.P;
			case com.zrlauncher.mod.compat.KeyCodes.K:
				return Keys.K;
			case com.zrlauncher.mod.compat.KeyCodes.LEFT:
				return Keys.LEFT;
			case com.zrlauncher.mod.compat.KeyCodes.RIGHT:
				return Keys.RIGHT;
			case com.zrlauncher.mod.compat.KeyCodes.UP:
				return Keys.UP;
			case com.zrlauncher.mod.compat.KeyCodes.DOWN:
				return Keys.DOWN;
			default:
				return UNKNOWN;
		}
	}
}
