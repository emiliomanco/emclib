package com.emilio.emclib.client.mixin.model;

import com.emilio.emclib.client.event.RenderEvents;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fires {@link RenderEvents#EXTRACT} once the state is complete, subclasses' part included, {@link RenderEvents#DRAW} and {@link RenderEvents#KEEP_VISIBLE}. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	@Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"))
	private void emclib$extract(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
		RenderEvents.EXTRACT.invoker().extract(entity, cir.getReturnValue(), partialTick);
	}

	@Inject(method = "submit", at = @At("HEAD"))
	private void emclib$draw(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
		RenderEvents.DRAW.invoker().draw(state, poseStack, collector);
	}

	@Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
	private void emclib$keepVisible(Entity entity, Frustum culler, double camX, double camY, double camZ, float partialTick, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && entity.shouldRender(camX, camY, camZ) && RenderEvents.KEEP_VISIBLE.invoker().keepVisible(entity, culler, partialTick)) {
			cir.setReturnValue(true);
		}
	}
}
