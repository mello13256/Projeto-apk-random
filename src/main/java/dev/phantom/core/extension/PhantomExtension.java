package dev.phantom.core.extension;

/**
 * Entry point for Java extensions. A Fabric mod exposes it through the {@code phantom:extension}
 * entrypoint and declares metadata under {@code custom.phantom} in its fabric.mod.json.
 *
 * <p>Extensions run only after the user approves them in PHANTOM, and only receive the
 * capabilities they declared. This is a consent and API boundary, not a sandbox: Java offers no
 * in-process isolation since the Security Manager was removed, so approve only mods you trust.</p>
 */
public interface PhantomExtension {
	void onRegister(ExtensionContext context);
}
