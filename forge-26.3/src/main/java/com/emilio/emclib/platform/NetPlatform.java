package com.emilio.emclib.platform;

import com.emilio.emclib.mixin.forge.ChunkMapAccessor;
import com.emilio.emclib.mixin.forge.TrackedEntityAccessor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.payload.PayloadFlow;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** The few things the loader does for us. Every mod gets its own optional channel, so players without it still join. */
public final class NetPlatform {
	private static final Map<CustomPacketPayload.Type<?>, net.minecraftforge.network.Channel<CustomPacketPayload>> CHANNELS = new ConcurrentHashMap<>();
	/** Filled by the client side; the server never touches client classes. */
	public static final Map<CustomPacketPayload.Type<?>, Consumer<CustomPacketPayload>> CLIENT_HANDLERS = new ConcurrentHashMap<>();

	private NetPlatform() {
	}

	public static void register(com.emilio.emclib.net.Channel spec) {
		var clientbound = ChannelBuilder.named(Identifier.fromNamespaceAndPath(spec.modId, "main")).optional().payloadChannel().play().clientbound();
		for (com.emilio.emclib.net.Channel.ToClient<?> packet : spec.toClient) {
			toClient(clientbound, packet);
		}
		var serverbound = clientbound.serverbound();
		for (com.emilio.emclib.net.Channel.ToServer<?> packet : spec.toServer) {
			toServer(serverbound, packet);
		}
		var channel = serverbound.build();
		spec.toClient.forEach(packet -> CHANNELS.put(packet.type(), channel));
		spec.toServer.forEach(packet -> CHANNELS.put(packet.type(), channel));
	}

	private static <T extends CustomPacketPayload> void toClient(PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow,
			com.emilio.emclib.net.Channel.ToClient<T> packet) {
		flow.addMain(packet.type(), cast(packet.codec()), (payload, context) -> {
			Consumer<CustomPacketPayload> handler = CLIENT_HANDLERS.get(payload.type());
			if (handler != null) {
				handler.accept(payload);
			}
		});
	}

	private static <T extends CustomPacketPayload> void toServer(PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow,
			com.emilio.emclib.net.Channel.ToServer<T> packet) {
		flow.addMain(packet.type(), cast(packet.codec()), (payload, context) -> {
			ServerPlayer player = context.getSender();
			if (player != null) {
				packet.handler().accept(player, payload);
			}
		});
	}

	public static net.minecraftforge.network.Channel<CustomPacketPayload> channel(CustomPacketPayload.Type<?> type) {
		return CHANNELS.get(type);
	}

	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		var channel = channel(payload.type());
		if (channel != null) {
			channel.send(payload, PacketDistributor.PLAYER.with(player));
		}
	}

	public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		var channel = channel(type);
		return channel != null && channel.isRemotePresent(player.connection.getConnection());
	}

	public static Collection<ServerPlayer> tracking(Entity entity) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return List.of();
		}
		Object tracked = ((ChunkMapAccessor) level.getChunkSource().chunkMap).emclib$entityMap().get(entity.getId());
		if (tracked == null) {
			return List.of();
		}
		List<ServerPlayer> players = new ArrayList<>();
		for (ServerPlayerConnection connection : ((TrackedEntityAccessor) tracked).emclib$seenBy()) {
			players.add(connection.getPlayer());
		}
		return players;
	}

	@SuppressWarnings("unchecked")
	private static <T> StreamCodec<RegistryFriendlyByteBuf, T> cast(StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		return (StreamCodec<RegistryFriendlyByteBuf, T>) codec;
	}
}
