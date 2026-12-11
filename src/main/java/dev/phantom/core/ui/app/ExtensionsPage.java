package dev.phantom.core.ui.app;

import java.util.List;
import java.util.stream.Collectors;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.extension.ExtensionManager;
import dev.phantom.core.extension.ExtensionManager.Entry;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.ScrollPane;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.Widget;

/** Installed extensions with status, declared permissions and approve/revoke controls. */
final class ExtensionsPage extends Container {
	private final PhantomCore core;
	private final PhantomApp app;

	ExtensionsPage(PhantomCore core, PhantomApp app) {
		this.core = core;
		this.app = app;
	}

	void build(int px, int py, int pw, int ph) {
		bounds(px, py, pw, ph);
		clear();
		List<Entry> entries = core.extensions().entries();
		add(new ProfilesPage.Heading("Extensions · approval and version changes apply after a restart")).bounds(px, py, pw, 12);
		ScrollPane list = add(new ScrollPane()).bounds(px, py + 16, pw, ph - 16);

		if (entries.isEmpty()) {
			list.place(new Label("No extensions installed. Extensions are Fabric mods that declare a 'phantom:extension' entrypoint; see EXTENSION_API.md.",
					PhantomTheme.textMuted(), pw - 10), 0, 0, pw - 10, 30);
			return;
		}

		int rowY = 0;

		for (Entry entry : entries) {
			list.place(new EntryRow(entry), 0, rowY, pw - 6, 32);
			String id = entry.descriptor().id();

			if (entry.status() == ExtensionManager.Status.PENDING_APPROVAL) {
				list.place(new Button("Approve", () -> {
					core.extensions().approve(id);
					core.notifications().info("Extensions", entry.descriptor().name() + " approved; restart to load it.");
					app.invalidate();
				}).style(Button.Style.PRIMARY).tooltip("Runs this mod's PHANTOM extension code with the permissions listed. Only approve mods you trust."), pw - 62, rowY + 9, 54, 14);
			} else if (entry.status() == ExtensionManager.Status.LOADED) {
				list.place(new Button("Revoke", () -> {
					core.extensions().revoke(id);
					core.notifications().info("Extensions", entry.descriptor().name() + " revoked; its modules were disabled.");
					app.invalidate();
				}).style(Button.Style.DANGER), pw - 62, rowY + 9, 54, 14);
			}

			rowY += 36;
		}
	}

	private static final class EntryRow extends Widget {
		private final Entry entry;

		EntryRow(Entry entry) {
			this.entry = entry;
		}

		@Override
		protected void draw(Canvas canvas, UiContext ui) {
			canvas.roundPanel(x, y, width, height, PhantomTheme.surface());
			int color = switch (entry.status()) {
				case LOADED -> PhantomTheme.success();
				case PENDING_APPROVAL -> PhantomTheme.info();
				default -> PhantomTheme.warning();
			};
			canvas.text(entry.descriptor().name() + "  " + entry.descriptor().version(), x + 6, y + 5, PhantomTheme.text(), false);
			canvas.text(entry.status().name().replace('_', ' '), x + width - 140, y + 5, color, false);
			String perms = entry.descriptor().permissions().isEmpty() ? "no permissions"
					: entry.descriptor().permissions().stream().map(Enum::name).sorted().collect(Collectors.joining(", "));
			String detail = entry.detail().isEmpty() ? "Permissions: " + perms : entry.detail();
			canvas.text(canvas.ellipsize(detail, width - 80), x + 6, y + 18, PhantomTheme.textMuted(), false);
		}
	}
}
