package com.emilio.emclib.ragdoll;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * EMC's Ragdolls as seen by mods that only work with it when it is there. Speaks plain game types, so callers need no
 * compile or runtime dependency on the ragdoll mod; without it every call answers as if nothing were a ragdoll.
 */
public final class Ragdolls {
	private static final Bridge NONE = new Bridge() {
		@Override
		public boolean isRagdoll(LivingEntity entity) {
			return false;
		}

		@Override
		public AABB @Nullable [] limbs(LivingEntity entity) {
			return null;
		}

		@Override
		public void start(LivingEntity entity, Vec3 impulse, int ticks) {
		}

		@Override
		public void stop(LivingEntity entity) {
		}

		@Override
		public void push(LivingEntity entity, Vec3 point, Vec3 velocity) {
		}
	};
	private static Bridge bridge = NONE;

	private Ragdolls() {
	}

	/** Called by the ragdoll mod while it loads. */
	public static void provide(Bridge implementation) {
		bridge = implementation;
	}

	public static boolean present() {
		return bridge != NONE;
	}

	/** Lying limp right now, on either side. */
	public static boolean isRagdoll(LivingEntity entity) {
		return bridge.isRagdoll(entity);
	}

	/** Same, for any entity: only living ones can be ragdolls. */
	public static boolean isRagdoll(Entity entity) {
		return entity instanceof LivingEntity living && bridge.isRagdoll(living);
	}

	/** World bounds of each limb, or null when the entity is not a ragdoll. */
	public static AABB @Nullable [] limbs(LivingEntity entity) {
		return bridge.limbs(entity);
	}

	/** Same, for any entity; null for anything that is not living. */
	public static AABB @Nullable [] limbs(Entity entity) {
		return entity instanceof LivingEntity living ? bridge.limbs(living) : null;
	}

	/** A player down on the ground bleeding out, waiting to be revived. False when the ragdoll mod does not say. */
	public static boolean isDowned(LivingEntity entity) {
		return bridge.isDowned(entity);
	}

	/** Server only. Ticks 0 means the default duration. */
	public static void start(LivingEntity entity, Vec3 impulse, int ticks) {
		bridge.start(entity, impulse, ticks);
	}

	/** Server only. */
	public static void stop(LivingEntity entity) {
		bridge.stop(entity);
	}

	/** Server only. Pushes the body at a world point, so the simulation reacts there. */
	public static void push(LivingEntity entity, Vec3 point, Vec3 velocity) {
		bridge.push(entity, point, velocity);
	}

	/** How long blood stains stay, in seconds; negative for as long as there is room. 90, the usual, when nobody says. */
	public static int bloodSeconds() {
		return bridge.bloodSeconds();
	}

	public interface Bridge {
		boolean isRagdoll(LivingEntity entity);

		AABB @Nullable [] limbs(LivingEntity entity);

		void start(LivingEntity entity, Vec3 impulse, int ticks);

		void stop(LivingEntity entity);

		void push(LivingEntity entity, Vec3 point, Vec3 velocity);

		/** Added late in EMCLib 1.0.0; bridges written before it answer false. */
		default boolean isDowned(LivingEntity entity) {
			return false;
		}

		/** Added in EMCLib 1.1.0; bridges written before it answer 90. */
		default int bloodSeconds() {
			return 90;
		}
	}
}
