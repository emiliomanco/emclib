package com.emilio.emclib.mixin;

import com.emilio.emclib.event.LivingEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fires LivingEvents.AFTER_DAMAGE the same way on every loader: "taken" is the health plus absorption the hit
 * really removed (after armor, enchantments, resistance and absorption). Not fired when the hit was blocked or
 * cancelled (hurtServer returned false).
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityDamageMixin {
	@Unique
	private float emclib$before;
	@Unique
	private int emclib$depth;

	@Inject(method = "hurtServer", at = @At("HEAD"))
	private void emclib$beforeHurt(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (this.emclib$depth++ == 0) {
			this.emclib$before = self.getHealth() + self.getAbsorptionAmount();
		}
	}

	@Inject(method = "hurtServer", at = @At("RETURN"))
	private void emclib$afterHurt(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (--this.emclib$depth != 0 || !cir.getReturnValueZ()) {
			return;
		}
		float taken = this.emclib$before - (self.getHealth() + self.getAbsorptionAmount());
		LivingEvents.AFTER_DAMAGE.invoker().damaged(self, source, Math.max(0.0F, taken));
	}
}
