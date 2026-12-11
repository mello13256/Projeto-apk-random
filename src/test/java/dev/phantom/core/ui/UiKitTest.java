package dev.phantom.core.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Key;
import dev.phantom.core.ui.kit.KeyInput;
import dev.phantom.core.ui.kit.ScrollPane;
import dev.phantom.core.ui.kit.Slider;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.UiRoot;

public class UiKitTest {
	static final class TestRoot extends UiRoot {
		final List<Runnable> build = new ArrayList<>();

		TestRoot() {
			super(new UiContext(() -> PhantomTheme.PRIMARY, () -> false));
		}

		@Override
		public void layout(int sw, int sh) {
			bounds(0, 0, sw, sh);
		}
	}

	@Test
	public void textFieldEditing() {
		TestRoot root = new TestRoot();
		List<String> changes = new ArrayList<>();
		TextField field = root.add(new TextField("x", 10).onChange(changes::add)).bounds(0, 0, 100, 14);
		root.click(5, 5, 0);
		assertTrue(field.isFocused());

		root.type("hello");
		root.key(KeyInput.of(Key.LEFT));
		root.key(KeyInput.of(Key.LEFT));
		root.type("X");
		assertEquals("helXlo", field.text());
		root.key(KeyInput.of(Key.BACKSPACE));
		root.key(KeyInput.of(Key.DELETE));
		assertEquals("helo", field.text());
		root.key(KeyInput.of(Key.HOME));
		root.type("\u0007>");
		assertEquals("control characters are dropped", ">helo", field.text());
		root.key(KeyInput.of(Key.SELECT_ALL));
		root.type("new");
		assertEquals("new", field.text());
		root.type("123456789");
		assertEquals("max length enforced", 10, field.text().length());
		root.key(new KeyInput(Key.BACKSPACE, false, true, false));
		assertEquals("", field.text());
		assertFalse(changes.isEmpty());

		root.click(500, 500, 0);
		assertFalse("clicking elsewhere drops focus", field.isFocused());
		assertFalse(root.type("z"));
	}

	@Test
	public void sliderDragAndScroll() {
		TestRoot root = new TestRoot();
		NumberSetting setting = new NumberSetting("n", "N", "", 0, 0, 100, 1);
		int[] changes = {0};
		root.add(new Slider(setting, () -> changes[0]++)).bounds(10, 10, 128, 12);

		root.click(10 + 50, 15, 0);
		assertEquals(50.0, setting.get(), 0.0);
		root.drag(10 + 100, 15, 0, 50, 0);
		assertEquals(100.0, setting.get(), 0.0);
		root.release(10 + 100, 15, 0);
		root.drag(10, 15, 0, -100, 0);
		assertEquals("released: no more dragging", 100.0, setting.get(), 0.0);
		root.scroll(20, 15, -1);
		assertEquals(99.0, setting.get(), 0.0);
		assertEquals(3, changes[0]);
	}

	@Test
	public void scrollPaneClipsAndScrolls() {
		TestRoot root = new TestRoot();
		ScrollPane pane = root.add(new ScrollPane()).bounds(0, 0, 100, 50);
		int[] clicked = new int[20];

		for (int i = 0; i < 20; i++) {
			int index = i;
			pane.place(new Button("b" + i, () -> clicked[index]++), 0, i * 20, 90, 18);
		}

		assertEquals(398, pane.contentHeight());
		root.click(10, 25, 0);
		assertEquals(1, clicked[1]);
		root.scroll(10, 10, -5);
		root.click(10, 5, 0);
		assertEquals("after scrolling 80px the top row is b4", 1, clicked[4]);
		root.scroll(10, 10, -1000);
		assertTrue(pane.scroll() <= pane.contentHeight());

		FakeCanvas canvas = new FakeCanvas(200, 200);
		root.frame(canvas, 0, 0, 0);
		assertEquals(0, canvas.clipDepth);
		assertFalse("rows outside the viewport are not drawn", canvas.drew("b0"));
	}

	@Test
	public void disabledButtonIgnoresClicks() {
		TestRoot root = new TestRoot();
		int[] count = {0};
		root.add(new Button("x", () -> count[0]++).enabledWhen(() -> false)).bounds(0, 0, 20, 10);
		assertFalse(root.click(5, 5, 0));
		assertEquals(0, count[0]);
	}

	@Test
	public void ellipsize() {
		Canvas canvas = new FakeCanvas(100, 100);
		assertEquals("short", canvas.ellipsize("short", 60));
		assertEquals("abcd...", canvas.ellipsize("abcdefghijkl", 42));
	}
}
