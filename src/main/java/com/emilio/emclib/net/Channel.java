package com.emilio.emclib.net;

import com.emilio.emclib.platform.NetPlatform;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The packets of one mod. List them all, then {@link #register()} once from the mod's initializer (on Forge, from its
 * constructor: channels are closed after that). Client handlers go through {@code ClientNet.receive}.
 */
public final class Channel {
	public final String modId;
	public final List<ToClient<?>> toClient = new ArrayList<>();
	public final List<ToServer<?>> toServer = new ArrayList<>();
	private boolean registered;

	Channel(String modId) {
		this.modId = modId;
	}

	public <T extends CustomPacketPayload> Channel toClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		this.toClient.add(new ToClient<>(type, codec));
		return this;
	}

	public <T extends CustomPacketPayload> Channel toServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
			BiConsumer<ServerPlayer, T> handler) {
		this.toServer.add(new ToServer<>(type, codec, handler));
		return this;
	}

	public void register() {
		if (this.registered) {
			throw new IllegalStateException("Channel of " + this.modId + " registered twice");
		}
		this.registered = true;
		NetPlatform.register(this);
	}

	public record ToClient<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
	}

	public record ToServer<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
			BiConsumer<ServerPlayer, T> handler) {
	}
}
