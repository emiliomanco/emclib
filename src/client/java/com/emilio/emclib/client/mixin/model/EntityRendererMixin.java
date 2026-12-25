package com.emilio.emclib.client.mixin.model;

import com.emilio.emclib.client.event.RenderEvents;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fires {@link RenderEvents#EXTRACT} once the state is complete, subclasses' part included. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	@Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"))
	private void emclib$extract(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
		RenderEvents.EXTRACT.invoker().extract(entity, cir.getReturnValue(), partialTick);
	}
}
