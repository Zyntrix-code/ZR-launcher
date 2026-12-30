package com.zrlauncher.client.menu;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.MenuAction;
import com.zrlauncher.client.gfx.Gfx;
import com.zrlauncher.client.style.NativeMenuButton;
import com.zrlauncher.client.style.Style;
import com.zrlauncher.client.ui.Button;
import com.zrlauncher.client.ui.Page;

import com.zrlauncher.client.Lang;
/** Zr's title screen, in place of Minecraft's. */
public final class TitleMenu extends Page {
	private static final int BUTTON_W = 200;
	private static final int BUTTON_H = 20;
	private static final int GAP = 4;

	@Override
	public boolean ownBackground() {
		return true;
	}

	@Override
	public boolean closeOnEscape() {
		return false;
	}

	@Override
	public boolean pausesGame() {
		return false;
	}

	private int buttonsTop() {
		return height / 4 + 48;
	}

	/** The game's own word for it in the player's language (these buttons stand in for its own). */
	private static String tr(String key, String english) {
		return ZrClient.platform().translate(key, english);
	}

	@Override
	protected void build() {
		int left = width / 2 - BUTTON_W / 2;
		int y = buttonsTop();
		add(new Button(tr("menu.singleplayer", "Singleplayer"), run(MenuAction.SINGLEPLAYER)).primary()).bounds(left, y, BUTTON_W, BUTTON_H);
		y += BUTTON_H + GAP;
		add(new Button(tr("menu.multiplayer", Lang.t("mods.multiplayer")), run(MenuAction.MULTIPLAYER))).bounds(left, y, BUTTON_W, BUTTON_H);
		y += BUTTON_H + GAP;
		add(new Button(tr("menu.online", Lang.t("mods.realms")), run(MenuAction.REALMS))).bounds(left, y, BUTTON_W, BUTTON_H);
		y += BUTTON_H + GAP * 3;
		int third = (BUTTON_W - GAP * 2) / 3;
		// Vanilla's spot: a square icon button just left of Options.
		add(new Button("", run(MenuAction.LANGUAGE)) {
			private final NativeMenuButton chrome = new NativeMenuButton();

			@Override
			protected void draw(Gfx g, Style s, int mx, int my, float dt) {
				boolean over = mx >= x && my >= y && mx < x + w && my < y + h;
				chrome.drawIcon(g, x, y, w, h, NativeMenuButton.Glyph.GLOBE, enabled, over);
			}
		}).bounds(left - BUTTON_H - GAP, y, BUTTON_H, BUTTON_H);
		add(new Button(tr("menu.options", Lang.t("mods.options")), run(MenuAction.OPTIONS))).bounds(left, y, third, BUTTON_H);
		add(new Button(ZrClient.hubLabel(), new Runnable() {
			@Override
			public void run() {
				ZrClient.platform().openPage(ZrClient.hub());
			}
		})).bounds(left + third + GAP, y, third, BUTTON_H);
		add(new Button(tr("menu.quit", Lang.t("mods.quit")), run(MenuAction.QUIT))).bounds(left + (third + GAP) * 2, y, BUTTON_W - (third + GAP) * 2, BUTTON_H);
	}

	/** A small button in the top-right corner, right edge at {@code right}. */
	private void corner(String label, MenuAction action, int right) {
		int w = 76;
		add(new Button(label, run(action))).bounds(right - w, 6, w, 16);
	}

	private static Runnable run(final MenuAction action) {
		return new Runnable() {
			@Override
			public void run() {
				ZrClient.platform().action(action);
			}
		};
	}

	@Override
	protected void drawBehind(Gfx g, Style s, int mx, int my) {
		TitleBranding.draw(g, width, height);
	}

	@Override
	protected void drawAbove(Gfx g, Style s, int mx, int my) {
		int y = height - 12;
		g.text("Zr Client", 6, y, s.muted, true);
		String who = ZrClient.platform().playerName();
		g.text(who, width - 6 - g.textWidth(who), y, s.muted, true);
	}
}
