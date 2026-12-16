package com.emilio.emclib.client.mixin;

import com.emilio.emclib.client.event.ClientEvents;
import net.minecraft.client.MouseHandler;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fabric API on 1.20.1 has no hotbar scroll event: ClientEvents.ALLOW_SCROLL decides whether the slot changes. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Redirect(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;swapPaint(D)V"))
	private void emclib$scroll(Inventory inventory, double direction) {
		if (ClientEvents.ALLOW_SCROLL.invoker().allow(0.0, direction)) {
			inventory.swapPaint(direction);
		}
	}
}
