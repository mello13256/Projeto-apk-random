package dev.phantom.core.module;

import java.util.ArrayList;
import java.util.List;

import dev.phantom.core.permission.CapabilityRequirement;
import dev.phantom.core.setting.BooleanSetting;

/** Configurable module used by the tests. */
class TestModule extends Module {
	final List<String> calls = new ArrayList<>();
	final List<String> received = new ArrayList<>();
	final BooleanSetting flag = addSetting(new BooleanSetting("flag", "Flag", "Test flag", false));
	boolean failOnInit;
	boolean failOnEnable;
	boolean failOnDisable;

	TestModule(String id, String... deps) {
		this(id, CapabilityRequirement.LOCAL, deps);
	}

	TestModule(String id, CapabilityRequirement requirement, String... deps) {
		super(build(id, requirement, deps));
	}

	private static ModuleDescriptor build(String id, CapabilityRequirement requirement, String... deps) {
		ModuleDescriptor.Builder builder = ModuleDescriptor.builder(id, id, ModuleCategory.HUD).requires(requirement);

		for (String dep : deps) {
			builder.dependsOn(dep);
		}

		return builder.build();
	}

	@Override
	protected void onInitialize() {
		calls.add("init");

		if (failOnInit) {
			throw new IllegalStateException("init failure");
		}
	}

	@Override
	protected void onEnable() {
		calls.add("enable");
		listen(String.class, received::add);

		if (failOnEnable) {
			throw new IllegalStateException("enable failure");
		}
	}

	@Override
	protected void onDisable() {
		calls.add("disable");

		if (failOnDisable) {
			throw new IllegalStateException("disable failure");
		}
	}
}
