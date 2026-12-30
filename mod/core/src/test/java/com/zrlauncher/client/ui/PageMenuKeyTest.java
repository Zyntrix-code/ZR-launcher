package com.zrlauncher.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zrlauncher.client.ZrClient;
import com.zrlauncher.client.Keys;
import com.zrlauncher.client.MenuKey;
import com.zrlauncher.client.Platform;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PageMenuKeyTest {
	private final List<String> calls = new ArrayList<String>();
	private Object oldPlatform;

	/** A page with a text field, and how many times the menu key reached its menu handler. */
	private static final class Probe extends Page {
		int menuKeys;
		TextField field;

		@Override
		protected void build() {
			field = add(new TextField("name", 16, TextField.ANY));
		}

		@Override
		protected boolean menuKey() {
			menuKeys++;
			return true;
		}

		void focusField() {
			focus(field);
		}
	}

	@BeforeEach
	void install() throws Exception {
		Field f = ZrClient.class.getDeclaredField("platform");
		f.setAccessible(true);
		oldPlatform = f.get(null);
		f.set(null, Proxy.newProxyInstance(Platform.class.getClassLoader(), new Class<?>[] {Platform.class},
				(proxy, method, args) -> {
					calls.add(method.getName());
					return method.getReturnType() == boolean.class ? Boolean.FALSE : null;
				}));
	}

	@AfterEach
	void restore() throws Exception {
		MenuKey.set(MenuKey.DEFAULT);
		Field f = ZrClient.class.getDeclaredField("platform");
		f.setAccessible(true);
		f.set(null, oldPlatform);
	}

	@Test
	void theMenuKeyReachesThePageWhenNothingIsBeingTyped() {
		Probe page = new Probe();
		assertTrue(page.keyPressed(Keys.MENU, 0));
		assertEquals(1, page.menuKeys);
		assertFalse(page.keyPressed(-1, 0), "an unrelated key is not the menu key");
		assertEquals(1, page.menuKeys);
	}

	@Test
	void aNonTypingMenuKeyIsIgnoredWhileATextFieldHasTheKeyboard() {
		Probe page = new Probe();
		page.build();
		page.focusField();
		calls.clear();
		assertTrue(page.keyPressed(Keys.MENU, 0), "Right Shift is swallowed, not passed on");
		assertEquals(0, page.menuKeys);
		assertTrue(page.typing(), "the field keeps the keyboard");
		assertFalse(calls.contains("openPage") || calls.contains("openPageOver") || calls.contains("closePage"), calls.toString());
	}

	@Test
	void escapeStillLeavesTheFieldAndThenTheMenuKeyWorksAgain() {
		Probe page = new Probe();
		page.build();
		page.focusField();
		assertTrue(page.keyPressed(Keys.ESCAPE, 0));
		assertFalse(page.typing());
		assertTrue(page.keyPressed(Keys.MENU, 0));
		assertEquals(1, page.menuKeys);
	}

	@Test
	void aTypingMenuKeyInsertsTextWhileATextFieldHasTheKeyboard() {
		MenuKey.set("key.keyboard.m");
		Probe page = new Probe();
		page.build();
		page.focusField();
		calls.clear();
		assertFalse(page.keyPressed(Keys.MENU, 0));
		assertTrue(page.charTyped('m'));
		assertEquals("m", page.field.text());
		assertEquals(0, page.menuKeys);
		assertFalse(calls.contains("openPage") || calls.contains("openPageOver") || calls.contains("closePage"), calls.toString());
	}

	@Test
	void theBaseMenuKeyOpensTheZrMenuOverThePage() {
		Page page = new Page() {
			@Override
			protected void build() {}
		};
		assertTrue(page.keyPressed(Keys.MENU, 0));
		assertTrue(calls.contains("openPageOver"), calls.toString());
	}
}
