package com.zrlauncher.client.ui;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.Keys;
import com.zrlauncher.client.gfx.Draw;
import com.zrlauncher.client.gfx.Gfx;
import com.zrlauncher.client.style.Skin;
import com.zrlauncher.client.style.Style;

import com.zrlauncher.client.Lang;
/**
 * Shows a key binding; click it, then press a key or a mouse button to
 * change it (Escape clears it, like Minecraft's controls). The page
 * forwards the next key press.
 */
public class KeyButton extends Widget {
	/** Reads and writes the binding (a Minecraft key name). */
	public interface Binding {
		String get();

		void set(String key);

		/** True for a combo binding (modifiers + key, see {@code SearchKey}): Esc cancels, Backspace resets it. */
		default boolean combo() {
			return false;
		}

		/** What a combo binding resets to. */
		default String reset() {
			return UNBOUND;
		}
	}

	public static final String UNBOUND = "key.keyboard.unknown";

	private final Binding binding;
	private boolean listening;
	/** Shown before the key ("Push to talk: V"), or null. */
	private String prefix;

	public KeyButton(Binding binding) {
		this.binding = binding;
	}

	/** Say what the key does on the button itself. */
	public KeyButton prefix(String text) {
		prefix = text;
		return this;
	}

	public boolean listening() {
		return listening;
	}

	@Override
	protected void draw(Gfx g, Style s, int mx, int my, float dt) {
		if (listening) {
			Skin.primary(g, s, x, y, w, h, true, 1f);
			Draw.centered(g, Draw.fitCentered(g, Lang.t(binding.combo() ? "mods.press_a_combo_esc_cancels" : "mods.press_a_key_esc_none"), w - 6, x + w / 2, y + (h - 8) / 2), x + w / 2, y + (h - 8) / 2,
					s.onAccent, false);
			return;
		}
		Skin.button(g, s, x, y, w, h, enabled, hover);
		String key = binding.get();
		if (binding.combo()) {
			Draw.centered(g, Draw.fitCentered(g, com.zrlauncher.client.SearchKey.label(key), w - 6, x + w / 2, y + (h - 8) / 2), x + w / 2,
					y + (h - 8) / 2, s.text, true);
			return;
		}
		String label = key == null || UNBOUND.equals(key) ? "None" : ZrClient.platform().keyLabel(key);
		if (prefix != null) {
			label = prefix + label;
		}
		Draw.centered(g, Draw.fitCentered(g, label, w - 6, x + w / 2, y + (h - 8) / 2), x + w / 2, y + (h - 8) / 2, s.text, true);
	}

	/**
	 * Left click starts listening (and, while listening, cancels). While
	 * listening, any other mouse button becomes the binding (Mouse 4 and 5
	 * are popular for zoom).
	 */
	@Override
	public boolean click(double mx, double my, int button) {
		if (!enabled) {
			return false;
		}
		if (listening && button != Keys.MOUSE_LEFT && binding.combo()) {
			listening = false;
			return true;
		}
		if (listening && button != Keys.MOUSE_LEFT) {
			listening = false;
			binding.set(Keys.mouseName(button));
			ZrClient.saveConfig();
			return true;
		}
		if (button != Keys.MOUSE_LEFT) {
			return false;
		}
		listening = !listening;
		return true;
	}

	/** Take a key press while listening; true if used. Escape (or Backspace) clears it, like Minecraft's controls. */
	public boolean keyPressed(int key, int nativeKey) {
		if (!listening) {
			return false;
		}
		if (binding.combo()) {
			String name = ZrClient.platform().keyName(nativeKey);
			if (com.zrlauncher.client.SearchKey.isModifier(name)) {
				return true; // still choosing the modifiers: wait for the key itself
			}
			listening = false;
			if (key == Keys.ESCAPE) {
				return true; // cancel, keep the old combo
			}
			String combo = key == Keys.BACKSPACE ? binding.reset() : com.zrlauncher.client.SearchKey.fromHeld(name);
			if (com.zrlauncher.client.SearchKey.allowed(combo)) {
				binding.set(combo);
				ZrClient.saveConfig();
			}
			return true;
		}
		listening = false;
		if (key == Keys.ESCAPE || key == Keys.BACKSPACE) {
			binding.set(UNBOUND);
		} else {
			binding.set(ZrClient.platform().keyName(nativeKey));
		}
		ZrClient.saveConfig();
		return true;
	}
}
