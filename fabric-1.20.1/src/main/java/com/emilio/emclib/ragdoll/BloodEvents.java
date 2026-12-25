package com.emilio.emclib.ragdoll;

import com.emilio.emclib.event.Event;
import net.minecraft.world.level.Level;

/** Blood of EMC's Ragdolls, for mods that want a say in where it ends up. Only fired on the client. */
public final class BloodEvents {
	/** Blood is about to stain the block under it. The first listener to say true takes it, and no stain is left. */
	public static final Event<Land> LAND = Event.create(listeners -> (level, x, y, z, size, color, pool) -> {
		for (Land listener : listeners) {
			if (listener.land(level, x, y, z, size, color, pool)) {
				return true;
			}
		}
		return false;
	});

	private BloodEvents() {
	}

	@FunctionalInterface
	public interface Land {
		/**
		 * @param size  how big the stain would be, in blocks
		 * @param color ARGB
		 * @param pool  the pool that spreads under a body, as against a drop
		 */
		boolean land(Level level, double x, double y, double z, float size, int color, boolean pool);
	}
}
