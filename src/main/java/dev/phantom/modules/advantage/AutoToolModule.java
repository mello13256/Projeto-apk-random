package dev.phantom.modules.advantage;

import dev.phantom.core.setting.BooleanSetting;

/** Selects the fastest hotbar tool for the block being mined. */
public final class AutoToolModule extends AdvantageModules.AdvantageModule {
	public static final String ID = "advantage.auto_tool";

	public final BooleanSetting restoreSlot = addSetting(new BooleanSetting("restore_slot", "Restore previous slot",
			"Switch back to the previously held slot when you stop mining.", true));

	public AutoToolModule() {
		super(AdvantageModules.descriptor(ID, "Auto Tool",
				"While you hold attack on a block, switches to the hotbar item that breaks it fastest.",
				AdvantageModules.AUTO_TOOL));
	}
}
