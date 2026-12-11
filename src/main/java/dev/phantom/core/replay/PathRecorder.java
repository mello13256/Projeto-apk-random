package dev.phantom.core.replay;

import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.storage.JsonStore;
import dev.phantom.core.world.WaypointStore;

/**
 * Records where you went during a session (one point when you move half a block, or every 5 s), plus events
 * such as dimension changes and deaths. Recordings are exported to {@code config/phantom/replays/}.
 */
public final class PathRecorder {
	private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").withZone(ZoneId.systemDefault());

	private final Path dir;
	private final PhantomLogger logger;
	private PathRecording current;
	private PathRecording lastFinished;

	public PathRecorder(Path dir, PhantomLogger logger) {
		this.dir = dir;
		this.logger = logger;
	}

	public synchronized boolean recording() {
		return current != null;
	}

	public synchronized PathRecording current() {
		return current;
	}

	/** The recording shown on maps: the running one, or the last finished one. */
	public synchronized PathRecording shown() {
		return current != null ? current : lastFinished;
	}

	public synchronized void start(String world, long now) {
		if (current == null) {
			current = new PathRecording(world, now);
		}
	}

	/** Stops and returns the finished recording (null if none was running). */
	public synchronized PathRecording stop(long now) {
		PathRecording done = current;

		if (done != null) {
			done.end(now);
			lastFinished = done;
			current = null;
		}

		return done;
	}

	public synchronized void clearShown() {
		lastFinished = null;
	}

	/** @return true when a point was stored. */
	public synchronized boolean sample(long now, double x, double y, double z, String dimension) {
		if (current == null) {
			return false;
		}

		PathRecording.Point last = current.last();

		if (last != null && last.dimension().equals(dimension)) {
			double moved = Math.abs(last.x() - x) + Math.abs(last.y() - y) + Math.abs(last.z() - z);

			if (moved < 0.5 && now - last.time() < 5_000) {
				return false;
			}
		} else if (last != null) {
			current.add(new PathRecording.Event(now, "dimension", last.dimension() + " → " + dimension, x, y, z));
		}

		if (!current.add(new PathRecording.Point(now, x, y, z, dimension))) {
			stop(now);
			logger.warn("Path recording reached " + PathRecording.MAX_POINTS + " points and stopped");
			return false;
		}

		return true;
	}

	public synchronized void event(long now, String type, String text, double x, double y, double z) {
		if (current != null) {
			current.add(new PathRecording.Event(now, type, text, x, y, z));
		}
	}

	/** Writes a recording as JSON and returns the file, or null on failure. */
	public Path export(PathRecording recording) {
		Path file = dir.resolve(WaypointStore.folderName(recording.world()) + "_" + FILE_TIME.format(Instant.ofEpochMilli(recording.started())) + ".json");
		return new JsonStore(file, logger).write(recording.toJson()) ? file : null;
	}
}
