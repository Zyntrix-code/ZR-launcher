package com.zrlauncher.client.hud;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.config.ChatFilter;
import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.feature.ChatLog;
import com.zrlauncher.client.gfx.Draw;
import com.zrlauncher.client.gfx.Gfx;
import com.zrlauncher.client.style.Style;
import java.util.ArrayList;
import java.util.List;

import com.zrlauncher.client.Lang;
/**
 * A second chat on screen: the newest lines that match one of your saved filters (a name from
 * Chat history, say "Trades" with the words "buy, sell"), always visible, whatever else is
 * going on in the main chat.
 */
final class ChatFeed extends HudWidget {
	private static final int LINES = 6;
	private static final int LINE = 11;
	private static final int PAD = 4;
	private static final int WIDTH = 230;
	/** The lines are looked up again at most this often (milliseconds). */
	private static final long REFRESH_MS = 500;

	private List<ChatLog.Line> shown = new ArrayList<ChatLog.Line>();
	private long checkedAt;
	private long seen = -1;
	private String seenFilter = "";

	ChatFeed() {
		super("chatfeed", Lang.t("hud.filtered_chat"), Lang.t("hud.a_second_chat_the_newest_lines_that_match_a"), false, Column.LEFT);
	}

	private static ChatFilter filter() {
		ClientConfig c = ZrClient.config();
		if (c == null) {
			return null;
		}
		for (ChatFilter f : c.chatFilters) {
			if (f.name.equals(c.chatFeedFilter)) {
				return f;
			}
		}
		return null;
	}

	@Override
	public Object content(boolean preview) {
		// Redrawn whenever a line arrives or the filter changes; the lines themselves are cheap.
		ChatFilter f = filter();
		return preview ? "preview" : ZrClient.chatLog().added() + "|" + (f == null ? "" : f.name + f.words);
	}

	@Override
	public int width(Gfx g) {
		return WIDTH;
	}

	@Override
	public int height() {
		return PAD + LINES * LINE;
	}

	private void refresh() {
		long now = System.currentTimeMillis();
		ChatFilter f = filter();
		String key = f == null ? "" : f.name + "|" + f.words;
		long added = ZrClient.chatLog().added();
		if (added == seen && key.equals(seenFilter) && now - checkedAt < REFRESH_MS) {
			return;
		}
		checkedAt = now;
		seen = added;
		seenFilter = key;
		shown = f == null ? new ArrayList<ChatLog.Line>() : ZrClient.chatLog().search(f, LINES);
	}

	@Override
	public void render(Gfx g, Style s, boolean preview) {
		refresh();
		List<String> rows = new ArrayList<String>();
		if (filter() == null) {
			if (!preview) {
				return;
			}
			rows.add(Lang.t("hud.pick_a_filter_in_chat_history"));
		} else if (shown.isEmpty()) {
			if (!preview) {
				return;
			}
			rows.add(Lang.t("hud.lines_that_match_show_here", filter().name));
		} else {
			// Newest at the bottom, like a chat.
			for (int i = shown.size() - 1; i >= 0; i--) {
				rows.add(shown.get(i).text);
			}
		}
		panel(g, s, 0, 0, WIDTH, PAD + rows.size() * LINE);
		int y = PAD / 2 + 1;
		for (String row : rows) {
			g.text(Draw.fit(g, row, WIDTH - PAD * 2), PAD, y, text(), shadow());
			y += LINE;
		}
	}
}
