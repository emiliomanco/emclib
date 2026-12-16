package com.emilio.emclib.event;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Damage and death hooks, the same on every loader. Only fired on the server. */
public final class LivingEvents {
	/** Before damage is taken. Any false cancels it (Forge: LivingAttackEvent). */
	public static final Event<Allow> ALLOW_DAMAGE = allow();
	/** Before dying. Any false keeps the entity alive (Forge: LivingDeathEvent cancelled). */
	public static final Event<Allow> ALLOW_DEATH = allow();
	/** Damage was taken (not fired when it was blocked or cancelled). */
	public static final Event<AfterDamage> AFTER_DAMAGE = Event.create(listeners -> (entity, source, taken) -> {
		for (AfterDamage listener : listeners) {
			listener.damaged(entity, source, taken);
		}
	});
	/** The entity died (nothing cancelled it). */
	public static final Event<AfterDeath> AFTER_DEATH = Event.create(listeners -> (entity, source) -> {
		for (AfterDeath listener : listeners) {
			listener.died(entity, source);
		}
	});

	private LivingEvents() {
	}

	private static Event<Allow> allow() {
		return Event.create(listeners -> (entity, source) -> {
			for (Allow listener : listeners) {
				if (!listener.allow(entity, source)) {
					return false;
				}
			}
			return true;
		});
	}

	@FunctionalInterface
	public interface Allow {
		boolean allow(LivingEntity entity, DamageSource source);
	}

	@FunctionalInterface
	public interface AfterDamage {
		void damaged(LivingEntity entity, DamageSource source, float taken);
	}

	@FunctionalInterface
	public interface AfterDeath {
		void died(LivingEntity entity, DamageSource source);
	}
}
