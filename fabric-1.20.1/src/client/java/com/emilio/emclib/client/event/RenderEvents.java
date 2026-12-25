package com.emilio.emclib.client.event;

import com.emilio.emclib.event.Event;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;

/** Hooks into how entities are drawn, the same on Fabric and Forge. */
public final class RenderEvents {
	/**
	 * The game has posed a humanoid model (a player, a zombie, the armour they wear...): bend it further here. Runs
	 * before a ragdoll takes over the pose. {@code ageInTicks} is the entity's tick count plus the partial tick, or 0
	 * for a hand drawn on its own in first person.
	 */
	public static final Event<HumanoidPose> HUMANOID_POSE = Event.create(listeners -> (model, entity, ageInTicks) -> {
		for (HumanoidPose listener : listeners) {
			listener.pose(model, entity, ageInTicks);
		}
	});

	private RenderEvents() {
	}

	@FunctionalInterface
	public interface HumanoidPose {
		void pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks);
	}
}
