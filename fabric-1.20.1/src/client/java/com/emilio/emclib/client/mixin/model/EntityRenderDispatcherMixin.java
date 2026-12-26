package com.emilio.emclib.client.mixin.model;

import com.emilio.emclib.client.event.RenderEvents;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Adds {@link RenderEvents#OFFSET} to the renderer's own offset. */
@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
	@ModifyVariable(method = "render", at = @At("STORE"), ordinal = 0)
	private Vec3 emclib$offset(Vec3 offset, Entity entity, double x, double y, double z, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
		return offset.add(RenderEvents.OFFSET.invoker().offset(entity, partialTick));
	}
}
