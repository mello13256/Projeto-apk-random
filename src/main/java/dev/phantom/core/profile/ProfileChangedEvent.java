package dev.phantom.core.profile;

/** Posted after the active profile changed and its configuration was applied. */
public record ProfileChangedEvent(String previous, String current, boolean automatic) {
}
