package com.emilio.emclib.client.event;

import com.emilio.emclib.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Client hooks, the same on every loader. Register them from the client initializer (Forge: the mod constructor). */
public final class ClientEvents {
	/** End of every client tick. */
	public static final Event<Tick> END_TICK = Event.create(listeners -> client -> {
		for (Tick listener : listeners) {
			listener.tick(client);
		}
	});
	/** Joined a world or server, on the game thread. */
	public static final Event<Tick> JOIN = Event.create(listeners -> client -> {
		for (Tick listener : listeners) {
			listener.tick(client);
		}
	});
	/** Left a world or server, on the game thread. */
	public static final Event<Runnable> DISCONNECT = Event.create(listeners -> () -> {
		for (Runnable listener : listeners) {
			listener.run();
		}
	});
	/** Mouse wheel in game with no screen open. Any false keeps the selected hotbar slot. */
	public static final Event<AllowScroll> ALLOW_SCROLL = Event.create(listeners -> (dx, dy) -> {
		for (AllowScroll listener : listeners) {
			if (!listener.allow(dx, dy)) {
				return false;
			}
		}
		return true;
	});
	/** The attack key was pressed. True means it was used: no hit and no arm swing. */
	public static final Event<Attack> ATTACK = Event.create(listeners -> (client, player) -> {
		for (Attack listener : listeners) {
			if (listener.attack(client, player)) {
				return true;
			}
		}
		return false;
	});

	private ClientEvents() {
	}

	@FunctionalInterface
	public interface Tick {
		void tick(Minecraft client);
	}

	@FunctionalInterface
	public interface AllowScroll {
		boolean allow(double dx, double dy);
	}

	@FunctionalInterface
	public interface Attack {
		boolean attack(Minecraft client, LocalPlayer player);
	}
}
