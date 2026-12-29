package com.emilio.emclib.liquid;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The particle liquid of EMC's Liquified as seen by mods that only work with it when it is there. Speaks plain game
 * types, so callers need no dependency on Liquified; without it there is no liquid anywhere.
 */
public final class Liquids {
	private static final Bridge NONE = (level, box) -> null;
	private static volatile Bridge bridge = NONE;

	private Liquids() {
	}

	/** Called by Liquified while it loads. */
	public static void provide(Bridge implementation) {
		bridge = implementation;
	}

	/** Ask once the game has loaded: during loading it depends on the order of the mods. */
	public static boolean present() {
		return bridge != NONE;
	}

	/** The liquid inside a box, on either side; null where there is none. Cheap enough to ask every tick for every entity. */
	public static @Nullable Current at(Level level, AABB box) {
		return bridge.at(level, box);
	}

	/**
	 * Averages over the liquids in a box, by how much of it each fills.
	 *
	 * @param flow      average velocity, in blocks per second
	 * @param viscosity as set in Liquified, 0 to 0.95
	 * @param density   relative to water (water 1, honey 1.42, lava 2.7)
	 * @param share     how much of the box is liquid, 0 to 1
	 */
	public record Current(Vec3 flow, double viscosity, double density, double share) {
	}

	@FunctionalInterface
	public interface Bridge {
		/** Has to answer null right away where there is no liquid: it is asked all the time. */
		@Nullable Current at(Level level, AABB box);
	}
}
