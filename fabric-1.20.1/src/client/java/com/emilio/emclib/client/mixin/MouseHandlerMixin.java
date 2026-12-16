package com.emilio.emclib.client.mixin;

import com.emilio.emclib.client.event.ClientEvents;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric API on 1.20.1 has no hotbar scroll event: ClientEvents.ALLOW_SCROLL decides whether the slot changes.
 * An Inject (not a Redirect) so it still works next to another mod's Redirect of the same call.
 */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;swapPaint(D)V"), cancellable = true)
	private void emclib$scroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
		if (!ClientEvents.ALLOW_SCROLL.invoker().allow(xOffset, yOffset)) {
			ci.cancel();
		}
	}
}
