package dev.phantom.core.ui.kit;

import java.util.function.Consumer;

import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;

/** Single-line text input with cursor, select-all and placeholder. */
public class TextField extends Widget {
	private final String placeholder;
	private final int maxLength;
	private String text = "";
	private int cursor;
	private boolean allSelected;
	private Consumer<String> onChange = s -> { };
	private Consumer<String> onSubmit = s -> { };

	public TextField(String placeholder, int maxLength) {
		this.placeholder = placeholder;
		this.maxLength = maxLength;
	}

	public TextField onChange(Consumer<String> onChange) {
		this.onChange = onChange;
		return this;
	}

	public TextField onSubmit(Consumer<String> onSubmit) {
		this.onSubmit = onSubmit;
		return this;
	}

	public String text() {
		return text;
	}

	public int cursor() {
		return cursor;
	}

	public void setText(String value) {
		String clipped = value.length() > maxLength ? value.substring(0, maxLength) : value;

		if (!clipped.equals(text)) {
			text = clipped;
			onChange.accept(text);
		}

		cursor = text.length();
		allSelected = false;
	}

	@Override
	protected void draw(Canvas canvas, UiContext ui) {
		boolean focus = isFocused();
		Shapes.roundRect(canvas, x, y, width, height, Math.min(4, height / 2.0), 0x22FFFFFF);
		Shapes.roundOutline(canvas, x, y, width, height, Math.min(4, height / 2.0), focus ? Colors.withAlpha(ui.accent(), 0.9f) : PhantomTheme.cardBorder());
		int textY = y + (height - canvas.lineHeight()) / 2 + 1;
		int inner = width - 8;

		if (text.isEmpty() && !focus) {
			canvas.text(canvas.ellipsize(placeholder, inner), x + 4, textY, PhantomTheme.textMuted(), false);
			return;
		}

		// Scroll horizontally so the cursor stays visible.
		String before = text.substring(0, cursor);
		int start = 0;

		while (canvas.textWidth(text.substring(start, cursor)) > inner - 2 && start < cursor) {
			start++;
		}

		String visibleText = text.substring(start);

		while (canvas.textWidth(visibleText) > inner && visibleText.length() > cursor - start) {
			visibleText = visibleText.substring(0, visibleText.length() - 1);
		}

		if (allSelected && !text.isEmpty()) {
			canvas.fill(x + 4, textY - 1, x + 4 + canvas.textWidth(visibleText), textY + canvas.lineHeight(), Colors.withAlpha(ui.accent(), 0.35f));
		}

		canvas.text(visibleText, x + 4, textY, PhantomTheme.text(), false);

		if (focus && (ui.now() / 500_000_000L) % 2 == 0) {
			int cx = x + 4 + canvas.textWidth(before.substring(start));
			canvas.fill(cx, textY - 1, cx + 1, textY + canvas.lineHeight() - 1, PhantomTheme.text());
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		ui.focus(this);
		cursor = text.length();
		allSelected = false;
		return true;
	}

	@Override
	public boolean acceptsText() {
		return true;
	}

	@Override
	public boolean charTyped(String typed, UiContext ui) {
		StringBuilder filtered = new StringBuilder();
		typed.codePoints().filter(cp -> cp >= 32 && cp != 127).forEach(filtered::appendCodePoint);

		if (filtered.isEmpty()) {
			return false;
		}

		if (allSelected) {
			text = "";
			cursor = 0;
			allSelected = false;
		}

		int room = maxLength - text.length();

		if (room <= 0) {
			return true;
		}

		String insert = filtered.length() > room ? filtered.substring(0, room) : filtered.toString();
		text = text.substring(0, cursor) + insert + text.substring(cursor);
		cursor += insert.length();
		onChange.accept(text);
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input, UiContext ui) {
		switch (input.key()) {
			case BACKSPACE -> {
				if (allSelected) {
					clearAll();
				} else if (cursor > 0) {
					int from = input.control() ? wordStart(cursor) : cursor - 1;
					text = text.substring(0, from) + text.substring(cursor);
					cursor = from;
					onChange.accept(text);
				}
			}
			case DELETE -> {
				if (allSelected) {
					clearAll();
				} else if (cursor < text.length()) {
					text = text.substring(0, cursor) + text.substring(cursor + 1);
					onChange.accept(text);
				}
			}
			case LEFT -> {
				cursor = input.control() ? wordStart(cursor) : Math.max(0, cursor - 1);
				allSelected = false;
			}
			case RIGHT -> {
				cursor = Math.min(text.length(), cursor + 1);
				allSelected = false;
			}
			case HOME -> {
				cursor = 0;
				allSelected = false;
			}
			case END -> {
				cursor = text.length();
				allSelected = false;
			}
			case SELECT_ALL -> allSelected = true;
			case ENTER -> onSubmit.accept(text);
			default -> {
				return false;
			}
		}

		return true;
	}

	private void clearAll() {
		text = "";
		cursor = 0;
		allSelected = false;
		onChange.accept(text);
	}

	private int wordStart(int from) {
		int i = from;

		while (i > 0 && text.charAt(i - 1) == ' ') {
			i--;
		}

		while (i > 0 && text.charAt(i - 1) != ' ') {
			i--;
		}

		return i;
	}
}
