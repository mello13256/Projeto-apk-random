package dev.phantom.client.replay;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.command.Command;
import dev.phantom.core.replay.PathRecorder;
import dev.phantom.core.replay.PathRecording;
import dev.phantom.modules.replay.PathRecorderModule;

/** Samples the player's position for the Path Recorder, detects deaths and world changes, exports on stop. */
public final class PathController {
	private final PhantomCore core;
	private final PathRecorderModule module;
	private final PathRecorder recorder;
	private String lastWorld = "";
	private boolean wasDead;
	private int ticks;

	public PathController(PhantomCore core, PathRecorderModule module) {
		this.core = core;
		this.module = module;
		this.recorder = module.recorder();
		core.commands().register(new Command("replay.start", "Start recording path", "Replay", List.of("record", "route", "track"),
				this::start, () -> module.isEnabled() && !recorder.recording() && Minecraft.getInstance().level != null));
		core.commands().register(new Command("replay.stop", "Stop recording and export", "Replay", List.of("record", "save route"),
				this::stopAndExport, recorder::recording));
		core.commands().register(new Command("replay.clear", "Hide last recorded path", "Replay", List.of("route"),
				recorder::clearShown, () -> !recorder.recording() && recorder.shown() != null));
	}

	private void start() {
		recorder.start(core.context().current().storageKey(), System.currentTimeMillis());
		core.notifications().info("Recording", "Your route is being recorded.");
	}

	private void stopAndExport() {
		PathRecording done = recorder.stop(System.currentTimeMillis());

		if (done == null || done.size() == 0) {
			return;
		}

		Path file = recorder.export(done);
		core.notifications().info("Recording saved", String.format(Locale.ROOT, "%d points, %.0f m", done.size(), done.distance())
				+ (file != null ? " → " + core.configDir().relativize(file) : " (export failed, see log)"));
	}

	public void tick(Minecraft mc) {
		String world = mc.level != null && mc.player != null ? core.context().current().storageKey() : "";

		if (!world.equals(lastWorld)) {
			if (recorder.recording()) {
				stopAndExport();
			}

			lastWorld = world;

			if (!world.isEmpty() && module.isEnabled() && module.autoStart.get()) {
				recorder.start(world, System.currentTimeMillis());
			}
		}

		if (world.isEmpty() || !recorder.recording()) {
			return;
		}

		if (!module.isEnabled()) {
			stopAndExport();
			return;
		}

		long now = System.currentTimeMillis();
		boolean dead = mc.player.isDeadOrDying();

		if (dead && !wasDead) {
			recorder.event(now, "death", "Died", mc.player.getX(), mc.player.getY(), mc.player.getZ());
		}

		wasDead = dead;

		if (++ticks % 10 == 0) {
			recorder.sample(now, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.level.dimension().identifier().toString());
		}
	}
}
