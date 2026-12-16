package com.emilio.emclib.mixin.fabric;

import com.emilio.emclib.event.ServerEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric API on 1.20.1 has no save event; fire LEVEL_SAVE where Forge fires LevelEvent.Save. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
	@Inject(method = "save", at = @At("HEAD"))
	private void emclib$save(ProgressListener progress, boolean flush, boolean skipSave, CallbackInfo ci) {
		if (!skipSave) {
			ServerEvents.LEVEL_SAVE.invoker().run((ServerLevel) (Object) this);
		}
	}
}
