package com.emilio.emclib.client.event;

import com.emilio.emclib.event.Event;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;

/** Hooks into how entities are drawn, the same on Fabric and Forge. 1.20.1 has no render states: its version only has {@code HUMANOID_POSE}. */
public final class RenderEvents {
	/**
	 * An entity's render state was just filled in, by whichever renderer draws it. Hang what drawing it will need on
	 * the state with {@code ModelData.set}.
	 */
	public static final Event<Extract> EXTRACT = Event.create(listeners -> (entity, state, partialTick) -> {
		for (Extract listener : listeners) {
			listener.extract(entity, state, partialTick);
		}
	});
	/**
	 * The game has posed a humanoid model (a player, a zombie, the armour they wear...): bend it further here. Runs
	 * before a ragdoll takes over the pose.
	 */
	public static final Event<HumanoidPose> HUMANOID_POSE = Event.create(listeners -> (model, state) -> {
		for (HumanoidPose listener : listeners) {
			listener.pose(model, state);
		}
	});

	private RenderEvents() {
	}

	@FunctionalInterface
	public interface Extract {
		void extract(Entity entity, EntityRenderState state, float partialTick);
	}

	@FunctionalInterface
	public interface HumanoidPose {
		void pose(HumanoidModel<?> model, HumanoidRenderState state);
	}
}
