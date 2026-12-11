package dev.phantom.core.perf;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Locale;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.compat.ModInfo;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.storage.AtomicFiles;

/** Writes a plain-text performance report that can be attached to bug reports. */
public final class PerformanceReport {
	private PerformanceReport() {
	}

	public static String build(PhantomCore core, FrameTimeRecorder frames, Profiler profiler, Instant now) {
		FrameTimeRecorder.Stats s = frames.stats();
		GameSnapshot g = core.hud().game();
		StringBuilder out = new StringBuilder();
		out.append("PHANTOM performance report\n");
		out.append("Generated: ").append(now).append('\n');
		out.append("Minecraft: ").append(core.compatibility().minecraftVersion()).append('\n');
		out.append("Java: ").append(System.getProperty("java.version")).append(" (").append(System.getProperty("java.vendor")).append(")\n");
		out.append("Context: ").append(core.context().current()).append('\n');
		out.append("Profile: ").append(core.profiles().active()).append("\n\n");
		out.append("== Frames (last ").append(s.samples()).append(") ==\n");
		out.append(String.format(Locale.ROOT, "Average FPS: %.1f%n1%% low FPS: %.1f%nFrame time avg/median/p99/max: %.2f / %.2f / %.2f / %.2f ms%n",
				s.averageFps(), s.onePercentLowFps(), s.averageMs(), s.medianMs(), s.p99Ms(), s.maxMs()));
		out.append("Stutters in window: ").append(s.stutters()).append(" (total since start: ").append(frames.totalStutters()).append(")\n\n");
		out.append("== Memory ==\n");
		out.append(String.format(Locale.ROOT, "Heap used: %d MB of %d MB%n%n", g.memoryUsedBytes() >> 20, g.memoryMaxBytes() >> 20));
		out.append("== PHANTOM cost by owner (").append(String.format(Locale.ROOT, "%.0f", profiler.windowSeconds())).append(" s) ==\n");

		for (Profiler.Entry e : profiler.entries()) {
			out.append(String.format(Locale.ROOT, "%-40s %10d calls %10.3f ms total %8.2f us avg%n", e.owner(), e.calls(), e.totalNanos() / 1e6, e.averageMicros()));
		}

		out.append("\n== Mods (").append(core.compatibility().mods().size()).append(") ==\n");

		for (ModInfo mod : core.compatibility().mods()) {
			out.append(mod.id()).append(' ').append(mod.version()).append('\n');
		}

		return out.toString();
	}

	public static Path write(PhantomCore core, FrameTimeRecorder frames, Profiler profiler) throws IOException {
		Instant now = core.clock().instant();
		Path file = core.configDir().resolve("reports").resolve("performance-" + now.toString().replace(':', '-').replace('.', '-') + ".txt");
		AtomicFiles.write(file, build(core, frames, profiler, now));
		return file;
	}
}
