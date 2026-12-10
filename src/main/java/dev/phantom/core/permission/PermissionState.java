package dev.phantom.core.permission;

/** Operational state of a module, as defined by the PHANTOM permission model. */
public enum PermissionState {
	/** A verified capability grant covers every capability the module requires. */
	AUTHORIZED,
	/** The module runs entirely on the local client and touches no unauthorized server state. */
	LOCAL_ONLY,
	/** A required authorization is missing; the module must stay disabled. */
	RESTRICTED;

	public boolean allowsOperation() {
		return this != RESTRICTED;
	}
}
