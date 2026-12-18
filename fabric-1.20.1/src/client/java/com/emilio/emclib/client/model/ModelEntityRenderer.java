package com.emilio.emclib.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Draws an entity with a {@link ModelDef}: the def's transformation, then the body's yaw, then the model 0.01 blocks up.
 * Name tag, invisibility and the red hurt tint work as in vanilla.
 */
public class ModelEntityRenderer<T extends Entity> extends EntityRenderer<T> {
	private final ModelDef<T> def;
	private final Pose pose = new Pose();

	public ModelEntityRenderer(EntityRendererProvider.Context context, ModelDef<T> def) {
		super(context);
		this.def = def;
		this.shadowRadius = def.shadow;
	}

	@Override
	public ResourceLocation getTextureLocation(T entity) {
		return this.def.textureOf(entity);
	}

	@Override
	public void render(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
		Minecraft minecraft = Minecraft.getInstance();
		boolean invisible = entity.isInvisible();
		boolean ghost = invisible && minecraft.player != null && !entity.isInvisibleTo(minecraft.player);
		if (!invisible || ghost) {
			poseStack.pushPose();
			if (this.def.transform != null) {
				this.def.transform.apply(entity, poseStack, partialTick);
			}
			float bodyYaw = entity instanceof LivingEntity living ? Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot) : yaw;
			poseStack.mulPose(Axis.YP.rotationDegrees(180f - bodyYaw));
			poseStack.translate(0, 0.01f, 0);
			ClientModels.fill(this.def, entity, entity, partialTick, this.pose);
			ResourceLocation texture = this.def.textureOf(entity);
			RenderType renderType = ghost ? RenderType.itemEntityTranslucentCull(texture) : this.def.renderType.apply(texture);
			int overlay = entity instanceof LivingEntity living ? LivingEntityRenderer.getOverlayCoords(living, 0) : OverlayTexture.NO_OVERLAY;
			GeoRender.render(this.pose, poseStack, buffers.getBuffer(renderType), light, overlay, ghost ? 0x26FFFFFF : -1);
			poseStack.popPose();
		}
		super.render(entity, yaw, partialTick, poseStack, buffers, light);
	}
}
