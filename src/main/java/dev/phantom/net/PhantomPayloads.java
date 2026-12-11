package dev.phantom.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/**
 * Play-phase payloads between client and Server Companion. Each carries one JSON string,
 * encoded/decoded by {@code dev.phantom.core.companion.CompanionProtocol}. Codec pattern taken
 * from Fabric API 0.169.3+26.4's own networking test mod.
 */
public final class PhantomPayloads {
	private PhantomPayloads() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("phantom", path);
	}

	public record Hello(String json) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Hello> TYPE = new Type<>(id("hello"));
		public static final StreamCodec<FriendlyByteBuf, Hello> CODEC = ByteBufCodecs.STRING_UTF8.map(Hello::new, Hello::json).cast();

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record Capabilities(String json) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Capabilities> TYPE = new Type<>(id("capabilities"));
		public static final StreamCodec<FriendlyByteBuf, Capabilities> CODEC = ByteBufCodecs.STRING_UTF8.map(Capabilities::new, Capabilities::json).cast();

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record Ability(String json) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Ability> TYPE = new Type<>(id("ability"));
		public static final StreamCodec<FriendlyByteBuf, Ability> CODEC = ByteBufCodecs.STRING_UTF8.map(Ability::new, Ability::json).cast();

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Must run on both client and server, before any connection. */
	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Hello.TYPE, Hello.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Capabilities.TYPE, Capabilities.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Ability.TYPE, Ability.CODEC);
	}
}
