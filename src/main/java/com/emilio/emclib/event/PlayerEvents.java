package com.emilio.emclib.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Server-side player hooks, the same on every loader. */
public final class PlayerEvents {
	/** The player joined and can be sent packets. */
	public static final Event<PlayerCallback> JOIN = Events.player();
	/** The player is leaving the server. */
	public static final Event<PlayerCallback> LEAVE = Events.player();
	/** The player moved to another dimension. */
	public static final Event<ChangeLevel> CHANGE_LEVEL = Event.create(listeners -> (player, from, to) -> {
		for (ChangeLevel listener : listeners) {
			listener.changed(player, from, to);
		}
	});
	/** The player starts seeing the entity: send it whatever extra state it needs. */
	public static final Event<StartTracking> START_TRACKING = Event.create(listeners -> (entity, player) -> {
		for (StartTracking listener : listeners) {
			listener.started(entity, player);
		}
	});

	private PlayerEvents() {
	}

	@FunctionalInterface
	public interface PlayerCallback {
		void run(ServerPlayer player);
	}

	@FunctionalInterface
	public interface ChangeLevel {
		void changed(ServerPlayer player, ServerLevel from, ServerLevel to);
	}

	@FunctionalInterface
	public interface StartTracking {
		void started(Entity entity, ServerPlayer player);
	}
}
