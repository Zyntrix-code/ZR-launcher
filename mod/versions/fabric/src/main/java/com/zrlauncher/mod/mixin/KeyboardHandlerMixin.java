package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.ZrClient;
//#if MC >= 26.2
import com.zrlauncher.client.CapsLock;
//#endif
import com.zrlauncher.client.CapsLock.Context;
import com.zrlauncher.client.WindowsCapsLock;
import com.zrlauncher.mod.CapsLockInput;
import com.zrlauncher.mod.Compat;
import com.zrlauncher.mod.Input;
import com.zrlauncher.mod.PageScreen;
import com.zrlauncher.mod.compat.KeyCodes;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//#if MC >= 26.2
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
//#else
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.injection.Slice;
//#endif
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//#if MC >= 1.21
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//#else
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//#endif
import net.minecraft.client.KeyboardHandler;
//#if MC >= 1.21.9
import net.minecraft.client.input.KeyEvent;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Zr's keys: while playing, and Right Shift (the Zr menu) over
 * Minecraft's own screens too, unless you're typing or in an inventory.
 * Zr's pages get their keys through {@link com.zrlauncher.mod.PageScreen}.
 */
@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
	//#if MC >= 1.21.9
	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void zr$key(long window, int action, KeyEvent event, CallbackInfo ci) {
		//#if MC >= 26.3
		boolean ctrl = (event.modifiers() & org.lwjgl.sdl.SDLKeycode.SDL_KMOD_CTRL) != 0;
		//#else
		boolean ctrl = (event.modifiers() & org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL) != 0;
		//#endif
		if (handleKey(event.key(), action, ctrl)) {
			ci.cancel();
		}
	}

	/** Typing into Inventory Search. */
	@Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
	private void zr$char(long window, net.minecraft.client.input.CharacterEvent event, CallbackInfo ci) {
		if (CapsLockInput.containerShortcuts(Compat.screen()) && ZrClient.containerChar(event.codepoint())) {
			ci.cancel();
		}
	}
	//#else
	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void zr$key(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
		if (handleKey(key, action, (modifiers & org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL) != 0)) {
			ci.cancel();
		}
	}

	/** Typing into Inventory Search. */
	@Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
	private void zr$char(long window, int codePoint, int modifiers, CallbackInfo ci) {
		if (CapsLockInput.containerShortcuts(Compat.screen()) && ZrClient.containerChar(codePoint)) {
			ci.cancel();
		}
	}
	//#endif

	// Keep vanilla's screen dispatch, including cancellable loader events.
	//#if MC >= 26.2
	@WrapOperation(method = "keyPress", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/Minecraft;handleGlobalKeyPress(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)Z"))
	private boolean zr$globalShortcut(Minecraft game, InputConstants.Key key, boolean ctrl, Operation<Boolean> original) {
		return !(CapsLock.KEY.equals(key.getName()) && capturing()) && original.call(game, key, ctrl);
	}
	//#else
	//#if MC >= 1.21.9
	private static final String MATCHES = "Lnet/minecraft/client/KeyMapping;matches(Lnet/minecraft/client/input/KeyEvent;)Z";
	//#else
	private static final String MATCHES = "Lnet/minecraft/client/KeyMapping;matches(II)Z";
	//#endif
	@WrapOperation(method = "keyPress", at = {
			@At(value = "INVOKE", target = MATCHES, ordinal = 0, slice = "fullscreen"),
			@At(value = "INVOKE", target = MATCHES, ordinal = 0, slice = "screenshot")},
			slice = {
					@Slice(id = "fullscreen", from = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keyFullscreen:Lnet/minecraft/client/KeyMapping;")),
					@Slice(id = "screenshot", from = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keyScreenshot:Lnet/minecraft/client/KeyMapping;"))})
	//#if MC >= 1.21.9
	private boolean zr$globalShortcut(KeyMapping binding, KeyEvent event, Operation<Boolean> original) {
		return !(event.key() == KeyCodes.CAPS_LOCK && capturing()) && original.call(binding, event);
	}
	//#else
	private boolean zr$globalShortcut(KeyMapping binding, int key, int scancode, Operation<Boolean> original) {
		return !(key == KeyCodes.CAPS_LOCK && capturing()) && original.call(binding, key, scancode);
	}
	//#endif
	//#endif

	@Inject(method = {"keyPress", "charTyped"}, at = @At("RETURN"))
	private void zr$inputContext(CallbackInfo ci) {
		CapsLockInput.refresh();
	}

	private static boolean capturing() {
		return CapsLockInput.context(Compat.screen()) == Context.REBIND;
	}

	private static boolean handleKey(int key, int action, boolean ctrl) {
		if (key == KeyCodes.CAPS_LOCK && action != KeyCodes.RELEASE) {
			Context context = CapsLockInput.inputContext(Compat.screen());
			if (action == KeyCodes.PRESS) {
				WindowsCapsLock.pressProcessed(context);
			}
			if (!CapsLockInput.focused()) {
				return true;
			}
			if (context != Context.SHORTCUTS) {
				// Text entry uses the OS toggle. A capture press takes the normal screen path.
				return context == Context.TEXT || action != KeyCodes.PRESS;
			}
		}
		boolean used = container(key, action, ctrl) || handled(key, action);
		boolean searchKey = key == KeyCodes.F && action == KeyCodes.PRESS;
		if (used || searchKey) {
			CapsLockInput.refresh();
		}
		if (searchKey) {
			WindowsCapsLock.searchKeyProcessed();
		}
		return used;
	}

	/** Inventory Search's keys in a chest or inventory screen. */
	private static boolean container(int key, int action, boolean ctrl) {
		if (!CapsLockInput.containerShortcuts(Compat.screen())) {
			return false;
		}
		boolean used = ZrClient.containerKey(Input.key(key), action, ctrl);
		if (!used && action == KeyCodes.PRESS) {
			// Client Sort's key.
			ZrClient.containerSort();
		}
		return used;
	}

	private static boolean handled(int key, int action) {
		if (action != KeyCodes.PRESS) {
			return false;
		}
		Screen screen = Compat.screen();
		if (screen == null) {
			return ZrClient.keyPressed(Input.key(key));
		}
		if (screen instanceof PageScreen || screen instanceof AbstractContainerScreen
				|| screen instanceof KeyBindsScreen || CapsLockInput.context(screen) == Context.TEXT) {
			return false;
		}
		return ZrClient.screenKeyPressed(Input.key(key));
	}
}
