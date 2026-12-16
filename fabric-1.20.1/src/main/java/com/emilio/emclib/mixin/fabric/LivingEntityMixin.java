package com.emilio.emclib.mixin.fabric;

import com.emilio.emclib.event.LivingEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fabric API on 1.20.1 has no AFTER_DAMAGE: the damage taken is the health (and absorption) lost in hurt. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Unique
	private float emclib$before;
	@Unique
	private int emclib$depth;

	@Inject(method = "hurt", at = @At("HEAD"))
	private void emclib$beforeHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (this.emclib$depth++ == 0) {
			this.emclib$before = self.getHealth() + self.getAbsorptionAmount();
		}
	}

	@Inject(method = "hurt", at = @At("RETURN"))
	private void emclib$afterHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (--this.emclib$depth != 0 || !cir.getReturnValueZ() || self.level().isClientSide()) {
			return;
		}
		float taken = this.emclib$before - (self.getHealth() + self.getAbsorptionAmount());
		LivingEvents.AFTER_DAMAGE.invoker().damaged(self, source, Math.max(0.0F, taken));
	}
}
