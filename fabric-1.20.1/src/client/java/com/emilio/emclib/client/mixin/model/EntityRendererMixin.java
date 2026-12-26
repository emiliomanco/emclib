package com.emilio.emclib.client.mixin.model;

import com.emilio.emclib.client.event.RenderEvents;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fires {@link RenderEvents#DRAW} and {@link RenderEvents#KEEP_VISIBLE}. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void emclib$draw(Entity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {
		RenderEvents.DRAW.invoker().draw(entity, partialTick, poseStack, buffers);
	}

	@Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
	private void emclib$keepVisible(Entity entity, Frustum culler, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && entity.shouldRender(camX, camY, camZ) && RenderEvents.KEEP_VISIBLE.invoker().keepVisible(entity, culler)) {
			cir.setReturnValue(true);
		}
	}
}
