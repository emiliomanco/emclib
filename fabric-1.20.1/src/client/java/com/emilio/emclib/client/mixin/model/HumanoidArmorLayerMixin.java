package com.emilio.emclib.client.mixin.model;

import com.emilio.emclib.client.model.ClientModels;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Armor registered with {@code ClientModels.armor} is drawn by EMCLib instead of the vanilla piece, and {@code ClientModels.worn} along with it. */
@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin {
	@Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"))
	private void emclib$worn(PoseStack poseStack, MultiBufferSource buffers, int light, LivingEntity entity, float limbSwing, float limbSwingAmount,
			float partialTick, float ageInTicks, float headYaw, float headPitch, CallbackInfo ci) {
		if ((Object) ((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> wearer) {
			ClientModels.renderWorn(entity, wearer, poseStack, buffers, light);
		}
	}

	@Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
	private void emclib$modelArmor(PoseStack poseStack, MultiBufferSource buffers, LivingEntity entity, EquipmentSlot slot, int light, HumanoidModel<?> model, CallbackInfo ci) {
		Object parent = ((RenderLayer<?, ?>) (Object) this).getParentModel();
		if (parent instanceof HumanoidModel<?> wearer && ClientModels.renderArmorPiece(entity, slot, wearer, poseStack, buffers, light)) {
			ci.cancel();
		}
	}
}
