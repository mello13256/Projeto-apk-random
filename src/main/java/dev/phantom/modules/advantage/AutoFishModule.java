package dev.phantom.modules.advantage;

import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.NumberSetting;

/** Reels in when a fish bites and optionally casts again. Automation, so it needs authorization. */
public final class AutoFishModule extends AdvantageModules.AdvantageModule {
	public static final String ID = "advantage.auto_fish";

	public final BooleanSetting recast = addSetting(new BooleanSetting("recast", "Cast again", "Cast the rod again after reeling in.", true));
	public final NumberSetting recastDelay = addSetting(new NumberSetting("recast_delay", "Recast delay (ticks)", "Wait before casting again.", 15, 5, 60, 1));
	public final BooleanSetting protectRod = addSetting(new BooleanSetting("protect_rod", "Stop before the rod breaks", "Stop when the held rod has 3 or fewer uses left.", true));

	private int catches;

	public AutoFishModule() {
		super(AdvantageModules.descriptor(ID, "Auto Fish",
				"Reels in when the bobber is pulled under and casts again. Stops when you switch away from the rod.",
				AdvantageModules.AUTO_FISH));
	}

	public void caught() {
		catches++;
	}

	public int catches() {
		return catches;
	}
}
