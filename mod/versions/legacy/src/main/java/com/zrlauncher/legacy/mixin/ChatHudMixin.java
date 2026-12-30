package com.zrlauncher.legacy.mixin;

import com.zrlauncher.legacy.LegacyHooks;
import com.zrlauncher.legacy.LegacyStampedLine;
import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.feature.ChatCopy;
import com.zrlauncher.client.feature.ChatStampWidth;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.Texts;
import net.minecraft.text.LiteralText;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.zrlauncher.client.Lang;
import com.zrlauncher.client.feature.PersistentChat;
/** Chat timestamps, repeated lines stacked, mentions of you marked, and Auto GG. */
@Mixin(ChatHud.class)
abstract class ChatHudMixin implements PersistentChat.Hud {
	/** Lines (and display lines) put into the chat from the saved log: the history limit does not count them. */
	@Unique
	private int zr$loadedLines;

	/** True while saved lines are put into the chat (the history limit is lifted for that). */
	@Unique
	private boolean zr$loading;

	@Unique
	private static final int ZR_PAGE = 200;

	@Shadow
	@Final
	private java.util.List<net.minecraft.client.gui.hud.ChatHudLine> visibleMessages;

	@Shadow
	private int scrolledLines;

	@Shadow
	private boolean hasUnreadNewMessages;

	@Shadow
	public int getVisibleLineCount() {
		return 0;
	}

	/**
	 * One slice of putting the saved chat back (the disk was read in the background; at most one batch of
	 * lines per call). Each batch is older than the lines already in the chat, so it goes to the far end.
	 */
	@Unique
	private void zr$restore() {
		com.zrlauncher.client.feature.PersistentChat history = ZrClient.persistentChat();
		if (history == null || history.restoring() || zr$loading) return;
		final ChatHud chat = (ChatHud) (Object) this;
		int scroll = scrolledLines;
		boolean unread = hasUnreadNewMessages;
		int messagesBefore = messages.size();
		int linesBefore = visibleMessages.size();
		zr$loading = true;
		try {
			history.restoreStep(new com.zrlauncher.client.feature.PersistentChat.View() {
				public void message(String text, long time) {
					chat.addMessage(new net.minecraft.text.LiteralText(com.zrlauncher.client.feature.ChatArchiveText.toLegacy(text)));
				}
				public void sent(String text, int index) {
					// Lines sent before the saved ones arrived are newer: the saved ones go in at the old end.
					java.util.List<String> recent = chat.getMessageHistory();
					recent.add(Math.min(index, recent.size()), text);
				}
			});
		} finally {
			zr$loading = false;
			java.util.Collections.rotate(messages, -(messages.size() - messagesBefore));
			java.util.Collections.rotate(visibleMessages, -(visibleMessages.size() - linesBefore));
			zr$loadedLines += visibleMessages.size() - linesBefore;
			scrolledLines = scroll;
			hasUnreadNewMessages = unread;
		}
	}

	/** Scrolled near the top of what is loaded: read the next older page from the log and put it above. */
	@Inject(method = "scroll", at = @At("RETURN"))
	private void zr$older(int amount, CallbackInfo ci) {
		com.zrlauncher.client.feature.PersistentChat history = ZrClient.persistentChat();
		if (amount <= 0 || history == null || zr$loading || history.restoring() || !history.hasOlder()
				|| visibleMessages.size() - scrolledLines > getVisibleLineCount() * 3) {
			return;
		}
		java.util.List<com.zrlauncher.client.feature.PersistentChat.Entry> page = history.olderMessages(ZR_PAGE);
		if (page.isEmpty()) return;
		final ChatHud chat = (ChatHud) (Object) this;
		int scroll = scrolledLines;
		boolean unread = hasUnreadNewMessages;
		int messagesBefore = messages.size();
		int linesBefore = visibleMessages.size();
		zr$loading = true;
		try {
			// Added the usual way, each at the front (oldest first), then the block moves to the far end.
			history.replay(page, new com.zrlauncher.client.feature.PersistentChat.View() {
				public void message(String text, long time) {
					chat.addMessage(new net.minecraft.text.LiteralText(com.zrlauncher.client.feature.ChatArchiveText.toLegacy(text)));
				}
				public void sent(String text, int index) {}
			});
			java.util.Collections.rotate(messages, -(messages.size() - messagesBefore));
			java.util.Collections.rotate(visibleMessages, -(visibleMessages.size() - linesBefore));
			zr$loadedLines += visibleMessages.size() - linesBefore;
		} finally {
			zr$loading = false;
			scrolledLines = scroll;
			hasUnreadNewMessages = unread;
		}
	}

