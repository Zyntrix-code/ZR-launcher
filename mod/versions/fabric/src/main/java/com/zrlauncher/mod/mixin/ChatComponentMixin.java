package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.config.ClientConfig;
import com.zrlauncher.client.feature.PersistentChat;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.ChatComponent;
//#if MC >= 26.1
import net.minecraft.client.multiplayer.chat.GuiMessage;
//#else
import net.minecraft.client.GuiMessage;
//#endif
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.zrlauncher.client.Lang;
/** Chat timestamps, repeated lines stacked as "(x3)", mentions of you marked, and a longer history. */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin implements PersistentChat.Hud {
	/** Text width in GUI pixels, fractions included where the game keeps them (a proportional font's digits are not whole pixels). */
	@Unique
	private static com.zrlauncher.client.feature.ChatStampWidth.Measure zr$measure(net.minecraft.client.gui.Font font) {
		//#if MC >= 1.16
		return text -> font.getSplitter().stringWidth(text);
		//#else
		return font::width;
		//#endif
	}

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
	private List<?> trimmedMessages;

	@Shadow
	private int chatScrollbarPos;

	@Shadow
	private boolean newMessageSinceScroll;

	@Shadow
	public int getLinesPerPage() {
		return 0;
	}

	@Unique
	private void zr$add(Component text) {
		final ChatComponent chat = (ChatComponent) (Object) this;
		//#if MC >= 26.1
		chat.addClientSystemMessage(text);
		//#else
		chat.addMessage(text);
		//#endif
	}

	/**
	 * One slice of putting the saved chat back (the disk was read in the background; at most one batch of
	 * lines per call). Each batch is older than the lines already in the chat, so it goes to the far end.
	 */
	@Unique
	private void zr$restore() {
		com.zrlauncher.client.feature.PersistentChat history = ZrClient.persistentChat();
		if (history == null || history.restoring() || zr$loading) return;
		final ChatComponent chat = (ChatComponent) (Object) this;
		int scroll = chatScrollbarPos;
		boolean unread = newMessageSinceScroll;
		int messagesBefore = allMessages.size();
		int linesBefore = trimmedMessages.size();
		zr$loading = true;
		try {
			history.restoreStep(new com.zrlauncher.client.feature.PersistentChat.View() {
				public void message(String text, long time) {
					zr$add(com.zrlauncher.mod.ChatHistoryText.decode(text));
				}
				public void sent(String text, int index) {
					// Populate up-arrow history directly: newer games also write command history
					// from addRecentChat, which must not run while restoring. Lines sent before the saved
					// ones arrived are newer, so the saved ones go in at the old end.
					java.util.List<String> recent = chat.getRecentChat();
					recent.add(Math.min(index, recent.size()), text);
				}
			});
		} finally {
			zr$loading = false;
			java.util.Collections.rotate(allMessages, -(allMessages.size() - messagesBefore));
			java.util.Collections.rotate((List) trimmedMessages, -(trimmedMessages.size() - linesBefore));
			zr$loadedLines += trimmedMessages.size() - linesBefore;
			chatScrollbarPos = scroll;
			newMessageSinceScroll = unread;
		}
	}

	/** Scrolled near the top of what is loaded: read the next older page from the log and put it above. */
	@Inject(method = "scrollChat", at = @At("RETURN"))
	//#if MC >= 1.18
	private void zr$older(int amount, CallbackInfo ci) {
	//#else
	private void zr$older(double amount, CallbackInfo ci) {
	//#endif
		com.zrlauncher.client.feature.PersistentChat history = ZrClient.persistentChat();
		if (amount <= 0 || history == null || zr$loading || history.restoring() || !history.hasOlder()
				|| trimmedMessages.size() - chatScrollbarPos > getLinesPerPage() * 3) {
			return;
		}
		java.util.List<com.zrlauncher.client.feature.PersistentChat.Entry> page = history.olderMessages(ZR_PAGE);
		if (page.isEmpty()) return;
		int scroll = chatScrollbarPos;
		boolean unread = newMessageSinceScroll;
		int messagesBefore = allMessages.size();
		int linesBefore = trimmedMessages.size();
		zr$loading = true;
		try {
			// Added the usual way, each at the front (oldest first), then the block moves to the far end.
			history.replay(page, new com.zrlauncher.client.feature.PersistentChat.View() {
				public void message(String text, long time) {
					zr$add(com.zrlauncher.mod.ChatHistoryText.decode(text));
				}
				public void sent(String text, int index) {}
			});
			java.util.Collections.rotate(allMessages, -(allMessages.size() - messagesBefore));
			java.util.Collections.rotate((List) trimmedMessages, -(trimmedMessages.size() - linesBefore));
			zr$loadedLines += trimmedMessages.size() - linesBefore;
		} finally {
			zr$loading = false;
			chatScrollbarPos = scroll;
			newMessageSinceScroll = unread;
		}
	}

	@Inject(method = "addRecentChat", at = @At("HEAD"))
	private void zr$sent(String text, CallbackInfo ci) {
		zr$restore();
		if (ZrClient.persistentChat() != null) ZrClient.persistentChat().sent(text);
	}

	@Unique
	private static final int STACK_REFRESH_ALWAYS = 500;
	@Unique
	private static final long STACK_REFRESH_MS = 250;

	@Shadow
	@Final
	private List<GuiMessage> allMessages;

	@Unique
	private final com.zrlauncher.client.feature.ChatStacker zr$stacker = new com.zrlauncher.client.feature.ChatStacker();

	@Unique
	private int zr$repeats;

	/** When the visible lines were last rebuilt for a stacked line (a long history makes that slow). */
	@Unique
	private long zr$stackRefreshAt;

	@Unique private boolean zr$emojiWasOn = true;

	/** The font (and its width of a probe string) the visible lines were last wrapped with. */
	@Unique private net.minecraft.client.gui.Font zr$fontSeen;
	@Unique private float zr$fontProbe;

	@Inject(
			//#if MC >= 26.1
			method = "extractRenderState",
			//#else
			method = "render",
			//#endif
			at = @At("HEAD"))
	private void zr$emojiSetting(CallbackInfo ci) {
		ClientConfig c = ZrClient.config();
		boolean on = c != null && c.chatEmoji;
		// The visible lines are wrapped once, with the font of that moment. A font reload (the smooth
		// font switching on or off, a resource pack) changes the glyph widths: lines wrapped before it
		// would run past the box, so they are wrapped again when the font or its widths change.
		net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
		float probe = font == null ? 0f : zr$measure(font).width("The quick brown fox WMi. 0123456789 [:]"); // i18n-ignore
		boolean fontChanged = zr$fontSeen != null && (font != zr$fontSeen || probe != zr$fontProbe);
		zr$fontSeen = font;
		zr$fontProbe = probe;
		if (on == zr$emojiWasOn && !fontChanged) return;
		zr$emojiWasOn = on;
		//#if MC >= 1.20.6
		refreshTrimmedMessages();
		//#elif MC >= 1.19
		refreshTrimmedMessage();
		//#else
		rescaleChat();
		//#endif
	}

	@Override
	public int zr$historyLimit(int limit) {
		ClientConfig c = ZrClient.config();
		return c == null ? limit : PersistentChat.historyLimit(limit,
				zr$loading, c.chatHistory, zr$loadedLines);
	}

	@Shadow
	//#if MC >= 1.20.6
	private void refreshTrimmedMessages() {}
	//#elif MC >= 1.19
	private void refreshTrimmedMessage() {}
	//#else
	// Before 1.19 the visible lines are rebuilt by rescaleChat.
	public void rescaleChat() {}
	//#endif

	/** Hide the chat: none of its lines are drawn. */
	@Inject(
			//#if MC >= 26.1
			method = "extractRenderState",
			//#else
			method = "render",
			//#endif
			at = @At("HEAD"), cancellable = true)
	private void zr$hide(CallbackInfo ci) {
		zr$restore();
		ClientConfig c = ZrClient.config();
		if (c != null && c.chatOff) {
			ci.cancel();
		}
	}

	/** Keep chat when leaving: the game clears the chat on disconnect; this lets it stay. */
	@Inject(method = "clearMessages", at = @At("HEAD"), cancellable = true)
	private void zr$keep(CallbackInfo ci) {
		ClientConfig c = ZrClient.config();
		if (c != null && c.chatKeep) {
			ci.cancel();
		}
	}

	@Inject(method = "clearMessages", at = @At("RETURN"))
	private void zr$resetHistoryAfterClear(CallbackInfo ci) {
		zr$loadedLines = 0;
		com.zrlauncher.client.feature.PersistentChat history = ZrClient.persistentChat();
		if (history != null) {
			history.resetAfterGameClear();
			// A stale scroll offset lets incoming messages trigger vanilla's scroll adjustment.
			((ChatComponent) (Object) this).resetChatScroll();
		}
	}

	/** Muted players and hidden words: the line never reaches the chat. */
	@Inject(
			//#if MC >= 26.1
			method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
			//#elif MC >= 1.19
			method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
			//#else
			method = "addMessage(Lnet/minecraft/network/chat/Component;I)V",
			//#endif
			at = @At("HEAD"),
			cancellable = true)
	//#if MC >= 26.1
	private void zr$mute(Component message, net.minecraft.network.chat.MessageSignature signature,
			net.minecraft.client.multiplayer.chat.GuiMessageSource source, net.minecraft.client.multiplayer.chat.GuiMessageTag tag,
			CallbackInfo ci) {
	//#elif MC >= 1.19
	private void zr$mute(Component message, net.minecraft.network.chat.MessageSignature signature,
			net.minecraft.client.GuiMessageTag tag, CallbackInfo ci) {
	//#else
	private void zr$mute(Component message, int id, CallbackInfo ci) {
	//#endif
		if (ZrClient.persistentChat() != null && ZrClient.persistentChat().restoring()) return;
		if (ZrClient.chatHidden(message.getString())) {
			ci.cancel();
		}
	}

	@ModifyVariable(
			//#if MC >= 26.1
			method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
			//#elif MC >= 1.19
			// Before 26.1 there's no separate GuiMessageSource: one 3-arg entry point.
			method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
			//#else
			// Before 1.19 (no signed chat): new lines come through (message, id); the 4-arg one
			// also re-adds old lines when the chat is rescaled.
			method = "addMessage(Lnet/minecraft/network/chat/Component;I)V",
			//#endif
			at = @At("HEAD"),
			argsOnly = true)
	private Component zr$chat(Component message) {
		com.zrlauncher.client.FreezeWatchdog.note("chat line, chars", // i18n-ignore: diagnostics
				 message.getString().length());
		// Blank lines (a server clearing the chat) stay plain: no stack, timestamp, mention or archive entry.
		if (com.zrlauncher.client.feature.ChatStacker.isBlank(message.getString())) {
			zr$stacker.reset();
			return message;
		}
		if (ZrClient.persistentChat() != null) {
			if (ZrClient.persistentChat().restoring()) {
				long time = ZrClient.persistentChat().restoringTime();
				// Date lines and the session divider carry no time and no stamp.
				return time <= 0 ? message : zr$stamped(com.zrlauncher.mod.ChatCopyComponents.tag(message, message.getString(), false),
						message.getString(), new java.util.Date(time));
			}
			if (!ZrClient.chatHidden(message.getString())) {
				ZrClient.persistentChat().message(com.zrlauncher.mod.ChatHistoryText.encode(message));
			}
		}
		ClientConfig c = ZrClient.config();
		String text = message.getString();
		ZrClient.chatLine(text);
		Component out = com.zrlauncher.mod.ChatCopyComponents.tag(message, text, false);
		int zr$count = c.chatStack ? zr$stacker.next(text, c) : 1;
		if (!c.chatStack) {
			zr$stacker.reset();
		}
		if (zr$count > 1 && !allMessages.isEmpty()) {
			// The newest message is first: replace it with a counted copy.
			zr$repeats = zr$count;
			//#if MC >= 1.20.5
			allMessages.removeFirst();
			//#else
			allMessages.remove(0);
			//#endif
			// Rebuilding every visible line costs time in proportion to the history: a burst of the
			// same line rebuilds at most a few times a second (the lines catch up on the next one).
			long now = System.currentTimeMillis();
			if (allMessages.size() <= STACK_REFRESH_ALWAYS || now - zr$stackRefreshAt >= STACK_REFRESH_MS) {
				zr$stackRefreshAt = now;
				//#if MC >= 1.20.6
				refreshTrimmedMessages();
				//#elif MC >= 1.19
				refreshTrimmedMessage();
				//#else
				rescaleChat();
				//#endif
			}
			out = com.zrlauncher.mod.ChatCopyComponents.tag(message, text, false).append(com.zrlauncher.mod.ChatCopyComponents.tag(
					com.zrlauncher.mod.Compat.literal(" (x" + zr$repeats + ")").withStyle(ChatFormatting.GRAY), text, false));
		}
		if (c.chatMentions && com.zrlauncher.client.feature.Mentions.mentions(text, ZrClient.platform().playerName())) {
			// Side by side under a plain parent: as the parent, the marker's color
			// would spread to every part of the message without its own.
			out = com.zrlauncher.mod.Compat.empty()
					.append(com.zrlauncher.mod.ChatCopyComponents.tag(
							com.zrlauncher.mod.Compat.literal("» ").withStyle(ChatFormatting.YELLOW), text, false)).append(out);
			ZrClient.platform().mentionSound();
		}
		return zr$stamped(out, text, new java.util.Date());
	}

	/** The time (or the copy tag) in front of a line; restored lines carry the time they arrived. */
	@Unique
	private static Component zr$stamped(Component out, String text, java.util.Date when) {
		ClientConfig c = ZrClient.config();
		if (c.chatTimestamps) {
			net.minecraft.network.chat.MutableComponent stamp = com.zrlauncher.mod.Compat
					.literal(com.zrlauncher.client.feature.ChatStamp.text(c, when)).withStyle(ChatFormatting.DARK_GRAY);
			if (c.chatStampBold) {
				stamp = stamp.withStyle(ChatFormatting.BOLD);
			}
			if (c.chatStampItalic) {
				stamp = stamp.withStyle(ChatFormatting.ITALIC);
			}
			out = com.zrlauncher.mod.Compat.empty().append(com.zrlauncher.mod.ChatCopyComponents.tag(
					stamp, new com.zrlauncher.client.feature.ChatCopy.Data(text, true, true))).append(out);
		} else if (c.chatCopy) {
			out = com.zrlauncher.mod.Compat.empty()
					.append(com.zrlauncher.mod.ChatCopyComponents.tag(
							com.zrlauncher.mod.Compat.literal("[Copy] ").withStyle(ChatFormatting.DARK_GRAY), text, true)).append(out);
		}
		return out;
	}
}
