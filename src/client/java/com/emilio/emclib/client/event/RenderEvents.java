package com.emilio.emclib.client.event;

import com.emilio.emclib.event.Event;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Hooks into how entities are drawn, the same on Fabric and Forge. 1.20.1 has no render states: its version has no {@code EXTRACT}, and the others take the entity instead. */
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

	/**
	 * An entity is being drawn: draw something of your own next to it. The pose stack is at its feet, {@code OFFSET}
	 * included, with the world's axes.
	 */
	public static final Event<Draw> DRAW = Event.create(listeners -> (state, poseStack, collector) -> {
		for (Draw listener : listeners) {
			listener.draw(state, poseStack, collector);
		}
	});
	/**
	 * An entity within drawing distance is about to be skipped because it is off screen: return true to draw it anyway,
	 * for when what {@code DRAW} adds to it can be on screen by itself.
	 */
	public static final Event<KeepVisible> KEEP_VISIBLE = Event.create(listeners -> (entity, culler, partialTick) -> {
		for (KeepVisible listener : listeners) {
			if (listener.keepVisible(entity, culler, partialTick)) {
				return true;
			}
		}
		return false;
	});
	/** Moves where an entity is drawn, in blocks along the world's axes; its shadow stays. Return {@code Vec3.ZERO} to leave it. The listeners add up. */
	public static final Event<Offset> OFFSET = Event.create(listeners -> state -> {
		Vec3 offset = Vec3.ZERO;
		for (Offset listener : listeners) {
			offset = offset.add(listener.offset(state));
		}
		return offset;
	});

	private RenderEvents() {
	}

	@FunctionalInterface
	public interface Extract {
		void extract(Entity entity, EntityRenderState state, float partialTick);
	}

	@FunctionalInterface
	public interface Draw {
		void draw(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector);
	}

	@FunctionalInterface
	public interface KeepVisible {
		boolean keepVisible(Entity entity, Frustum culler, float partialTick);
	}

	@FunctionalInterface
	public interface Offset {
		Vec3 offset(EntityRenderState state);
	}

	@FunctionalInterface
	public interface HumanoidPose {
		void pose(HumanoidModel<?> model, HumanoidRenderState state);
	}
}
