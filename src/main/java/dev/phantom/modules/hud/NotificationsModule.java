package dev.phantom.modules.hud;

import java.util.List;

import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.hud.HudAnchor;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudWidget;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.notify.Notification;
import dev.phantom.core.notify.NotificationCenter;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;

/** Shows recent PHANTOM notifications as toasts that fade out. */
public final class NotificationsModule extends Module {
	public static final String ID = "hud.notifications";

	public final NumberSetting duration = addSetting(new NumberSetting("duration", "Duration (s)", "How long each toast stays visible.", 4, 1, 15, 1));
	public final NumberSetting maxToasts = addSetting(new NumberSetting("max_toasts", "Maximum toasts", "How many toasts are shown at once.", 3, 1, 6, 1));
	private final HudAnchor anchor = hudAnchor("toasts", 0.995, 0.02);

	public NotificationsModule() {
		super(ModuleDescriptor.builder(ID, "Notifications", ModuleCategory.HUD)
				.description("Toasts for profile switches, authorization changes, errors and module messages.")
				.enabledByDefault(true)
				.build());
	}

	@Override
	protected void onInitialize() {
		NotificationCenter center = context().services().require(NotificationCenter.class);
		context().services().require(HudManager.class).register(new Toasts(this, anchor, center));
	}

	private static final class Toasts extends HudWidget {
		private static final int W = 150;
		private static final int H = 22;
		private final NotificationsModule m;
		private final NotificationCenter center;
		private List<Notification> shown = List.of();

		Toasts(NotificationsModule module, HudAnchor anchor, NotificationCenter center) {
			super("hud.notifications.toasts", "Notifications", module, anchor);
			this.m = module;
			this.center = center;
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			long now = System.currentTimeMillis();
			long window = (long) (m.duration.get() * 1000);
			shown = center.recent().stream().filter(n -> now - n.createdMillis() < window).limit(m.maxToasts.get().longValue()).toList();
			int count = shown.isEmpty() && game.editingHud ? 1 : shown.size();
			return count == 0 ? new int[] {0, 0} : new int[] {W, count * (H + 3) - 3};
		}

		@Override
		public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
			if (shown.isEmpty()) {
				canvas.roundPanel(x, y, W, H, Colors.withAlpha(PhantomTheme.surface(), 0.6f));
				canvas.text("Notifications appear here", x + 6, y + 7, PhantomTheme.textMuted(), false);
				return;
			}

			long now = System.currentTimeMillis();
			long window = (long) (m.duration.get() * 1000);

			for (int i = 0; i < shown.size(); i++) {
				Notification n = shown.get(i);
				long age = now - n.createdMillis();
				float alpha = age > window - 400 ? Math.max(0f, (window - age) / 400f) : Math.min(1f, age / 150f);
				int ty = y + i * (H + 3);
				int color = switch (n.level()) {
					case SUCCESS -> PhantomTheme.success();
					case WARNING, ERROR -> PhantomTheme.warning();
					default -> PhantomTheme.accent();
				};
				canvas.roundPanel(x, ty, W, H, Colors.fade(Colors.withAlpha(PhantomTheme.surface(), 0.92f), alpha));
				canvas.fill(x, ty + 2, x + 2, ty + H - 2, Colors.fade(color, alpha));
				canvas.text(canvas.ellipsize(n.title(), W - 10), x + 6, ty + 3, Colors.fade(PhantomTheme.text(), alpha), false);
				canvas.text(canvas.ellipsize(n.message(), W - 10), x + 6, ty + 12, Colors.fade(PhantomTheme.textMuted(), alpha), false);
			}
		}
	}
}
