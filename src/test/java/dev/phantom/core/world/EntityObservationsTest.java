package dev.phantom.core.world;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import dev.phantom.core.entity.EntityObservations;
import dev.phantom.core.entity.ObservedEntity;
import dev.phantom.core.entity.ObservedEntity.Category;

public class EntityObservationsTest {
	@Test
	public void countsPerCategory() {
		EntityObservations obs = new EntityObservations();
		obs.publish(List.of(
				new ObservedEntity(1, "Zombie", Category.HOSTILE, 3, 20, 20, true),
				new ObservedEntity(2, "Cow", Category.PASSIVE, 5, 10, 10, true),
				new ObservedEntity(3, "Skeleton", Category.HOSTILE, 9, 4, 20, false)));
		assertEquals(2, obs.count(Category.HOSTILE));
		assertEquals(1, obs.count(Category.PASSIVE));
		assertEquals(0, obs.count(Category.PLAYER));
		obs.clear();
		assertTrue(obs.entities().isEmpty());
	}
}
