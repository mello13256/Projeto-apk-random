package dev.phantom.core.replay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** A recorded session: the player's path plus notable events, kept in order of time. */
public final class PathRecording {
	public static final int MAX_POINTS = 20_000;

	public record Point(long time, double x, double y, double z, String dimension) {
	}

	public record Event(long time, String type, String text, double x, double y, double z) {
	}

	private final String world;
	private final long started;
	private final List<Point> points = new ArrayList<>();
	private final List<Event> events = new ArrayList<>();
	private long ended;

	public PathRecording(String world, long started) {
		this.world = world;
		this.started = started;
	}

	public String world() {
		return world;
	}

	public long started() {
		return started;
	}

	public long ended() {
		return ended;
	}

	void end(long now) {
		ended = now;
	}

	synchronized boolean add(Point p) {
		if (points.size() >= MAX_POINTS) {
			return false;
		}

		points.add(p);
		return true;
	}

	synchronized void add(Event e) {
		if (events.size() < 2_000) {
			events.add(e);
		}
	}

	public synchronized List<Point> points() {
		return Collections.unmodifiableList(new ArrayList<>(points));
	}

	/** The last {@code n} points (copying only those), for trails drawn every frame. */
	public synchronized List<Point> tail(int n) {
		return new ArrayList<>(points.subList(Math.max(0, points.size() - n), points.size()));
	}

	/** Visits every point under the lock without copying the whole route. */
	public synchronized void forEachPoint(java.util.function.Consumer<Point> visitor) {
		for (Point p : points) {
			visitor.accept(p);
		}
	}

	public synchronized int size() {
		return points.size();
	}

	public synchronized Point last() {
		return points.isEmpty() ? null : points.get(points.size() - 1);
	}

	public synchronized List<Event> events() {
		return List.copyOf(events);
	}

	/** Total horizontal + vertical distance travelled within each dimension, in blocks. */
	public synchronized double distance() {
		double total = 0;

		for (int i = 1; i < points.size(); i++) {
			Point a = points.get(i - 1);
			Point b = points.get(i);

			if (a.dimension().equals(b.dimension())) {
				total += Math.sqrt(Math.pow(b.x() - a.x(), 2) + Math.pow(b.y() - a.y(), 2) + Math.pow(b.z() - a.z(), 2));
			}
		}

		return total;
	}

	public synchronized JsonObject toJson() {
		JsonObject root = new JsonObject();
		root.addProperty("format", "phantom-path/1");
		root.addProperty("world", world);
		root.addProperty("started", started);
		root.addProperty("ended", ended);
		JsonArray pts = new JsonArray();

		for (Point p : points) {
			JsonArray a = new JsonArray();
			a.add(p.time() - started);
			a.add(Math.round(p.x() * 10) / 10.0);
			a.add(Math.round(p.y() * 10) / 10.0);
			a.add(Math.round(p.z() * 10) / 10.0);
			a.add(p.dimension());
			pts.add(a);
		}

		root.add("points", pts);
		JsonArray evs = new JsonArray();

		for (Event e : events) {
			JsonObject o = new JsonObject();
			o.addProperty("t", e.time() - started);
			o.addProperty("type", e.type());
			o.addProperty("text", e.text());
			o.addProperty("x", e.x());
			o.addProperty("y", e.y());
			o.addProperty("z", e.z());
			evs.add(o);
		}

		root.add("events", evs);
		return root;
	}
}
