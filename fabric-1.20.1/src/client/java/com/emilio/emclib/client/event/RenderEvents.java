package com.emilio.emclib.client.event;

import com.emilio.emclib.event.Event;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Hooks into how entities are drawn, the same on Fabric and Forge. */
public final class RenderEvents {
	/**
	 * The game has posed a humanoid model (a player, a zombie, the armour they wear...): bend it further here. Runs
	 * before a ragdoll takes over the pose. {@code ageInTicks} is the entity's tick count plus the partial tick, or 0
	 * for a hand drawn on its own in first person. The head's and body's zRot, which the game never resets, start at 0.
	 */
	public static final Event<HumanoidPose> HUMANOID_POSE = Event.create(listeners -> (model, entity, ageInTicks) -> {
		for (HumanoidPose listener : listeners) {
			listener.pose(model, entity, ageInTicks);
		}
	});

	/**
	 * An entity is being drawn: draw something of your own next to it. The pose stack is at its feet, {@code OFFSET}
	 * included, with the world's axes.
	 */
	public static final Event<Draw> DRAW = Event.create(listeners -> (entity, partialTick, poseStack, buffers) -> {
		for (Draw listener : listeners) {
			listener.draw(entity, partialTick, poseStack, buffers);
		}
	});
	/**
	 * An entity within drawing distance is about to be skipped because it is off screen: return true to draw it anyway,
	 * for when what {@code DRAW} adds to it can be on screen by itself.
	 */
	public static final Event<KeepVisible> KEEP_VISIBLE = Event.create(listeners -> (entity, culler) -> {
		for (KeepVisible listener : listeners) {
			if (listener.keepVisible(entity, culler)) {
				return true;
			}
		}
		return false;
	});
	/** Moves where an entity is drawn, in blocks along the world's axes; its shadow stays. Return {@code Vec3.ZERO} to leave it. The listeners add up. */
	public static final Event<Offset> OFFSET = Event.create(listeners -> (entity, partialTick) -> {
		Vec3 offset = Vec3.ZERO;
		for (Offset listener : listeners) {
			offset = offset.add(listener.offset(entity, partialTick));
		}
		return offset;
	});

	private RenderEvents() {
	}

	@FunctionalInterface
	public interface Draw {
		void draw(Entity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffers);
	}

	@FunctionalInterface
	public interface KeepVisible {
		boolean keepVisible(Entity entity, Frustum culler);
	}

	@FunctionalInterface
	public interface Offset {
		Vec3 offset(Entity entity, float partialTick);
	}

	@FunctionalInterface
	public interface HumanoidPose {
		void pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks);
	}
}
