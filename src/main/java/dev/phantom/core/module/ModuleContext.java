package dev.phantom.core.module;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.permission.PermissionManager;
import dev.phantom.core.service.ServiceRegistry;

/** Everything a module may use. Modules receive this instead of reaching for globals. */
public record ModuleContext(EventBus events, ServiceRegistry services, PermissionManager permissions, PhantomLogger logger) {
}
