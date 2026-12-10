package com.emilio.emclib.platform;

import com.emilio.emclib.mixin.forge.ChunkMapAccessor;
import com.emilio.emclib.mixin.forge.TrackedEntityAccessor;
import com.emilio.emclib.net.Channel;
import com.emilio.emclib.net.Payload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The few things the loader does for us. Every mod gets its own channel that players without it may skip. */
public final class NetPlatform {
	private static final String PROTOCOL = "1";
	private static final Map<ResourceLocation, SimpleChannel> CHANNELS = new ConcurrentHashMap<>();
	/** Filled by the client side; the server never touches client classes. */
	public static final Map<ResourceLocation, Consumer<Payload>> CLIENT_HANDLERS = new ConcurrentHashMap<>();

	private NetPlatform() {
	}

	public static void register(Channel spec) {
		SimpleChannel channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(spec.modId, "main"), () -> PROTOCOL,
				version -> version.equals(PROTOCOL) || version.equals(NetworkRegistry.ABSENT.version()) || version.equals(NetworkRegistry.ACCEPTVANILLA),
				version -> version.equals(PROTOCOL) || version.equals(NetworkRegistry.ABSENT.version()) || version.equals(NetworkRegistry.ACCEPTVANILLA));
		int id = 0;
		for (Payload.Type<?> type : spec.toClient) {
			toClient(channel, id++, type);
		}
		for (Channel.ToServer<?> packet : spec.toServer) {
			toServer(channel, id++, packet);
		}
	}

	private static <T extends Payload> void toClient(SimpleChannel channel, int id, Payload.Type<T> type) {
		CHANNELS.put(type.id(), channel);
		channel.registerMessage(id, type.type(), Payload::write, type.reader(), (message, context) -> {
			context.get().enqueueWork(() -> {
				Consumer<Payload> handler = CLIENT_HANDLERS.get(type.id());
				if (handler != null) {
					handler.accept(message);
				}
			});
			context.get().setPacketHandled(true);
		}, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
	}

	private static <T extends Payload> void toServer(SimpleChannel channel, int id, Channel.ToServer<T> packet) {
		CHANNELS.put(packet.type().id(), channel);
		channel.registerMessage(id, packet.type().type(), Payload::write, packet.type().reader(), (T message, Supplier<NetworkEvent.Context> context) -> {
			ServerPlayer player = context.get().getSender();
			if (player != null) {
				context.get().enqueueWork(() -> packet.handler().accept(player, message));
			}
			context.get().setPacketHandled(true);
		}, Optional.of(NetworkDirection.PLAY_TO_SERVER));
	}

	public static SimpleChannel channel(Payload.Type<?> type) {
		return CHANNELS.get(type.id());
	}

	public static void send(ServerPlayer player, Payload payload) {
		SimpleChannel channel = channel(payload.type());
		if (channel != null) {
			channel.send(PacketDistributor.PLAYER.with(() -> player), payload);
		}
	}

	public static boolean canSend(ServerPlayer player, Payload.Type<?> type) {
		SimpleChannel channel = channel(type);
		return channel != null && channel.isRemotePresent(player.connection.connection);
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
}
