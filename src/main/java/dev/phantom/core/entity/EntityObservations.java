package dev.phantom.core.entity;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Latest entity scan, published by the client layer once per tick and read by HUD/UI. */
public final class EntityObservations {
	private volatile List<ObservedEntity> entities = List.of();
	private volatile Map<ObservedEntity.Category, Integer> counts = Map.of();

	public void publish(List<ObservedEntity> sortedByDistance) {
		Map<ObservedEntity.Category, Integer> c = new EnumMap<>(ObservedEntity.Category.class);

		for (ObservedEntity e : sortedByDistance) {
			c.merge(e.category(), 1, Integer::sum);
		}

		this.entities = List.copyOf(sortedByDistance);
		this.counts = Map.copyOf(c);
	}

	public List<ObservedEntity> entities() {
		return entities;
	}

	public int count(ObservedEntity.Category category) {
		return counts.getOrDefault(category, 0);
	}

	public void clear() {
		entities = List.of();
		counts = Map.of();
	}
}
