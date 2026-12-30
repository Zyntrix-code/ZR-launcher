package com.zrlauncher.client.menu;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.Lang;
import com.zrlauncher.client.MenuKey;
import com.zrlauncher.client.SearchKey;
import com.zrlauncher.client.ui.KeyButton;
import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.style.Style;
import com.zrlauncher.client.ui.Label;

/**
 * The client's own settings, opened by the sidebar's Settings button: the Mods grid's tile size, how the menus look
 * (what the Menu Style card was), and the client's keys. Mods' settings stay on their cards.
 */
final class SettingsTab implements MenuTab {
	private static final int CARD_H = 66;
	private static final int GAP = 6;
	private static final int LINE = 12;

	@Override
	public String title() {
		return Lang.t("mods.settings");
	}

	@Override
	public String hint() {
		return Lang.t("mods.settings_hint");
	}

	@Override
	public void build(final Host host, int x, int top, int w, int bottom) {
		final ClientConfig c = ZrClient.config();
		Form f = new Form(host, x, top, w, bottom);

		f.section(Lang.t("mods.layout"));
		f.choice(Lang.t("mods.tile_size"), new String[] {Lang.t("mods.tile_small"), Lang.t("mods.tile_medium"), Lang.t("mods.tile_big")},
				() -> Math.max(0, Math.min(ClientConfig.TILE_BIG, c.modTileSize)), c::pickTileSize);

		f.section(Lang.t("mods.menu_style"));
		f.note(Lang.t("mods.how_minecrafts_menus_look_changes_apply"));
		f.gap(4);
		Style[] all = Style.ALL;
		int cardW = (f.w - GAP * (all.length - 1)) / all.length;
		int cardsTop = f.row(CARD_H + 6);
		for (int i = 0; i < all.length; i++) {
			final Style style = all[i];
			boolean chosen = style.id.equals(ZrClient.style().id);
			f.put(new StyleCard(style, chosen, () -> {
				c.style = style.id;
				ZrClient.saveConfig();
				host.rebuild();
			}), x + i * (cardW + GAP), cardsTop, cardW, CARD_H);
		}
		Style chosen = ZrClient.style();
		f.put(new Label(chosen.name, Label.Kind.ACCENT), x, f.row(LINE), f.w, LINE);
		f.put(new Label(Lang.t(chosen.description), Label.Kind.MUTED), x, f.row(LINE + 4), f.w, LINE);
		f.choice("Font", new String[] {"Pixel", "Inter", "ZR Bold"},
				() -> ZrClient.platform().fontMode(), mode -> {
			c.fancy = mode != 0;
			ZrClient.platform().setFont(mode);
		});
		f.toggle(Lang.t("mods.fancy"), Lang.t("mods.smooth_font_and_rounded_smooth_shapes"), () -> c.fancy, on -> {
			c.fancy = on;
			ZrClient.platform().setSmoothFont(on);
		});
		f.toggle(Lang.t("mods.smooth_edges"), Lang.t("mods.anti_aliased_letter_edges_off_every_pixel_of"), () -> c.fontAntialias, on -> {
			c.fontAntialias = on;
			ZrClient.platform().reloadFonts();
		});

		f.section("FPS Boost");
		f.note("Reduce game quality for smoother performance and higher FPS.");
		f.toggle("FPS Boost", "Enable lightweight performance settings.", () -> c.fpsBoost, on -> {
			c.fpsBoost = on;
			ZrClient.platform().applyFpsBoost(c.fpsBoost, c.fpsLowParticles, c.fpsFastGraphics);
		});
		f.toggle("Low Particles", "Reduce particle effects for better FPS.", () -> c.fpsLowParticles, on -> {
			c.fpsLowParticles = on;
			ZrClient.platform().applyFpsBoost(c.fpsBoost, c.fpsLowParticles, c.fpsFastGraphics);
		});
		f.toggle("Fast Graphics", "Prefer faster rendering over fancy effects.", () -> c.fpsFastGraphics, on -> {
			c.fpsFastGraphics = on;
			ZrClient.platform().applyFpsBoost(c.fpsBoost, c.fpsLowParticles, c.fpsFastGraphics);
		});

		f.section(Lang.t("mods.controls"));
		f.key(Lang.t("mods.menu_key"), Lang.t("mods.also_in_minecrafts_controls_under_zr_esc_restores"),
				Form.key(MenuKey::current, MenuKey::set));
		if (ZrClient.platform().hasFeatures()) {
			f.comboKey(Lang.t("mods.search_shortcut"), Lang.t("mods.search_shortcut_hint"), new KeyButton.Binding() {
				@Override public String get() { return SearchKey.current(); }
				@Override public void set(String k) { SearchKey.set(k); }
				@Override public boolean combo() { return true; }
				@Override public String reset() { return SearchKey.DEFAULT; }
			}, SearchKey::conflict);
			f.toggle(Lang.t("mods.command_palette"), Lang.t("mods.command_palette_hint"), () -> c.commandPalette, on -> c.commandPalette = on);
		}

		f.done();
	}
}
