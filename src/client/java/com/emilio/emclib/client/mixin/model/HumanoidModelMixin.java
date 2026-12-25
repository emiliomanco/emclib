package com.emilio.emclib.client.mixin.model;

import com.emilio.emclib.client.event.RenderEvents;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fires {@link RenderEvents#HUMANOID_POSE}. */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void emclib$pose(HumanoidRenderState state, CallbackInfo ci) {
		RenderEvents.HUMANOID_POSE.invoker().pose((HumanoidModel<?>) (Object) this, state);
	}
}
