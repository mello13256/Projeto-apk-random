package dev.phantom.server;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

import dev.phantom.core.companion.CompanionPolicy;
import dev.phantom.core.companion.CompanionProtocol;
import dev.phantom.core.storage.AtomicFiles;
import dev.phantom.modules.advantage.AdvantageModules;
import dev.phantom.net.PhantomPayloads;

/**
 * Phantom Server Companion. Runs wherever the PHANTOM jar is installed on a server (dedicated or
 * integrated/LAN) and lets the owner grant PHANTOM capabilities per player through
 * {@code config/phantom-companion.json}. Abilities that change the server (flight) are applied
 * here, after re-checking the capability on every request.
 */
public final class PhantomCompanion implements ModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("PHANTOM Companion");
	private static final List<String> KNOWN = List.of(AdvantageModules.FLIGHT, AdvantageModules.AUTO_TOOL, AdvantageModules.ENTITIES_THROUGH_WALLS,
			AdvantageModules.AUTO_FISH, AdvantageModules.INVENTORY_SORT);

	private final Path configFile = FabricLoader.getInstance().getConfigDir().resolve("phantom-companion.json");
	private final Set<UUID> phantomClients = ConcurrentHashMap.newKeySet();
	/** Players whose flight this companion enabled; only those are removed again. */
	private final Set<UUID> flightGranted = ConcurrentHashMap.newKeySet();
	private volatile CompanionPolicy policy = CompanionPolicy.denyAll(KNOWN);

	@Override
	public void onInitialize() {
		PhantomPayloads.register();
		loadPolicy();

		ServerPlayNetworking.registerGlobalReceiver(PhantomPayloads.Hello.TYPE, (payload, context) -> {
			CompanionProtocol.decodeHello(payload.json()).ifPresent(hello -> {
				phantomClients.add(context.player().getUUID());
				sendCapabilities(context.server(), context.player());
			});
		});

		ServerPlayNetworking.registerGlobalReceiver(PhantomPayloads.Ability.TYPE, (payload, context) ->
				CompanionProtocol.decodeAbility(payload.json()).ifPresent(request -> handleAbility(context.server(), context.player(), request)));

		ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> {
			phantomClients.remove(listener.player.getUUID());
			flightGranted.remove(listener.player.getUUID());
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> dispatcher.register(
				Commands.literal("phantom")
						// 26.4 only accepts permission predicates it can inspect: plain lambdas throw when the command tree is built.
						.requires(net.fabricmc.fabric.api.permission.v1.PermissionPredicates.require(net.minecraft.resources.Identifier.fromNamespaceAndPath("phantom", "command/admin"), net.minecraft.server.permissions.PermissionLevel.GAMEMASTERS))
						.then(Commands.literal("reload").executes(ctx -> {
							List<String> problems = loadPolicy();
							MinecraftServer server = ctx.getSource().getServer();
							server.getPlayerList().getPlayers().forEach(p -> {
								if (phantomClients.contains(p.getUUID())) {
									sendCapabilities(server, p);
								}
							});
							ctx.getSource().sendSuccess(() -> Component.literal("PHANTOM policy reloaded"
									+ (problems.isEmpty() ? "" : " with " + problems.size() + " problem(s): " + String.join("; ", problems))), true);
							return 1;
						}))
						.then(Commands.literal("status").executes(ctx -> {
							StringBuilder out = new StringBuilder("PHANTOM Companion - protocol " + CompanionProtocol.VERSION + "\n");
							policy.rules().forEach((cap, rule) -> out.append(cap).append(": ").append(rule.getClass().getSimpleName()).append('\n'));
							out.append(phantomClients.size()).append(" PHANTOM client(s) online");
							ctx.getSource().sendSuccess(() -> Component.literal(out.toString()), false);
							return 1;
						}))));

		LOGGER.info("PHANTOM Companion ready ({} capability rule(s))", policy.rules().size());
	}

	private Set<String> granted(MinecraftServer server, ServerPlayer player) {
		return policy.grantedFor(player.getScoreboardName(), server.getPlayerList().isOp(player.nameAndId()));
	}

	private void sendCapabilities(MinecraftServer server, ServerPlayer player) {
		Set<String> granted = granted(server, player);

		if (!granted.contains(AdvantageModules.FLIGHT)) {
			setFlight(player, false);
		}

		if (ServerPlayNetworking.canSend(player, PhantomPayloads.Capabilities.TYPE)) {
			ServerPlayNetworking.send(player, new PhantomPayloads.Capabilities(
					CompanionProtocol.encode(new CompanionProtocol.Capabilities(CompanionProtocol.VERSION, granted))));
		}
	}

	private void handleAbility(MinecraftServer server, ServerPlayer player, CompanionProtocol.AbilityRequest request) {
		if (!"flight".equals(request.ability())) {
			return;
		}

		if (request.enabled() && !granted(server, player).contains(AdvantageModules.FLIGHT)) {
			LOGGER.warn("{} requested flight without authorization", player.getScoreboardName());
			sendCapabilities(server, player);
			return;
		}

		setFlight(player, request.enabled());
	}

	private void setFlight(ServerPlayer player, boolean allowed) {
		if (player.isCreative() || player.isSpectator()) {
			return;
		}

		if (allowed) {
			flightGranted.add(player.getUUID());
		} else if (!flightGranted.remove(player.getUUID())) {
			return;
		}

		player.getAbilities().mayfly = allowed;

		if (!allowed) {
			player.getAbilities().flying = false;
		}

		player.onUpdateAbilities();
	}

	/** Loads the policy, creating a deny-all file on first start. Returns problems found. */
	private List<String> loadPolicy() {
		List<String> problems = new ArrayList<>();

		try {
			if (!Files.exists(configFile)) {
				policy = CompanionPolicy.denyAll(KNOWN);
				AtomicFiles.write(configFile, new GsonBuilder().setPrettyPrinting().create().toJson(policy.toJson()));
				LOGGER.info("Created {} - every capability is denied until you allow it", configFile.getFileName());
				return problems;
			}

			JsonElement root = JsonParser.parseString(Files.readString(configFile, StandardCharsets.UTF_8));

			if (!root.isJsonObject()) {
				throw new JsonParseException("root is not an object");
			}

			policy = CompanionPolicy.parse(root.getAsJsonObject(), problems);
		} catch (IOException | JsonParseException e) {
			problems.add("unreadable config, everything denied: " + e.getMessage());
			policy = CompanionPolicy.denyAll(KNOWN);
		}

		problems.forEach(p -> LOGGER.warn("phantom-companion.json: {}", p));
		return problems;
	}

	/** Exposed for diagnostics: which capabilities each listed rule grants for an op. */
	Map<String, CompanionPolicy.Rule> rules() {
		return policy.rules();
	}

	Set<String> knownCapabilities() {
		return new HashSet<>(KNOWN);
	}
}
