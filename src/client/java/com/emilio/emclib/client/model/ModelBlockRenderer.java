package com.emilio.emclib.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Draws a block entity with a {@link ModelDef}: centered on the block and turned by its "facing" property (north 0,
 * west 90, south 180, east 270). Drawn even when the block itself is off screen, so tall models do not vanish.
 */
public class ModelBlockRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, ModelBlockRenderer.State> {
	private final ModelDef<T> def;

	public ModelBlockRenderer(ModelDef<T> def) {
		this.def = def;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(T blockEntity, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, camera, breakProgress);
		state.facing = facing(blockEntity.getBlockState());
		state.texture = this.def.textureOf(blockEntity);
		state.pose = ClientModels.pose(this.def, blockEntity, blockEntity, partialTick);
		state.transform = null;
		if (this.def.transform != null) {
			PoseStack transform = new PoseStack();
			this.def.transform.apply(blockEntity, transform, partialTick);
			state.transform = new Matrix4f(transform.last().pose());
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.5f, 0, 0.5f);
		if (state.facing != null) {
			switch (state.facing) {
				case SOUTH -> poseStack.rotateDegrees(Axis.YP, 180);
				case WEST -> poseStack.rotateDegrees(Axis.YP, 90);
				case EAST -> poseStack.rotateDegrees(Axis.YP, 270);
				case UP -> poseStack.rotateDegrees(Axis.XP, 90);
				case DOWN -> poseStack.rotateDegrees(Axis.XN, 90);
				default -> {
				}
			}
		}
		if (state.transform != null) {
			poseStack.mulPose(state.transform);
		}
		ClientModels.submit(state.pose, this.def.renderType.apply(state.texture), false, poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, -1);
		poseStack.popPose();
	}

	private static Direction facing(BlockState state) {
		for (Property<?> property : state.getProperties()) {
			if (property.getName().equals("facing") && state.getValue(property) instanceof Direction direction) {
				return direction;
			}
		}
		return null;
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	public static class State extends BlockEntityRenderState {
		Pose pose;
		Identifier texture;
		Matrix4f transform;
		Direction facing;
	}
}
