package com.emilio.emclib.client.net;

import com.emilio.emclib.client.platform.ClientNetPlatform;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.function.Consumer;

/** Client side of the networking. Handlers run on the game thread. */
public final class ClientNet {
	private ClientNet() {
	}

	/** Sends only if the server has the packet. */
	public static void send(CustomPacketPayload payload) {
		if (canSend(payload.type())) {
			ClientNetPlatform.send(payload);
		}
	}

	public static boolean canSend(CustomPacketPayload.Type<?> type) {
		return ClientNetPlatform.canSend(type);
	}

	/** Register once, from the client initializer, for each packet the server sends. */
	public static <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
		ClientNetPlatform.receive(type, handler);
	}
}
