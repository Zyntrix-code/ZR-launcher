package com.zrlauncher.client.menu;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.Keys;
import com.zrlauncher.client.gfx.Draw;
import com.zrlauncher.client.gfx.BrandMark;
import com.zrlauncher.client.gfx.Gfx;
import com.zrlauncher.client.social.Social;
import com.zrlauncher.client.style.Skin;
import com.zrlauncher.client.style.Style;
import com.zrlauncher.client.ui.Page;
import com.zrlauncher.client.ui.Widget;

import com.zrlauncher.client.Lang;
/**
 * What the one "Zr" button opens (title screen, pause menu): Configure HUD as the big tile, then Mods,
 * Replays and Friends with a line about each, and Presets, Accounts and Settings as small icon tiles. Right
 * Shift still goes straight to the HUD screen or the Mods menu.
 */
final class ZrHub extends Page {
	private static final int PANEL_W = 264;
	private static final int PAD = 12;
	private static final int HEADER_H = 26;
	private static final int HERO_H = 38;
	private static final int TILE_H = 32;
	private static final int SMALL_H = 40;
	private static final int GAP = 6;
	private static final int ICON = 16;

	private int px;
	private int py;
	private int bottom;

	/** Unread chat messages across friends. */
	static int unreadChat() {
		Social social = ZrClient.social();
		int n = 0;
		if (social != null && social.available()) {
			for (Social.Friend f : social.friends()) {
				n += f.unread;
			}
		}
		return n;
	}

	/** Features of this version nobody has opened yet. */
	static int newFeatures() {
		return ModCatalog.newCount();
	}

	/** The count shown on the Zr button: unread chat plus new features. */
	public static int badge() {
		return unreadChat() + newFeatures();
	}

	@Override
	protected void build() {
		int inner = PANEL_W - PAD * 2;
		px = (width - PANEL_W) / 2;
		py = Math.max(24, height / 5);
		int x = px + PAD;
		int y = py + HEADER_H;
		add(new Tile("hud", Lang.t("mods.configure_hud"), Lang.t("mods.move_resize_and_style_what_is_on_screen"), 0, true,
				() -> ZrClient.platform().openPage(new HudEditor()))).bounds(x, y, inner, HERO_H);
		y += HERO_H + GAP;
		int news = newFeatures();
		String modsLine = news > 0 ? Lang.t("mods.new_to_try", news) : Lang.t("mods.every_feature_and_its_settings");
		int half = (inner - GAP) / 2;
		boolean replays = com.zrlauncher.client.replay.Replays.canWatch();
		add(new Tile("mods", Lang.t("mods.mods"), modsLine, news, false,
				() -> ZrClient.platform().openPage(new ModsScreen(this)))).bounds(x, y, replays ? half : inner, TILE_H);
		if (replays) {
			add(new Tile("replay", Lang.t("mods.replays"), Lang.t("mods.watch_and_export_clips"), 0, false,
					() -> ZrClient.platform().openPage(Menus.page("replays")))).bounds(x + half + GAP, y, half, TILE_H);
		}
		y += TILE_H + GAP;
		int chat = unreadChat();
		add(new Tile("friends", Lang.t("mods.friends"), chat > 0 ? Lang.t("mods.unread", chat) : Lang.t("mods.chat_and_play_together"), chat, false,
				() -> ZrClient.platform().openPage(Menus.page("friends")))).bounds(x, y, inner, TILE_H);
		y += TILE_H + GAP;
		int third = (inner - GAP * 2) / 3;
		add(new Tile("palette", Lang.t("mods.presets"), null, 0, false,
				() -> ZrClient.platform().openPage(new Presets()))).bounds(x, y, third, SMALL_H);
		add(new Tile("account", Lang.t("mods.accounts"), null, 0, false,
				() -> ZrClient.platform().openPage(Menus.page("account")))).bounds(x + third + GAP, y, third, SMALL_H);
		add(new Tile("settings", Lang.t("mods.settings"), null, 0, false,
				() -> ZrClient.platform().openPage(Menus.settingsPage(this)))).bounds(x + (third + GAP) * 2, y, inner - (third + GAP) * 2, SMALL_H);
		y += SMALL_H + PAD;
		bottom = y;
	}

	@Override
	public boolean pausesGame() {
		return false;
	}

	@Override
	protected void drawBehind(Gfx g, Style s, int mx, int my) {
		Skin.panel(g, s, px, py, px + PANEL_W, bottom);
		BrandMark.draw(g, px + PAD, py + 6, 14);
		g.text("Zr", px + PAD + 19, py + 10, s.text, false);
		String version = ZrClient.platform().minecraftVersion();
		if (version != null) {
			g.text(version, px + PANEL_W - PAD - g.textWidth(version), py + 10, s.muted, false);
		}
	}

	/** One destination: an icon, its name, a line about it, and a count when something waits there. */
	private static final class Tile extends Widget {
		private final String icon;
		private final String title;
		private final String line;
		private final int count;
		private final boolean hero;
		private final Runnable action;

		Tile(String icon, String title, String line, int count, boolean hero, Runnable action) {
			this.icon = icon;
			this.title = title;
			this.line = line;
			this.count = count;
			this.hero = hero;
			this.action = action;
		}

		@Override
		protected void draw(Gfx g, Style s, int mx, int my, float dt) {
			if (hero) {
				Skin.primary(g, s, x, y, w, h, enabled, hover);
			} else {
				Skin.button(g, s, x, y, w, h, enabled, hover);
			}
			int main = hero ? s.onAccent : s.text;
			int quiet = hero ? Draw.alpha(s.onAccent, 0.8f) : s.muted;
			String path = "asset:icons/" + icon;
			if (line == null) {
				// Small tile: the icon above its name.
				g.texture(path, x + (w - ICON) / 2, y + 6, ICON, ICON, 0, 0, 64, 64, 64, 64);
				Draw.centered(g, Draw.fit(g, title, w - 6), x + w / 2, y + h - 13, main, false);
				return;
			}
			int pad = 8;
			g.texture(path, x + pad, y + (h - ICON) / 2, ICON, ICON, 0, 0, 64, 64, 64, 64);
			int textX = x + pad + ICON + 8;
			int room = x + w - textX - pad - (count > 0 ? 16 : 0);
			g.text(Draw.fit(g, title, room), textX, y + h / 2 - 9, main, false);
			g.text(Draw.fit(g, line, room), textX, y + h / 2 + 1, quiet, false);
			if (count > 0) {
				String n = count > 99 ? "99+" : String.valueOf(count);
				int bw = Math.max(12, g.textWidth(n) + 6);
				int bx = x + w - pad - bw;
				int by = y + (h - 12) / 2;
				Draw.round(g, bx, by, bx + bw, by + 12, 6, hero ? s.onAccent : s.accent);
				Draw.centered(g, n, bx + bw / 2, by + 2, hero ? s.accent : s.onAccent, false);
			}
		}

		@Override
		public boolean click(double mx, double my, int button) {
			if (!enabled || button != Keys.MOUSE_LEFT) {
				return false;
			}
			action.run();
			return true;
		}
	}
}
