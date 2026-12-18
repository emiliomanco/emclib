package com.emilio.emclib.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Draws a block entity with a {@link ModelDef}: centered on the block and turned by its "facing" property (north 0,
 * west 90, south 180, east 270). Drawn even when the block itself is off screen, so tall models do not vanish.
 */
public class ModelBlockRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
	private final ModelDef<T> def;
	private final Pose pose = new Pose();

	public ModelBlockRenderer(ModelDef<T> def) {
		this.def = def;
	}

	@Override
	public void render(T blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
		poseStack.pushPose();
		poseStack.translate(0.5f, 0, 0.5f);
		rotate(blockEntity.getBlockState(), poseStack);
		if (this.def.transform != null) {
			this.def.transform.apply(blockEntity, poseStack, partialTick);
		}
		ClientModels.fill(this.def, blockEntity, blockEntity, partialTick, this.pose);
		GeoRender.render(this.pose, poseStack, buffers.getBuffer(this.def.renderType.apply(this.def.textureOf(blockEntity))), light, overlay, -1);
		poseStack.popPose();
	}

	static void rotate(BlockState state, PoseStack poseStack) {
		Direction facing = facing(state);
		if (facing == null) {
			return;
		}
		switch (facing) {
			case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180));
			case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90));
			case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(270));
			case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(90));
			case DOWN -> poseStack.mulPose(Axis.XN.rotationDegrees(90));
			default -> {
			}
		}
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
	public boolean shouldRenderOffScreen(T blockEntity) {
		return true;
	}
}
