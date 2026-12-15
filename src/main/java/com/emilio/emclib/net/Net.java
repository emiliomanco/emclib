package com.emilio.emclib.net;

import com.emilio.emclib.platform.NetPlatform;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import org.jspecify.annotations.Nullable;

import java.util.Collection;

/** Server side of the networking, the same on every loader. */
public final class Net {
	private Net() {
	}

	public static Channel channel(String modId) {
		return new Channel(modId);
	}

	/** Sends only if the player's game has the packet, so players without the mod are left alone. */
	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		if (canSend(player, payload.type())) {
			NetPlatform.send(player, payload);
		}
	}

	public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return NetPlatform.canSend(player, type);
	}

	/** Players who see the entity, not counting the entity itself. */
	public static Collection<ServerPlayer> tracking(Entity entity) {
		return NetPlatform.tracking(entity);
	}

	/** To everyone who sees the entity, and to the entity itself when it is a player. */
	public static void sendTracking(Entity entity, CustomPacketPayload payload) {
		for (ServerPlayer player : tracking(entity)) {
			send(player, payload);
		}
		if (entity instanceof ServerPlayer self) {
			send(self, payload);
		}
	}

	/** Like {@link #sendTracking}, leaving out one player, usually the one who sent the data in the first place. */
	public static void sendTrackingExcept(Entity entity, CustomPacketPayload payload, @Nullable ServerPlayer except) {
		for (ServerPlayer player : tracking(entity)) {
			if (player != except) {
				send(player, payload);
			}
		}
		if (entity instanceof ServerPlayer self && self != except) {
			send(self, payload);
		}
	}
}
