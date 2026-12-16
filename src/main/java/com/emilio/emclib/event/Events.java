package com.emilio.emclib.event;

/** Combiners shared by EMCLib's own events. */
final class Events {
	private Events() {
	}

	static Event<ServerEvents.ServerCallback> server() {
		return Event.create(listeners -> server -> {
			for (ServerEvents.ServerCallback listener : listeners) {
				listener.run(server);
			}
		});
	}

	static Event<ServerEvents.LevelCallback> level() {
		return Event.create(listeners -> level -> {
			for (ServerEvents.LevelCallback listener : listeners) {
				listener.run(level);
			}
		});
	}

	static Event<PlayerEvents.PlayerCallback> player() {
		return Event.create(listeners -> player -> {
			for (PlayerEvents.PlayerCallback listener : listeners) {
				listener.run(player);
			}
		});
	}
}
