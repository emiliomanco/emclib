package com.emilio.emclib.client.platform;

import com.emilio.emclib.net.Payload;
import com.emilio.emclib.platform.NetPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Consumer;

public final class ClientNetPlatform {
	private ClientNetPlatform() {
	}

	public static void send(Payload payload) {
		SimpleChannel channel = NetPlatform.channel(payload.type());
		if (channel != null) {
			channel.sendToServer(payload);
		}
	}

	public static boolean canSend(Payload.Type<?> type) {
		SimpleChannel channel = NetPlatform.channel(type);
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		return channel != null && connection != null && channel.isRemotePresent(connection.getConnection());
	}

	@SuppressWarnings("unchecked")
	public static <T extends Payload> void receive(Payload.Type<T> type, Consumer<T> handler) {
		NetPlatform.CLIENT_HANDLERS.put(type.id(), payload -> handler.accept((T) payload));
	}
}
