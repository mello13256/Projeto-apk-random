package dev.phantom.core.ui.app;

import java.io.IOException;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.setting.Setting;
import dev.phantom.core.ui.kit.Button;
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

		add(new Button("Export configuration", this::export).style(Button.Style.SECONDARY)
				.tooltip("Writes the current configuration to config/phantom/exports/")).bounds(px, py + ph - 18, 110, 14);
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
