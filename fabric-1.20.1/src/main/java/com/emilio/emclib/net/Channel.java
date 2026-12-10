package com.emilio.emclib.net;

import com.emilio.emclib.platform.NetPlatform;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The packets of one mod. List them all, then {@link #register()} once from the mod's initializer (on Forge, from its
 * constructor). Client handlers go through {@code ClientNet.receive}.
 */
public final class Channel {
	public final String modId;
	public final List<Payload.Type<?>> toClient = new ArrayList<>();
	public final List<ToServer<?>> toServer = new ArrayList<>();
	private boolean registered;

	Channel(String modId) {
		this.modId = modId;
	}

	public <T extends Payload> Channel toClient(Payload.Type<T> type) {
		this.toClient.add(type);
		return this;
	}

	public <T extends Payload> Channel toServer(Payload.Type<T> type, BiConsumer<ServerPlayer, T> handler) {
		this.toServer.add(new ToServer<>(type, handler));
		return this;
	}

	public void register() {
		if (this.registered) {
			throw new IllegalStateException("Channel of " + this.modId + " registered twice");
		}
		this.registered = true;
		NetPlatform.register(this);
	}

	public record ToServer<T extends Payload>(Payload.Type<T> type, BiConsumer<ServerPlayer, T> handler) {
	}
}
