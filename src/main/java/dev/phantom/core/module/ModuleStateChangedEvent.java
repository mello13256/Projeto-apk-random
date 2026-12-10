package dev.phantom.core.module;

/** Posted after a module has been enabled or disabled. */
public record ModuleStateChangedEvent(Module module, boolean enabled) {
}
