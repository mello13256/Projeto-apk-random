package dev.phantom.core.companion;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * Messages between the PHANTOM client and the Phantom Server Companion. Each payload carries one
 * JSON string; decoding never throws (malformed input yields {@link Optional#empty()}).
 */
public final class CompanionProtocol {
	public static final int VERSION = 1;
	public static final int MAX_LENGTH = 8192;

	/** Client → server, sent once after joining. */
	public record Hello(int protocol, String clientVersion) {
	}

	/** Server → client: the capabilities granted to this player right now. */
	public record Capabilities(int protocol, Set<String> granted) {
		public Capabilities {
			granted = Set.copyOf(granted);
		}
	}

	/** Client → server: request to turn a server-applied ability on or off (e.g. "flight"). */
	public record AbilityRequest(String ability, boolean enabled) {
	}

	private CompanionProtocol() {
	}

	public static String encode(Hello hello) {
		JsonObject o = new JsonObject();
		o.addProperty("protocol", hello.protocol());
		o.addProperty("client", hello.clientVersion());
		return o.toString();
	}

	public static String encode(Capabilities caps) {
		JsonObject o = new JsonObject();
		o.addProperty("protocol", caps.protocol());
		JsonArray array = new JsonArray();
		caps.granted().stream().sorted().forEach(array::add);
		o.add("granted", array);
		return o.toString();
	}

	public static String encode(AbilityRequest request) {
		JsonObject o = new JsonObject();
		o.addProperty("ability", request.ability());
		o.addProperty("enabled", request.enabled());
		return o.toString();
	}

	private static Optional<JsonObject> object(String text) {
		if (text == null || text.length() > MAX_LENGTH) {
			return Optional.empty();
		}

		try {
			JsonElement e = JsonParser.parseString(text);
			return e != null && e.isJsonObject() ? Optional.of(e.getAsJsonObject()) : Optional.empty();
		} catch (JsonParseException e) {
			return Optional.empty();
		}
	}

	public static Optional<Hello> decodeHello(String text) {
		return object(text).flatMap(o -> {
			try {
				return Optional.of(new Hello(o.get("protocol").getAsInt(), o.has("client") ? o.get("client").getAsString() : "?"));
			} catch (RuntimeException e) {
				return Optional.empty();
			}
		});
	}

	public static Optional<Capabilities> decodeCapabilities(String text) {
		return object(text).flatMap(o -> {
			try {
				Set<String> granted = new LinkedHashSet<>();

				for (JsonElement e : o.getAsJsonArray("granted")) {
					granted.add(e.getAsString());
				}

				return Optional.of(new Capabilities(o.get("protocol").getAsInt(), granted));
			} catch (RuntimeException e) {
				return Optional.empty();
			}
		});
	}

	public static Optional<AbilityRequest> decodeAbility(String text) {
		return object(text).flatMap(o -> {
			try {
				return Optional.of(new AbilityRequest(o.get("ability").getAsString(), o.get("enabled").getAsBoolean()));
			} catch (RuntimeException e) {
				return Optional.empty();
			}
		});
	}
}
