package dev.phantom.client.advantage;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import dev.phantom.core.PhantomCore;
import dev.phantom.modules.advantage.AutoFishModule;

/**
 * Auto Fish. A bite is recognised the way a player sees it: the bobber, resting in water, is suddenly pulled
 * under. The module only runs while its capability is granted (singleplayer, or a server's companion).
 */
public final class AutoFishController {
	private static final double BITE_DROP = 0.1;
	private static final int SETTLE_TICKS = 20;

	private final PhantomCore core;
	private final AutoFishModule module;
	private int tick;
	private int inWaterTicks;
	private double lastHookY = Double.NaN;
	private int reelAt = -1;
	private int recastAt = -1;

	public AutoFishController(PhantomCore core, AutoFishModule module) {
		this.core = core;
		this.module = module;
	}

	private void reset() {
		inWaterTicks = 0;
		lastHookY = Double.NaN;
		reelAt = -1;
	}

	public void tick(Minecraft mc) {
		tick++;

		if (!module.isEnabled() || mc.player == null || mc.gameMode == null || mc.gui.screen() != null) {
			reset();
			recastAt = -1;
			return;
		}

		ItemStack held = mc.player.getMainHandItem();

		if (held.getItem() != Items.FISHING_ROD) {
			reset();
			recastAt = -1;
			return;
		}

		FishingHook hook = mc.player.fishing;

		if (hook == null) {
			reset();

			if (recastAt >= 0 && tick >= recastAt) {
				recastAt = -1;

				if (module.protectRod.get() && held.isDamageableItem() && held.getMaxDamage() - held.getDamageValue() <= 3) {
					core.notifications().warn("Auto Fish stopped", "Your rod is about to break.");
					return;
				}

				mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
			}

			return;
		}

		if (reelAt >= 0) {
			if (tick >= reelAt) {
				mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
				module.caught();
				reset();

				if (module.recast.get()) {
					recastAt = tick + module.recastDelay.get().intValue();
				}
			}

			return;
		}

		double y = hook.getY();

		if (hook.isInWater()) {
			inWaterTicks++;

			if (inWaterTicks > SETTLE_TICKS && !Double.isNaN(lastHookY) && lastHookY - y > BITE_DROP) {
				reelAt = tick + 2;
			}
		} else {
			inWaterTicks = 0;
		}

		lastHookY = y;
	}
}
