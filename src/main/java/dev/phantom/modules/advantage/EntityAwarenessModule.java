package dev.phantom.modules.advantage;

/** Lets Entity Observer list entities that are not in line of sight. */
public final class EntityAwarenessModule extends AdvantageModules.AdvantageModule {
	public static final String ID = "advantage.entity_awareness";

	public EntityAwarenessModule() {
		super(AdvantageModules.descriptor(ID, "Entity Awareness",
				"Entity Observer also lists entities behind walls (still only those the server sent to your client).",
				AdvantageModules.ENTITIES_THROUGH_WALLS));
	}
}
