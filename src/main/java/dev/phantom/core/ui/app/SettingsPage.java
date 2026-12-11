package dev.phantom.core.ui.app;

import java.io.IOException;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.setting.Setting;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.ScrollPane;
import dev.phantom.core.ui.kit.SettingRow;

/** Client-wide settings and configuration export. */
final class SettingsPage extends Container {
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);
	private final PhantomCore core;

	SettingsPage(PhantomCore core) {
		this.core = core;
	}

	void build(int px, int py, int pw, int ph) {
		bounds(px, py, pw, ph);
		clear();
		add(new ProfilesPage.Heading("Client settings (saved with the active profile)")).bounds(px, py, pw, 12);
		ScrollPane list = add(new ScrollPane()).bounds(px, py + 16, Math.min(pw, 300), ph - 40);
		int rowY = 0;

		for (Setting<?> setting : core.global().container().all()) {
			if (!setting.hidden()) {
				list.place(new SettingRow(setting, () -> { }), 0, rowY, Math.min(pw, 300) - 8, SettingRow.HEIGHT);
				rowY += SettingRow.HEIGHT + 2;
			}
		}

		int infoX = px + Math.min(pw, 300) + 8;
		int infoW = pw - Math.min(pw, 300) - 8;

		if (infoW > 120) {
			int half = (ph - 6) / 2;
			add(new InfoCard("Compatibility", "\u2714", this::drawCompat)).bounds(infoX, py, infoW, half);
			add(new InfoCard("Notifications", "\u266a", this::drawNotifications).iconColor(PhantomTheme.PINK)).bounds(infoX, py + half + 6, infoW, ph - half - 6);
		}

		add(new Button("Export configuration", this::export).style(Button.Style.SECONDARY)
				.tooltip("Writes the current configuration to config/phantom/exports/")).bounds(px, py + ph - 18, 110, 14);
	}

	private void drawCompat(Canvas c, UiContext ui, int x, int y, int w, int h) {
		var compat = core.compatibility();
		c.text(c.ellipsize("Minecraft " + compat.minecraftVersion() + " \u00b7 " + compat.mods().size() + " mods", w), x, y, PhantomTheme.textMuted(), false);
		int ly = y + 11;

		if (compat.findings().isEmpty()) {
			c.text("No known conflicts.", x, ly, PhantomTheme.success(), false);
		}

		for (var f : compat.findings()) {
			if (ly + c.lineHeight() > y + h + 2) {
				break;
			}

			c.text(c.ellipsize(f.subject() + ": " + f.message(), w), x, ly, f.severity() == dev.phantom.core.compat.CompatibilityManager.Severity.WARNING ? PhantomTheme.warning() : PhantomTheme.info(), false);
			ly += c.lineHeight() + 1;
		}
	}

	private void drawNotifications(Canvas c, UiContext ui, int x, int y, int w, int h) {
		int ly = y;

		if (core.notifications().recent().isEmpty()) {
			c.text("Nothing yet.", x, ly, PhantomTheme.textMuted(), false);
		}

		for (var n : core.notifications().recent()) {
			if (ly + c.lineHeight() > y + h + 2) {
				break;
			}

			c.text(c.ellipsize(n.title() + ": " + n.message(), w), x, ly, PhantomTheme.text(), false);
			ly += c.lineHeight() + 1;
		}
	}

	private void export() {
		Path target = core.configDir().resolve("exports").resolve("phantom-" + STAMP.format(core.clock().instant()) + ".json");

		try {
			core.config().exportTo(target);
			core.notifications().info("Exported", target.getFileName().toString());
		} catch (IOException e) {
			core.logger().error("Export failed", e);
			core.notifications().warn("Export failed", e.getMessage());
		}
	}
}
