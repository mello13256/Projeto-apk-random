package dev.phantom.client.game;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.entity.EntityObservations;
import dev.phantom.core.entity.ObservedEntity;
import dev.phantom.core.entity.ObservedEntity.Category;
import dev.phantom.modules.advantage.EntityAwarenessModule;
import dev.phantom.modules.entities.EntityObserverModule;

/**
 * Builds the entity list from entities the client already tracks for rendering. Runs every
 * fourth tick (5 Hz) while Entity Observer is enabled. Entities out of line of sight are skipped
 * unless the authorized Entity Awareness module is enabled.
 */
public final class EntityScanner {
	private final PhantomCore core;
	private final EntityObserverModule observer;
	private final EntityAwarenessModule awareness;
	private final EntityObservations observations;
	private int ticks;

	public EntityScanner(PhantomCore core, EntityObserverModule observer, EntityAwarenessModule awareness) {
		this.core = core;
		this.observer = observer;
		this.awareness = awareness;
		this.observations = core.services().require(EntityObservations.class);
	}

	public void tick(Minecraft mc) {
		if (!observer.isEnabled() || mc.player == null || mc.level == null) {
			observations.clear();
			return;
		}

		if (++ticks % 4 != 0) {
			return;
		}

		LocalPlayer self = mc.player;
		double range = observer.range.get();
		boolean throughWalls = awareness.isEnabled();
		List<ObservedEntity> found = new ArrayList<>();

		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity == self || !entity.isAlive() || entity.isInvisible()) {
				continue;
			}

			double distance = self.distanceTo(entity);

			if (distance > range) {
				continue;
			}

			Category category = category(entity);

			if (!observer.includes(category)) {
				continue;
			}

			boolean visible = self.hasLineOfSight(entity);

			if (!visible && !throughWalls) {
				continue;
			}

			float health = -1;
			float max = -1;

			if (entity instanceof LivingEntity living) {
				health = living.getHealth();
				max = living.getMaxHealth();
			}

			found.add(new ObservedEntity(entity.getId(), entity.getName().getString(), category, distance, health, max, visible));
		}

		found.sort(Comparator.comparingDouble(ObservedEntity::distance));
		observations.publish(found);
	}

	static Category category(Entity entity) {
		if (entity instanceof Player) {
			return Category.PLAYER;
		}

		return switch (entity.getType().getCategory()) {
			case MONSTER -> Category.HOSTILE;
			case CREATURE, AXOLOTLS -> Category.PASSIVE;
			case WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE -> Category.WATER;
			case AMBIENT -> Category.AMBIENT;
			default -> Category.OTHER;
		};
	}
}
