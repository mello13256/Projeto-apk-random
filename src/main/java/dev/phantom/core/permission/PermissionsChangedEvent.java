package dev.phantom.core.permission;

/** Posted after the active capability grant changes. Module enforcement reacts to this. */
public record PermissionsChangedEvent(CapabilityGrant previous, CapabilityGrant current) {
}
