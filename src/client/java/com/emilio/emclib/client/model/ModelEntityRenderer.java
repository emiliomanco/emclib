package com.emilio.emclib.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

/**
 * Draws an entity with a {@link ModelDef}: the def's transformation, then the body's yaw, then the model 0.01 blocks up.
 * Name tag, invisibility and the red hurt tint work as in vanilla. Everything is read while extracting.
 */
public class ModelEntityRenderer<T extends Entity> extends EntityRenderer<T, ModelEntityRenderer.State> {
	private final ModelDef<T> def;

	public ModelEntityRenderer(EntityRendererProvider.Context context, ModelDef<T> def) {
		super(context);
		this.def = def;
		this.shadowRadius = def.shadow;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(T entity, State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		Minecraft minecraft = Minecraft.getInstance();
		state.ghost = entity.isInvisible() && minecraft.player != null && !entity.isInvisibleTo(minecraft.player);
		if (entity instanceof LivingEntity living) {
			state.bodyYaw = Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot);
			state.overlay = OverlayTexture.pack(0, living.hurtTime > 0 || living.deathTime > 0);
		} else {
			state.bodyYaw = entity.getYRot(partialTick);
			state.overlay = OverlayTexture.NO_OVERLAY;
		}
		state.texture = this.def.textureOf(entity);
		state.pose = ClientModels.pose(this.def, entity, entity, partialTick);
		state.transform = null;
		if (this.def.transform != null) {
			PoseStack transform = new PoseStack();
			this.def.transform.apply(entity, transform, partialTick);
			state.transform = new Matrix4f(transform.last().pose());
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.isInvisible || state.ghost) {
			poseStack.pushPose();
			if (state.transform != null) {
				poseStack.mulPose(state.transform);
			}
			poseStack.rotateDegrees(Axis.YP, 180f - state.bodyYaw);
			poseStack.translate(0, 0.01f, 0);
			RenderType renderType = state.ghost ? RenderTypes.entityTranslucentCull(state.texture) : this.def.renderType.apply(state.texture);
			ClientModels.submit(state.pose, renderType, false, poseStack, collector, state.lightCoords, state.overlay, state.ghost ? 0x26FFFFFF : -1);
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}

	public static class State extends EntityRenderState {
		Pose pose;
		Identifier texture;
		Matrix4f transform;
		float bodyYaw;
		int overlay;
		boolean ghost;
	}
}
