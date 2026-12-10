package com.emilio.emclib.platform;

import com.emilio.emclib.net.Channel;
import com.emilio.emclib.net.Payload;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.Collection;

/** The few things the loader does for us. */
public final class NetPlatform {
	private NetPlatform() {
	}

	public static FriendlyByteBuf encode(Payload payload) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		payload.write(buf);
		return buf;
	}

	public static void register(Channel channel) {
		for (Channel.ToServer<?> packet : channel.toServer) {
			toServer(packet);
		}
	}

	private static <T extends Payload> void toServer(Channel.ToServer<T> packet) {
		ServerPlayNetworking.registerGlobalReceiver(packet.type().id(), (server, player, listener, buf, sender) -> {
			T payload = packet.type().reader().apply(buf);
			server.execute(() -> packet.handler().accept(player, payload));
		});
	}

	public static void send(ServerPlayer player, Payload payload) {
		ServerPlayNetworking.send(player, payload.type().id(), encode(payload));
	}

	public static boolean canSend(ServerPlayer player, Payload.Type<?> type) {
		return ServerPlayNetworking.canSend(player, type.id());
	}

	public static Collection<ServerPlayer> tracking(Entity entity) {
		return PlayerLookup.tracking(entity);
	}
}