	@Inject(method = "addToMessageHistory", at = @At("HEAD"))
	private void zr$sent(String text, CallbackInfo ci) {
		zr$restore();
		if (ZrClient.persistentChat() != null) ZrClient.persistentChat().sent(text);
	}

	@Shadow
	@Final
	private java.util.List<net.minecraft.client.gui.hud.ChatHudLine> messages;

	@Shadow
	public void reset() {}

	@Unique
	private final com.zrlauncher.client.feature.ChatStacker zr$stacker = new com.zrlauncher.client.feature.ChatStacker();

	@Unique private boolean zr$emojiWasOn = true;

	@WrapOperation(method = "addMessage(Lnet/minecraft/text/Text;IIZ)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/Texts;wrapLines(Lnet/minecraft/text/Text;ILnet/minecraft/client/font/TextRenderer;ZZ)Ljava/util/List;"))
	private List<Text> zr$layout(Text message, int width, TextRenderer font, boolean trimSpace, boolean colors,
			Operation<List<Text>> wrap) {
		List<Text> parts = message.getSiblings();
		Text stamp = parts.isEmpty() ? null : parts.get(0);
		ChatCopy.Data data = stamp == null ? null : ChatCopy.data(stamp.getStyle());
		if (data == null || !data.stamp) {
			return wrap.call(com.zrlauncher.legacy.LegacyEmotes.layout(message), width, font, trimSpace, colors);
		}
		ChatStampWidth.Measure measure = text -> font.getStringWidth(Texts.getRenderChatMessage(text, colors));
		int stampWidth = (int) measure.width(((LiteralText) stamp).getRawString());
		int slot = Math.max(stampWidth, ChatStampWidth.slot(ZrClient.config(), font, measure));
		if (slot >= width) {
			return wrap.call(com.zrlauncher.legacy.LegacyEmotes.layout(message), width, font, trimSpace, colors);
		}

		Text body = new LiteralText("");
		for (int i = 1; i < parts.size(); i++) body.append(parts.get(i).copy());
		List<Text> wrapped = wrap.call(com.zrlauncher.legacy.LegacyEmotes.layout(body), width - slot, font, trimSpace, colors);
		List<Text> lines = new ArrayList<Text>(wrapped.size());
		Text displayedStamp = new LiteralText(Texts.getRenderChatMessage(((LiteralText) stamp).getRawString(), colors))
				.setStyle(stamp.getStyle().deepCopy());
		for (int i = 0; i < wrapped.size(); i++) {
			lines.add(new LegacyStampedLine(i == 0 ? displayedStamp : null, wrapped.get(i), slot, i == 0 ? stampWidth : 0));
		}
		return lines;
	}

	@Inject(method = "render", at = @At("HEAD"))
	private void zr$emojiSetting(CallbackInfo ci) {
		com.zrlauncher.client.config.ClientConfig c = com.zrlauncher.client.ZrClient.config();
		boolean on = c != null && c.chatEmoji;
		// The visible lines are wrapped once, with the font of that moment: when the smooth font is
		// switched (or its widths change) they are wrapped again, or they run past the box.
		net.minecraft.client.font.TextRenderer font = net.minecraft.client.MinecraftClient.getInstance().textRenderer;
		float probe = font == null ? 0f : font.getStringWidth("The quick brown fox WMi. 0123456789 [:]"); // i18n-ignore
		boolean fontChanged = zr$fontSeen && probe != zr$fontProbe;
		zr$fontSeen = font != null;
		zr$fontProbe = probe;
		if (on != zr$emojiWasOn || fontChanged) { zr$emojiWasOn = on; reset(); }
	}

	/** The width of a probe string when the visible lines were last wrapped (0 before the first frame). */
	@Unique private float zr$fontProbe;
	@Unique private boolean zr$fontSeen;

	@Override
	public int zr$historyLimit(int limit) {
		com.zrlauncher.client.config.ClientConfig c = com.zrlauncher.client.ZrClient.config();
		return c == null ? limit : PersistentChat.historyLimit(limit,
				zr$loading, c.chatHistory, zr$loadedLines);
	}

	/** Hide the chat: none of its lines are drawn. */
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void zr$hide(CallbackInfo ci) {
		zr$restore();
		com.zrlauncher.client.config.ClientConfig c = com.zrlauncher.client.ZrClient.config();
		if (c != null && c.chatOff) {
			ci.cancel();
		}
	}

	/** Keep chat when leaving: the game clears the chat on disconnect; this lets it stay. */
	@Inject(method = {"clear()V", "clear(Z)V"}, at = @At("HEAD"), cancellable = true, require = 1)
	private void zr$keep(CallbackInfo ci) {
		com.zrlauncher.client.config.ClientConfig c = com.zrlauncher.client.ZrClient.config();
		if (c != null && c.chatKeep) {
			ci.cancel();
		}
	}

	@Inject(method = {"clear()V", "clear(Z)V"}, at = @At("RETURN"), require = 1)
	private void zr$resetHistoryAfterClear(CallbackInfo ci) {
		zr$loadedLines = 0;
		com.zrlauncher.client.feature.PersistentChat history = ZrClient.persistentChat();
		if (history != null) {
			history.resetAfterGameClear();
		}
	}

	/** Muted players and hidden words: the line never reaches the chat. */
	@Inject(method = "addMessage(Lnet/minecraft/text/Text;I)V", at = @At("HEAD"), cancellable = true)
	private void zr$mute(Text message, int id, CallbackInfo ci) {
		if (ZrClient.persistentChat() != null && ZrClient.persistentChat().restoring()) return;
		if (com.zrlauncher.client.ZrClient.chatHidden(message.asUnformattedString())) {
			ci.cancel();
		}
	}

	@ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;I)V", at = @At("HEAD"), argsOnly = true)
	private Text zr$chat(Text message) {
		com.zrlauncher.client.FreezeWatchdog.note("chat line, chars", // i18n-ignore: diagnostics
				 message.asUnformattedString().length());
		// Blank lines (a server clearing the chat) stay plain: no stack, timestamp, mention or archive entry.
		if (com.zrlauncher.client.feature.ChatStacker.isBlank(message.asUnformattedString())) {
			zr$stacker.reset();
			return message;
		}
		if (ZrClient.persistentChat() != null) {
			if (ZrClient.persistentChat().restoring()) {
				return LegacyHooks.restoredChat(message, ZrClient.persistentChat().restoringTime());
			}
			if (!ZrClient.chatHidden(message.asUnformattedString())) {
				ZrClient.persistentChat().message(com.zrlauncher.client.feature.ChatArchiveText.toLegacy(message.asFormattedString()));
			}
		}
		com.zrlauncher.client.config.ClientConfig c = com.zrlauncher.client.ZrClient.config();
		String source = message.asUnformattedString();
		Text base = message;
		if (c != null && c.chatStack) {
			int count = zr$stacker.next(message.asUnformattedString(), c);
			if (count > 1 && !messages.isEmpty()) {
				// The newest message is first: replace it with a counted copy.
				messages.remove(0);
				reset();
				base = message.copy().append(new net.minecraft.text.LiteralText("§7 (x" + count + ")"));
			}
		} else {
			zr$stacker.reset();
		}
		return LegacyHooks.chat(base, source);
	}
}
