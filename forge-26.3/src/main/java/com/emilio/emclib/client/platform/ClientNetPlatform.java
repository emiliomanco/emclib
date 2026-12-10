package com.emilio.emclib.client.platform;

import com.emilio.emclib.platform.NetPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Consumer;

public final class ClientNetPlatform {
	private ClientNetPlatform() {
	}

	public static void send(CustomPacketPayload payload) {
		var channel = NetPlatform.channel(payload.type());
		if (channel != null) {
			channel.send(payload, PacketDistributor.SERVER.noArg());
		}
	}

	public static boolean canSend(CustomPacketPayload.Type<?> type) {
		var channel = NetPlatform.channel(type);
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		return channel != null && connection != null && channel.isRemotePresent(connection.getConnection());
	}

	@SuppressWarnings("unchecked")
	public static <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
		NetPlatform.CLIENT_HANDLERS.put(type, payload -> handler.accept((T) payload));
	}
}
