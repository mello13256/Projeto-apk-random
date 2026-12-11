package dev.phantom.core.ui.app;

import java.util.List;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.profile.ProfileManager;
import dev.phantom.core.profile.ProfileRule;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.ScrollPane;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.ui.kit.UiContext;

/** Profiles: switch, create, delete, and automatic selection rules. */
final class ProfilesPage extends Container {
	private final PhantomCore core;
	private final PhantomApp app;
	private final TextField newName = new TextField("New profile name", 32);

	ProfilesPage(PhantomCore core, PhantomApp app) {
		this.core = core;
		this.app = app;
		newName.onSubmit(name -> create());
	}

	private void create() {
		String id = ProfileManager.toId(newName.text());

		if (!ProfileManager.isValidId(id)) {
			core.notifications().warn("Profiles", "Use letters, digits, '-' or '_' (max 32).");
			return;
		}

		newName.setText("");
		core.profiles().switchTo(id);
		app.invalidate();
	}

	void build(int px, int py, int pw, int ph) {
		bounds(px, py, pw, ph);
		clear();
		int half = (pw - 8) / 2;
		ProfileManager profiles = core.profiles();

		add(new Heading("Profiles")).bounds(px, py, half, 12);
		ScrollPane list = add(new ScrollPane()).bounds(px, py + 16, half, ph - 40);
		int rowY = 0;

		for (String id : profiles.profiles()) {
			boolean active = id.equals(profiles.active());
			list.place(new Row(id, active ? "active" : ""), 0, rowY, half - 6, 16);

			if (!active) {
				list.place(new Button("Switch", () -> {
					profiles.switchTo(id);
					app.invalidate();
				}).style(Button.Style.SECONDARY), half - 90, rowY + 1, 44, 14);

				if (!id.equals(ProfileManager.DEFAULT)) {
					list.place(new Button("Delete", () -> {
						profiles.delete(id);
						app.invalidate();
					}).style(Button.Style.DANGER), half - 44, rowY + 1, 38, 14);
				}
			}

			rowY += 18;
		}

		add(newName).bounds(px, py + ph - 18, half - 50, 14);
		add(new Button("Create", this::create).style(Button.Style.PRIMARY)).bounds(px + half - 46, py + ph - 18, 46, 14);

		int rx = px + half + 8;
		add(new Heading("Automatic rules (first match wins)")).bounds(rx, py, pw - half - 8, 12);
		ScrollPane rules = add(new ScrollPane()).bounds(rx, py + 16, pw - half - 8, ph - 40);
		List<ProfileRule> ruleList = profiles.rules();

		for (int i = 0; i < ruleList.size(); i++) {
			ProfileRule rule = ruleList.get(i);
			int index = i;
			String text = (rule.environment() == null ? "any" : rule.environment().name().toLowerCase(java.util.Locale.ROOT))
					+ " " + (rule.worldPattern() == null ? "*" : rule.worldPattern())
					+ (rule.gameMode() == null ? "" : " [" + rule.gameMode() + "]") + "  →  " + rule.profileId();
			rules.place(new Row(text, ""), 0, i * 18, pw - half - 50, 16);
			rules.place(new Button("✕", () -> {
				profiles.removeRule(index);
				app.invalidate();
			}).style(Button.Style.DANGER).tooltip("Remove rule"), pw - half - 30, i * 18 + 1, 16, 14);
		}

		if (ruleList.isEmpty()) {
			rules.place(new Label("No rules: the active profile only changes manually.", PhantomTheme.textMuted(), pw - half - 20), 0, 0, pw - half - 20, 20);
		}

		add(new Button("Use \"" + profiles.active() + "\" for this world", () -> {
			GameContext ctx = core.context().current();
			profiles.addRule(new ProfileRule(ctx.environment(), ctx.worldId(), null, profiles.active()));
			core.notifications().info("Profiles", "Rule added for " + ctx.worldId());
			app.invalidate();
		}).enabledWhen(() -> core.context().current().inWorld()).tooltip("Adds a rule matching the current world/server exactly."))
				.bounds(rx, py + ph - 18, pw - half - 8, 14);
	}

	static final class Heading extends dev.phantom.core.ui.kit.Widget {
		private final String text;

		Heading(String text) {
			this.text = text;
		}

		@Override
		protected void draw(Canvas canvas, UiContext ui) {
			canvas.text(canvas.ellipsize(text.toUpperCase(java.util.Locale.ROOT), width), x, y + 2, PhantomTheme.textMuted(), false);
		}
	}

	static final class Row extends dev.phantom.core.ui.kit.Widget {
		private final String text;
		private final String badge;

		Row(String text, String badge) {
			this.text = text;
			this.badge = badge;
		}

		@Override
		protected void draw(Canvas canvas, UiContext ui) {
			canvas.roundPanel(x, y, width, height, PhantomTheme.surface());
			int textY = y + (height - canvas.lineHeight()) / 2 + 1;
			canvas.text(canvas.ellipsize(text, width - 100), x + 5, textY, PhantomTheme.text(), false);

			if (!badge.isEmpty()) {
				int bw = canvas.textWidth(badge) + 8;
				canvas.roundPanel(x + width - bw - 4, y + 3, bw, height - 6, dev.phantom.core.ui.Colors.withAlpha(ui.accent(), 0.25f));
				canvas.text(badge, x + width - bw, textY, ui.accent(), false);
			}
		}
	}
}
