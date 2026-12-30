package com.zrlauncher.client.menu;

import com.zrlauncher.client.Lang;
import com.zrlauncher.client.gfx.Gfx;
import com.zrlauncher.client.style.Style;

/** The proxy for server connections and Zr's own requests, a page of the Client category. */
final class ProxyPage implements MenuTab {
	private final AccountTab proxy = new AccountTab(true);
	private int x;
	private int w;

	@Override
	public String title() {
		return Lang.t("social.account_tab.proxy");
	}

	@Override
	public String hint() {
		return Lang.t("social.servers_and_zr_connect_through_it");
	}

	@Override
	public void build(Host host, int x, int top, int w, int bottom) {
		this.x = x;
		this.w = w;
		proxy.build(host, x, top, w, bottom);
	}

	@Override
	public void draw(Gfx g, Style s, int mx, int my) {
		proxy.draw(g, s, x, w);
	}
}
