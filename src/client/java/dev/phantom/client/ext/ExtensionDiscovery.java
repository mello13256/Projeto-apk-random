package dev.phantom.client.ext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.extension.ExtensionDescriptor;
import dev.phantom.core.extension.ExtensionManager;
import dev.phantom.core.extension.ExtensionPermission;
import dev.phantom.core.extension.PhantomExtension;

/**
 * Finds extensions through the {@code phantom:extension} entrypoint. Reading the list does not
 * instantiate anything: the entrypoint object is only created after the user approved it.
 */
public final class ExtensionDiscovery {
	public static final String ENTRYPOINT = "phantom:extension";

	private ExtensionDiscovery() {
	}

	public static List<ExtensionManager.Candidate> discover(PhantomLogger logger) {
		List<ExtensionManager.Candidate> candidates = new ArrayList<>();

		for (EntrypointContainer<PhantomExtension> container : FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT, PhantomExtension.class)) {
			ModMetadata meta = container.getProvider().getMetadata();
			int apiVersion = 0;
			Set<ExtensionPermission> permissions = new HashSet<>();
			Set<String> requires = new HashSet<>();
			CustomValue custom = meta.getCustomValue("phantom");

			if (custom != null && custom.getType() == CustomValue.CvType.OBJECT) {
				CustomValue.CvObject object = custom.getAsObject();
				CustomValue api = object.get("api_version");

				if (api != null && api.getType() == CustomValue.CvType.NUMBER) {
					apiVersion = api.getAsNumber().intValue();
				}

				readStrings(object.get("permissions")).forEach(name -> {
					try {
						permissions.add(ExtensionPermission.valueOf(name.toUpperCase(Locale.ROOT)));
					} catch (IllegalArgumentException e) {
						logger.warn("Extension " + meta.getId() + " declares unknown permission " + name);
					}
				});
				requires.addAll(readStrings(object.get("requires")));
			}

			ExtensionDescriptor descriptor = new ExtensionDescriptor(meta.getId(), meta.getName(), meta.getVersion().getFriendlyString(),
					apiVersion, permissions, requires);
			candidates.add(new ExtensionManager.Candidate(descriptor, container::getEntrypoint));
		}

		return candidates;
	}

	private static List<String> readStrings(CustomValue value) {
		List<String> result = new ArrayList<>();

		if (value != null && value.getType() == CustomValue.CvType.ARRAY) {
			for (CustomValue element : value.getAsArray()) {
				if (element.getType() == CustomValue.CvType.STRING) {
					result.add(element.getAsString());
				}
			}
		}

		return result;
	}
}
