package com.emilio.emclib.client.mixin.model;

import com.emilio.emclib.client.event.RenderEvents;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fires {@link RenderEvents#HUMANOID_POSE}. */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
	@Shadow
	@Final
	public ModelPart head;
	@Shadow
	@Final
	public ModelPart body;

	/** Every entity of a kind shares one model and the game never resets these, so the tilt a mod gave one entity would stay for the next. */
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
	private void emclib$straighten(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch,
			CallbackInfo ci) {
		this.head.zRot = 0;
		this.body.zRot = 0;
	}

	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void emclib$pose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch,
			CallbackInfo ci) {
		RenderEvents.HUMANOID_POSE.invoker().pose((HumanoidModel<?>) (Object) this, entity, ageInTicks);
	}
}
