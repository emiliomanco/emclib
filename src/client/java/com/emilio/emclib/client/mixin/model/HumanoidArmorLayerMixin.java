package com.emilio.emclib.client.mixin.model;

import com.emilio.emclib.client.model.ClientModels;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Armor registered with {@code ClientModels.armor} is drawn by EMCLib instead of the vanilla piece, and {@code ClientModels.worn} along with it. */
@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V", at = @At("HEAD"))
	private void emclib$worn(PoseStack poseStack, SubmitNodeCollector collector, int light, HumanoidRenderState state, float yRot, float xRot, CallbackInfo ci) {
		if ((Object) ((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> wearer) {
			ClientModels.renderWorn(wearer, state, poseStack, collector, light);
		}
	}

	@Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
	private void emclib$modelArmor(PoseStack poseStack, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
		Object parent = ((RenderLayer<?, ?>) (Object) this).getParentModel();
		if (parent instanceof HumanoidModel<?> wearer && ClientModels.renderArmorPiece(stack, slot, wearer, state, poseStack, collector, light)) {
			ci.cancel();
		}
	}
}
