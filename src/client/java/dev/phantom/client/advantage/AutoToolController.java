package dev.phantom.client.advantage;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import dev.phantom.modules.advantage.AutoToolModule;

/** Client side of Auto Tool: picks the hotbar slot with the highest destroy speed for the targeted block. */
public final class AutoToolController {
	private final AutoToolModule module;
	private int previousSlot = -1;

	public AutoToolController(AutoToolModule module) {
		this.module = module;
	}

	public void tick(Minecraft mc) {
		if (!module.isEnabled() || mc.player == null || mc.level == null || mc.gui.screen() != null) {
			previousSlot = -1;
			return;
		}

		Inventory inventory = mc.player.getInventory();
		boolean mining = mc.options.keyAttack.isDown() && mc.hitResult instanceof BlockHitResult hit
				&& mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;

		if (!mining) {
			if (previousSlot >= 0 && module.restoreSlot.get()) {
				inventory.setSelectedSlot(previousSlot);
			}

			previousSlot = -1;
			return;
		}

		BlockState state = mc.level.getBlockState(((BlockHitResult) mc.hitResult).getBlockPos());
		int current = inventory.getSelectedSlot();
		int best = current;
		float bestSpeed = inventory.getItem(current).getDestroySpeed(state);

		for (int slot = 0; slot < Inventory.SELECTION_SIZE; slot++) {
			ItemStack stack = inventory.getItem(slot);
			float speed = stack.isEmpty() ? 1f : stack.getDestroySpeed(state);

			if (speed > bestSpeed) {
				bestSpeed = speed;
				best = slot;
			}
		}

		if (best != current) {
			if (previousSlot < 0) {
				previousSlot = current;
			}

			inventory.setSelectedSlot(best);
		}
	}
}
