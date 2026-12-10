package com.emilio.emclib.platform;

import com.emilio.emclib.net.Channel;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.Collection;

/** The few things the loader does for us. */
public final class NetPlatform {
	private NetPlatform() {
	}

	public static void register(Channel channel) {
		for (Channel.ToClient<?> packet : channel.toClient) {
			toClient(packet);
		}
		for (Channel.ToServer<?> packet : channel.toServer) {
			toServer(packet);
		}
	}

	private static <T extends CustomPacketPayload> void toClient(Channel.ToClient<T> packet) {
		PayloadTypeRegistry.clientboundPlay().register(packet.type(), cast(packet.codec()));
	}

	private static <T extends CustomPacketPayload> void toServer(Channel.ToServer<T> packet) {
		PayloadTypeRegistry.serverboundPlay().register(packet.type(), cast(packet.codec()));
		ServerPlayNetworking.registerGlobalReceiver(packet.type(), (payload, context) -> packet.handler().accept(context.player(), payload));
	}

	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}

	public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return ServerPlayNetworking.canSend(player, type);
	}

	public static Collection<ServerPlayer> tracking(Entity entity) {
		return PlayerLookup.tracking(entity);
	}

	@SuppressWarnings("unchecked")
	private static <T> StreamCodec<RegistryFriendlyByteBuf, T> cast(StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		return (StreamCodec<RegistryFriendlyByteBuf, T>) codec;
	}
}
