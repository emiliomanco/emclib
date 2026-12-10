package com.emilio.emclib.client.platform;

import com.emilio.emclib.net.Payload;
import com.emilio.emclib.platform.NetPlatform;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.function.Consumer;

public final class ClientNetPlatform {
	private ClientNetPlatform() {
	}

	public static void send(Payload payload) {
		ClientPlayNetworking.send(payload.type().id(), NetPlatform.encode(payload));
	}

	public static boolean canSend(Payload.Type<?> type) {
		return ClientPlayNetworking.canSend(type.id());
	}

	public static <T extends Payload> void receive(Payload.Type<T> type, Consumer<T> handler) {
		ClientPlayNetworking.registerGlobalReceiver(type.id(), (client, listener, buf, sender) -> {
			T payload = type.reader().apply(buf);
			client.execute(() -> handler.accept(payload));
		});
	}
}
