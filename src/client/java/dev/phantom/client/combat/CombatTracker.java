package dev.phantom.client.combat;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

import dev.phantom.client.PhantomHooks;
import dev.phantom.core.PhantomCore;
import dev.phantom.core.command.Command;
import dev.phantom.core.combat.CombatStats;
import dev.phantom.modules.advantage.CombatLabModule;

/** Feeds Combat Lab from the player's own clicks, hits and health. Observes only; never cancels anything. */
public final class CombatTracker {
	private static final int DAMAGE_WINDOW_TICKS = 10;

	private final CombatLabModule module;
	private LivingEntity target;
	private float targetHealth;
	private int targetTicks;
	private float lastHealth = -1;

	public CombatTracker(PhantomCore core, CombatLabModule module) {
		this.module = module;
		CombatStats stats = module.stats();
		PhantomHooks.onAttackClick(() -> {
			if (module.isEnabled()) {
				stats.click(System.currentTimeMillis());
			}
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			Minecraft mc = Minecraft.getInstance();

			if (level.isClientSide() && module.isEnabled() && player == mc.player) {
				double reach = Math.sqrt(entity.getBoundingBox().distanceToSqr(player.getEyePosition()));
				stats.hit(System.currentTimeMillis(), reach);

				if (entity instanceof LivingEntity living) {
					target = living;
					targetHealth = living.getHealth();
					targetTicks = 0;
				}
			}

			return InteractionResult.PASS;
		});

		core.commands().register(new Command("combat.reset", "Reset combat statistics", "Combat", List.of("cps", "reach", "pvp"), stats::reset, module::isEnabled));
	}

	public void tick(Minecraft mc) {
		if (!module.isEnabled() || mc.player == null) {
			target = null;
			lastHealth = -1;
			return;
		}

		long now = System.currentTimeMillis();
		float health = mc.player.getHealth();

		if (lastHealth >= 0 && health < lastHealth) {
			module.stats().taken(now, lastHealth - health);
		}

		lastHealth = health;

		if (target != null) {
			float h = target.getHealth();

			if (h < targetHealth) {
				module.stats().dealt(now, targetHealth - h);
				target = null;
			} else if (++targetTicks > DAMAGE_WINDOW_TICKS || target.isRemoved()) {
				target = null;
			}
		}
	}
}
