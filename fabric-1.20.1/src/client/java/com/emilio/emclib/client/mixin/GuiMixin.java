package com.emilio.emclib.client.mixin;

import com.emilio.emclib.client.hud.Hud;
import com.emilio.emclib.client.platform.ClientPlatform;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric 1.20.1 has no HUD layer API: the layers are drawn from here. Forge uses its overlay events instead. */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	private void emclib$hideCrosshair(GuiGraphics graphics, CallbackInfo ci) {
		if (Hud.crosshairHidden()) {
			ci.cancel();
		}
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getTicksFrozen()I", ordinal = 0))
	private void emclib$overlayLayers(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
		ClientPlatform.renderHud(Hud.Position.OVERLAY, graphics, partialTick);
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;render(Lnet/minecraft/client/gui/GuiGraphics;III)V"))
	private void emclib$beforeChatLayers(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
		ClientPlatform.renderHud(Hud.Position.BEFORE_CHAT, graphics, partialTick);
	}
}
