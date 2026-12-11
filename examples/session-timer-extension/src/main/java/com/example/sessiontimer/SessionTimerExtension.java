package com.example.sessiontimer;

import java.time.Duration;
import java.util.List;

import dev.phantom.core.command.Command;
import dev.phantom.core.context.ContextChangedEvent;
import dev.phantom.core.extension.ExtensionContext;
import dev.phantom.core.extension.PhantomExtension;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.hud.HudAnchor;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudWidget;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;

/**
 * Example PHANTOM extension: a HUD timer of how long you have been in the current world, a break reminder,
 * and a palette command to restart the timer. Uses only the public core API, with the permissions it declares
 * in fabric.mod.json (modules, events, notifications, commands).
 */
public final class SessionTimerExtension implements PhantomExtension {
	@Override
	public void onRegister(ExtensionContext context) {
		SessionTimerModule module = new SessionTimerModule(context);
		context.registerModule(module);
		context.subscribe(ContextChangedEvent.class, e -> {
			if (e.worldChanged()) {
				module.restart();
			}
		});
		context.registerCommand(new Command("session_timer.restart", "Restart session timer", "Session Timer", List.of("time", "break"), module::restart, null));
	}

	public static final class SessionTimerModule extends Module {
		public final NumberSetting reminder = addSetting(new NumberSetting("reminder", "Break reminder (minutes)", "Notify after this many minutes in a world. 0 = off.", 60, 0, 240, 5));
		private final HudAnchor anchor = hudAnchor("timer", 0.005, 0.95);
		private final ExtensionContext extension;
		private long startedAt = System.currentTimeMillis();
		private boolean reminded;

		SessionTimerModule(ExtensionContext extension) {
			super(ModuleDescriptor.builder("session_timer.timer", "Session Timer", ModuleCategory.EXTENSIONS)
					.description("Shows how long you have been in the current world and reminds you to take a break.")
					.enabledByDefault(true)
					.build());
			this.extension = extension;
		}

		void restart() {
			startedAt = System.currentTimeMillis();
			reminded = false;
		}

		String text() {
			Duration d = Duration.ofMillis(System.currentTimeMillis() - startedAt);
			return String.format("⏱ %d:%02d:%02d", d.toHours(), d.toMinutesPart(), d.toSecondsPart());
		}

		@Override
		protected void onInitialize() {
			context().services().require(HudManager.class).register(new HudWidget("session_timer.timer.hud", "Session Timer", this, anchor) {
				@Override
				public int[] measure(Canvas canvas, GameSnapshot game) {
					return new int[] {canvas.textWidth(text()) + 12, canvas.lineHeight() + 8};
				}

				@Override
				public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
					int minutes = reminder.get().intValue();

					if (minutes > 0 && !reminded && System.currentTimeMillis() - startedAt > minutes * 60_000L) {
						reminded = true;
						extension.notify("Time for a break?", "You have been playing for " + minutes + " minutes.");
					}

					canvas.roundPanel(x, y, width, height, Colors.withAlpha(PhantomTheme.surface(), 0.7f));
					canvas.text(text(), x + 6, y + 4, PhantomTheme.text(), false);
				}
			});
		}
	}
}
