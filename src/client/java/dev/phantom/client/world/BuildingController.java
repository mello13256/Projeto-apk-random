package dev.phantom.client.world;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.building.BlockTally;
import dev.phantom.core.building.Selection;
import dev.phantom.core.command.Command;
import dev.phantom.modules.building.BuildingSuiteModule;

/** Palette commands of the Building Suite that need the game: target block and block reads. */
public final class BuildingController {
	private BuildingController() {
	}

	public static void register(PhantomCore core, BuildingSuiteModule module) {
		java.util.function.BooleanSupplier ready = () -> module.isEnabled() && Minecraft.getInstance().level != null;

		for (int i = 1; i <= 2; i++) {
			int index = i;
			core.commands().register(new Command("building.corner" + i, "Set corner " + i + " (block you look at)", "Building", List.of("pos" + i, "select", "measure"),
					() -> setCorner(core, module, index), ready));
		}

		core.commands().register(new Command("building.clear", "Clear selection", "Building", List.of("deselect"), module::clear, ready));
		core.commands().register(new Command("building.count", "Count blocks in selection", "Building", List.of("materials", "blocks", "volume"),
				() -> count(core, module), () -> ready.getAsBoolean() && module.selection() != null));
	}

	private static BlockPos target(Minecraft mc) {
		if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			return hit.getBlockPos();
		}

		return mc.player.blockPosition();
	}

	private static void setCorner(PhantomCore core, BuildingSuiteModule module, int index) {
		Minecraft mc = Minecraft.getInstance();

		if (mc.player == null) {
			return;
		}

		BlockPos pos = target(mc);
		module.setCorner(index, pos.getX(), pos.getY(), pos.getZ());
		Selection s = module.selection();
		core.notifications().info("Corner " + index + " set", pos.getX() + " " + pos.getY() + " " + pos.getZ() + (module.corner(1) != null && module.corner(2) != null ? "  ·  " + s.describe() : ""));
	}

	private static void count(PhantomCore core, BuildingSuiteModule module) {
		Minecraft mc = Minecraft.getInstance();
		Selection s = module.selection();

		if (mc.level == null || s == null) {
			return;
		}

		if (s.volume() > BuildingSuiteModule.MAX_COUNT_VOLUME) {
			core.notifications().warn("Selection too large", "Counting is limited to " + BuildingSuiteModule.MAX_COUNT_VOLUME + " blocks (this one has " + s.volume() + ").");
			return;
		}

		BlockTally tally = new BlockTally();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int unloaded = 0;

		for (int x = s.minX(); x <= s.maxX(); x++) {
			for (int z = s.minZ(); z <= s.maxZ(); z++) {
				if (!mc.level.hasChunk(Math.floorDiv(x, 16), Math.floorDiv(z, 16))) {
					unloaded += s.sizeY();
					continue;
				}

				for (int y = s.minY(); y <= s.maxY(); y++) {
					BlockState state = mc.level.getBlockState(pos.set(x, y, z));

					if (!state.isAir()) {
						tally.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
					}
				}
			}
		}

		module.setCount(tally);
		core.notifications().info("Blocks counted", String.format(java.util.Locale.ROOT, "%,d blocks, %d types", tally.total(), tally.sorted().size())
				+ (unloaded > 0 ? String.format(java.util.Locale.ROOT, " (%,d in unloaded chunks skipped)", unloaded) : ""));
	}
}
